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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    vip: VipState,
    onSwitch: (CfgEntry) -> Unit,
    onAdd: (CfgEntry) -> Unit,
    onRemove: (CfgEntry) -> Unit,
    onPrefs: (PlayerPrefs) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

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
            val limit = if (Cloud.canUseMultiConfig(vip)) 99 else 1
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
                            if (limit == 1) "免费版只能保存 1 个配置 · 开通 VIP 可无限添加"
                            else "最多 20 个配置",
                            color = Warn, fontSize = 10.5.sp
                        )
                    }
                } else {
                    TextButton(onClick = { showAdd = !showAdd }) {
                        Text(if (showAdd) "收起" else "+ 添加配置", color = Pri, fontSize = 12.5.sp)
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
