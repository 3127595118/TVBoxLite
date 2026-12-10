package com.afuse.tvboxlite.ui

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    url: String,
    title: String,
    prefs: PlayerPrefs,
    headers: Map<String, String> = emptyMap(),
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var err by remember { mutableStateOf<String?>(null) }

    val resize = when (prefs.resizeMode) {
        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        2 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        3 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    val player = remember {
        val dataSource = androidx.media3.datasource.DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
            .apply {
                if (headers.isNotEmpty()) setDefaultRequestProperties(headers)
            }
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSource)
        ExoPlayer.Builder(ctx)
            .setMediaSourceFactory(mediaSourceFactory)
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
        }
        player.addListener(l)
        onDispose {
            player.removeListener(l)
            player.release()
        }
    }

    // 跳过片头
    LaunchedEffect(url) {
        if (prefs.skipIntro > 0) {
            delay(800)
            runCatching { player.seekTo(prefs.skipIntro * 1000L) }
        }
    }

    DisposableEffect(Unit) {
        val w = (ctx as? android.app.Activity)?.window
        w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Black,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF000000)
                )
            )
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)
            .background(androidx.compose.ui.graphics.Color.Black)) {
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
            )
            err?.let {
                Column(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .background(androidx.compose.ui.graphics.Color(0xCC000000))
                        .padding(12.dp)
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
