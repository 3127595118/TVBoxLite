package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    activeUrl: String,
    configs: List<CfgEntry>,
    prefs: PlayerPrefs,
    uiPrefs: UiPrefs,
    onSwitch: (CfgEntry) -> Unit,
    onAdd: (CfgEntry) -> Unit,
    onRemove: (CfgEntry) -> Unit,
    onPrefs: (PlayerPrefs) -> Unit,
    onUiPrefs: (UiPrefs) -> Unit,
    onClearCache: () -> Unit,
    onQrResult: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var qrMsg by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    val qrLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val bmp = ctx.contentResolver.openInputStream(uri)?.use { input -> BitmapFactory.decodeStream(input) }
            val url = bmp?.let { com.afuse.tvboxlite.data.QrDecoder.decode(it) }
            if (!url.isNullOrBlank() && (url.startsWith("http") || url.endsWith(".json"))) {
                onQrResult(url)
            } else {
                qrMsg = "未识别到配置二维码：${url ?: "无内容"}"
            }
        } catch (e: Exception) {
            qrMsg = "识别失败：${e.message}"
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("设置", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
        ) {
            // ═══ 配置管理 ═══
            SectionTitle("订阅配置")
            val limit = 20
            Column(Modifier.padding(horizontal = 16.dp)) {
                configs.forEach { c ->
                    val on = c.url == activeUrl
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) Card2 else Card)
                            .clickable { onSwitch(c) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                c.name.ifBlank { "未命名" },
                                color = if (on) Pri else Ink,
                                fontSize = 13.5.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(c.url, color = Dim, fontSize = 10.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (on) Text("使用中", color = Pri, fontSize = 10.5.sp)
                        else if (configs.size > 1) TextButton(onClick = { onRemove(c) }) {
                            Text("删除", color = Err, fontSize = 11.sp)
                        }
                    }
                }

                if (configs.size >= limit) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(Card).padding(12.dp)
                    ) {
                        Text(
                            "最多 20 个配置",
                            color = Warn, fontSize = 10.5.sp
                        )
                    }
                } else {
                    Row {
                        TextButton(onClick = { showAdd = !showAdd }) {
                            Text(if (showAdd) "收起" else "+ 添加配置", color = Pri, fontSize = 12.5.sp)
                        }
                        TextButton(onClick = { qrLauncher.launch("image/*") }) {
                            Text("📷 扫码导入", color = Pri2, fontSize = 12.5.sp)
                        }
                    }
                    qrMsg?.let {
                        Text(it, color = if (it.startsWith("未") || it.startsWith("识别")) Err else Ok,
                            fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }

                if (showAdd) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Card).padding(13.dp)
                    ) {
                        OutlinedTextField(
                            value = newName, onValueChange = { newName = it },
                            label = { Text("名称", fontSize = 11.sp) },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Ink),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Pri, unfocusedBorderColor = Line
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newUrl, onValueChange = { newUrl = it },
                            label = { Text("配置地址", fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth(), minLines = 2,
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = Ink),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Pri, unfocusedBorderColor = Line
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (newUrl.isNotBlank()) {
                                    onAdd(CfgEntry(newName.ifBlank { "配置${configs.size + 1}" }, newUrl.trim()))
                                    newName = ""; newUrl = ""; showAdd = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Pri)
                        ) { Text("添加并切换", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ═══ 播放器 ═══
            SectionTitle("播放器")
            Column(Modifier.padding(horizontal = 16.dp)) {
                // 播放器类型
                PrefLabel("使用播放器")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.afuse.tvboxlite.data.PlayerType.names.forEachIndexed { i, n ->
                        val on = prefs.playerType == i
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                                .background(if (on) Card2 else Card)
                                .clickable { onPrefs(prefs.copy(playerType = i)) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = on, onClick = { onPrefs(prefs.copy(playerType = i)) },
                                colors = RadioButtonDefaults.colors(selectedColor = Pri))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(n, color = if (on) Pri else Ink, fontSize = 12.5.sp,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                                val sub = when (i) {
                                    0 -> "内置，支持所有设置"
                                    1 -> "调用系统视频播放器"
                                    2 -> "弹出选择其他 App"
                                    else -> ""
                                }
                                Text(sub, color = Dim, fontSize = 10.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                // 画面比例
                PrefLabel("画面比例")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("适应", "填充", "拉伸", "裁剪").forEachIndexed { i, n ->
                        val on = prefs.resizeMode == i
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Pri else Card)
                                .clickable { onPrefs(prefs.copy(resizeMode = i)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(n, color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrefLabel("默认倍速")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                        val on = kotlin.math.abs(prefs.speed - s) < 0.01f
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Pri else Card)
                                .clickable { onPrefs(prefs.copy(speed = s)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${s}×", color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                fontSize = 11.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrefLabel("跳过片头")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 15, 30).forEach { s ->
                        val on = prefs.skipIntro == s
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Pri else Card)
                                .clickable { onPrefs(prefs.copy(skipIntro = s)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (s == 0) "关" else "${s}秒",
                                color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                fontSize = 11.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrefLabel("跳过片尾（剩余秒数，需视频有下一集）")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 15, 30).forEach { s ->
                        val on = prefs.skipOutro == s
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Pri else Card)
                                .clickable { onPrefs(prefs.copy(skipOutro = s)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (s == 0) "关" else "${s}秒",
                                color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                fontSize = 11.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrefLabel("长按倍速")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.5f, 2f, 3f, 4f).forEach { s ->
                        val on = kotlin.math.abs(prefs.longPressSpeed - s) < 0.01f
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Pri else Card)
                                .clickable { onPrefs(prefs.copy(longPressSpeed = s)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${s}×", color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                fontSize = 11.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ═══ 界面 ═══
            SectionTitle("界面")
            Column(Modifier.padding(horizontal = 16.dp)) {
                PrefLabel("主题")
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Card)
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("深色主题", color = Ink, fontSize = 12.5.sp)
                        Text("关闭则使用浅色主题", color = Dim, fontSize = 10.sp)
                    }
                    Switch(checked = uiPrefs.darkTheme,
                        onCheckedChange = { onUiPrefs(uiPrefs.copy(darkTheme = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Pri,
                            checkedTrackColor = Pri.copy(alpha = 0.5f)))
                }

                Spacer(Modifier.height(10.dp))
                PrefLabel("强调色")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ACCENTS.forEachIndexed { i, pair ->
                        val on = uiPrefs.accent == i
                        Box(
                            Modifier.size(38.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(pair.first, pair.second)))
                                .clickable { onUiPrefs(uiPrefs.copy(accent = i)) }
                                .padding(3.dp)
                                .then(
                                    if (on) Modifier.background(Color.White,
                                        androidx.compose.foundation.shape.CircleShape).padding(2.dp)
                                    else Modifier
                                )
                                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(pair.first, pair.second)),
                                    androidx.compose.foundation.shape.CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                PrefLabel("海报列数")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4, 5).forEach { c ->
                        val on = uiPrefs.gridCols == c
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (on) Pri else Card)
                                .clickable { onUiPrefs(uiPrefs.copy(gridCols = c)) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${c}列", color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                fontSize = 12.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Card)
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("TV 遥控模式", color = Ink, fontSize = 12.5.sp)
                        Text("加大焦点与间距，方便遥控器操作", color = Dim, fontSize = 10.sp)
                    }
                    Switch(checked = uiPrefs.tvMode,
                        onCheckedChange = { onUiPrefs(uiPrefs.copy(tvMode = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Pri, checkedTrackColor = Pri.copy(alpha=0.5f)))
                }
            }

            Spacer(Modifier.height(20.dp))

            // ═══ 缓存 ═══
            SectionTitle("缓存")
            Column(Modifier.padding(horizontal = 16.dp)) {
                Button(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Card2)
                ) {
                    Text("清理 Spider JAR 与临时文件", color = Ink, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(20.dp))

            // ═══ 关于 ═══
            SectionTitle("关于")
            Column(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)).background(Card).padding(14.dp)
            ) {
                Text("TVBox Lite", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "· TVBox 标准内容协议（type 0/1/4）\n" +
                            "· ExoPlayer 播放 m3u8 / mp4\n" +
                            "· 配置与记录只存本机\n" +
                            "· Spider（type 3）源不加载",
                    color = Dim, fontSize = 11.5.sp, lineHeight = 18.sp
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun SectionTitle(t: String) {
    Text(
        t, color = Dim, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 18.dp, top = 6.dp, bottom = 9.dp)
    )
}

@Composable
private fun PrefLabel(t: String) {
    Text(t, color = Dim, fontSize = 11.5.sp, modifier = Modifier.padding(bottom = 7.dp))
}
