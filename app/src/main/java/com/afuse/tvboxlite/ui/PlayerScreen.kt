package com.afuse.tvboxlite.ui

import android.view.WindowManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.afuse.tvboxlite.data.PlayerPrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    url: String,
    title: String,
    prefs: PlayerPrefs,
    headers: Map<String, String> = emptyMap(),
    startPositionMs: Long = 0L,
    hasNext: Boolean = false,
    danmakus: List<com.afuse.tvboxlite.data.Danmaku> = emptyList(),
    danmakuOn: Boolean = false,
    danmakuAlpha: Float = 0.8f,
    subtitles: List<com.afuse.tvboxlite.data.SubtitleEntry> = emptyList(),
    subtitleOn: Boolean = false,
    onNext: () -> Unit = {},
    onProgress: (Long, Long) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var err by remember { mutableStateOf<String?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    var duration by remember { mutableLongStateOf(0L) }
    var position by remember { mutableLongStateOf(0L) }
    var showSkipTip by remember { mutableStateOf(false) }
    var longPressing by remember { mutableStateOf(false) }

    val resize = when (prefs.resizeMode) {
        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        3 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    val player = remember {
        val ds = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .apply { if (headers.isNotEmpty()) setDefaultRequestProperties(headers) }
        val msf = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(ds)
        ExoPlayer.Builder(ctx)
            .setMediaSourceFactory(msf)
            .build().apply {
                setMediaItem(MediaItem.Builder().setUri(url).build())
                prepare()
                playWhenReady = true
                playbackParameters = PlaybackParameters(prefs.speed)
            }
    }

    DisposableEffect(Unit) {
        val l = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                err = e.errorCodeName + " · " + (e.message ?: "")
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    duration = player.duration.coerceAtLeast(0)
                }
                // 播完自动下一集
                if (state == Player.STATE_ENDED && hasNext) onNext()
            }
        }
        player.addListener(l)
        onDispose {
            // 退出时保存一次
            runCatching {
                if (duration > 0) onProgress(player.currentPosition, duration)
            }
            player.removeListener(l)
            player.release()
        }
    }

    // 续播 + 跳过片头
    LaunchedEffect(url) {
        delay(600)
        val seekTo = when {
            startPositionMs > 5000 -> startPositionMs
            prefs.skipIntro > 0 -> prefs.skipIntro * 1000L
            else -> 0L
        }
        if (seekTo > 0) {
            runCatching { player.seekTo(seekTo) }
            if (startPositionMs > 5000) {
                showSkipTip = true
                delay(2200)
                showSkipTip = false
            }
        }
    }

    // 定时保存进度 + 刷新 position
    LaunchedEffect(url) {
        while (true) {
            delay(5000)
            runCatching {
                val p = player.currentPosition
                val d = player.duration
                position = p
                if (d > 0) {
                    duration = d
                    onProgress(p, d)
                    // 跳过片尾
                    if (prefs.skipOutro > 0 && d - p <= prefs.skipOutro * 1000L && hasNext) {
                        onNext()
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val w = (ctx as? android.app.Activity)?.window
        w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // 外部/系统播放器：直接 startActivity 后返回
    if (prefs.playerType != 0) {
        LaunchedEffect(url) {
            val intent = if (prefs.playerType == 1) {
                // 系统播放器：ACTION_VIEW + 视频 mime
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(url), "video/*")
                    if (headers.isNotEmpty()) {
                        putExtra("headers", ArrayList(headers.keys))
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                // 外部应用选择
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(url), "video/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val chooser = Intent.createChooser(intent, "选择播放器")
            runCatching { ctx.startActivity(chooser) }
            onBack()
        }
        return
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, null, tint = Ink)
                    }
                },
                actions = {
                    if (hasNext) {
                        IconButton(onClick = onNext) {
                            Icon(Icons.Default.SkipNext, "下一集", tint = Ink)
                        }
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        IconButton(onClick = {
                            try {
                                (player as? androidx.media3.exoplayer.ExoPlayer)?.let {
                                    // 画中画由 Activity 处理，这里发广播式回调
                                    PipHelper.enter(ctx)
                                }
                            } catch (_: Exception) {}
                        }) {
                            Text("⬚", color = Ink, fontSize = 18.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF000000))
            )
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).background(Color.Black)) {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
            AndroidView(
                factory = { c ->
                    PlayerView(c).apply {
                        this.player = player
                        useController = true
                        resizeMode = resize
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                update = { it.resizeMode = resize },
                modifier = Modifier.fillMaxSize()
                    // 双击左右快退/快进 10 秒
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                longPressing = true
                                player.playbackParameters = PlaybackParameters(prefs.longPressSpeed)
                                toast = "${prefs.longPressSpeed}× 快进中"
                            },
                            onPress = { offset ->
                                val released = tryAwaitRelease()
                                if (released && longPressing) {
                                    longPressing = false
                                    player.playbackParameters = PlaybackParameters(prefs.speed)
                                    toast = null
                                }
                            },
                            onDoubleTap = { offset ->
                                val w = size.width
                                if (offset.x < w / 3f) {
                                    val np = (player.currentPosition - 10000).coerceAtLeast(0)
                                    runCatching { player.seekTo(np) }
                                    toast = "« 10秒"
                                } else if (offset.x > w * 2f / 3f) {
                                    val np = player.currentPosition + 10000
                                    runCatching { player.seekTo(np) }
                                    toast = "10秒 »"
                                } else {
                                    player.playWhenReady = !player.playWhenReady
                                }
                                scope.launch {
                                    delay(900)
                                    toast = null
                                }
                            }
                        )
                    }
            )

                // 字幕层
                if (subtitleOn) {
                    val subText = com.afuse.tvboxlite.data.SubtitleUtil.at(subtitles, position)
                    if (subText != null) {
                        val text = subText
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxSize(),
                            contentAlignment = androidx.compose.ui.Alignment.BottomCenter
                        ) {
                            Text(
                                text = text,
                                color = androidx.compose.ui.graphics.Color.White,
                                fontSize = 16.sp,
                                style = androidx.compose.ui.text.TextStyle(
                                    shadow = androidx.compose.ui.graphics.Shadow(
                                        androidx.compose.ui.graphics.Color.Black, blurRadius = 6f
                                    )
                                ),
                                modifier = Modifier.padding(bottom = 64.dp)
                                    .background(androidx.compose.ui.graphics.Color(0x88000000),
                                        androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 弹幕层
                if (danmakuOn && danmakus.isNotEmpty()) {
                    DanmakuLayer(
                        danmakus = danmakus,
                        currentMs = position,
                        enabled = danmakuOn,
                        alpha = danmakuAlpha,
                        fontSize = 1
                    )
                }
            }

            // 续播提示
            if (showSkipTip) {
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
                        .background(Color(0xCC000000), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("已从上次位置继续播放", color = Color.White, fontSize = 12.sp)
                }
            }

            // 快进/快退提示
            toast?.let {
                Box(
                    Modifier.align(Alignment.Center)
                        .background(Color(0xAA000000), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(it, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }

            err?.let {
                Column(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .background(Color(0xCC000000)).padding(12.dp)
                ) {
                    Text("播放失败：$it", color = Err, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "可能原因：线路失效、需要 Referer、或地址是网页而非直链。",
                        color = Dim, fontSize = 10.5.sp
                    )
                }
            }
        }
    }
}
