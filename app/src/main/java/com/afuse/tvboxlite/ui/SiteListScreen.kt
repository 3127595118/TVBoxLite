package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.Site
import com.afuse.tvboxlite.data.TvConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteListScreen(
    config: TvConfig?,
    blocked: Set<String>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleBlock: (String) -> Unit,
    onPick: (Site) -> Unit
) {
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TVBox Lite", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        config?.let {
                            Text(
                                "可用 ${it.sites.count { s -> s.playable }} / 共 ${it.sites.size} 个源",
                                fontSize = 11.sp, color = Dim
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, null, tint = Dim)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, null, tint = Dim)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when {
                loading && config == null -> {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = Pri)
                        Spacer(Modifier.height(14.dp))
                        Text("正在加载配置…", color = Dim, fontSize = 13.sp)
                    }
                }

                config == null -> {
                    Column(
                        Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("配置加载失败", color = Err, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(error ?: "未知错误", color = Dim, fontSize = 12.sp)
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = onOpenSettings) { Text("修改配置地址") }
                    }
                }

                else -> {
                    val playable = config.sites.filter { it.playable && !blocked.contains(it.key) }
                    val blockedCount = config.sites.count { blocked.contains(it.key) }
                    val unsupported = config.sites.count { !it.playable }

                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (unsupported > 0) {
                            item {
                                NoticeCard(
                                    "有 $unsupported 个源不可用",
                                    "这些源的 api 字段既不是 http 地址也不是 csp_ 类名，无法识别。"
                                )
                            }
                        }
                        if (playable.isEmpty()) {
                            item {
                                NoticeCard(
                                    "没有可用的源",
                                    "检查配置里的 sites 字段是否正常。"
                                )
                            }
                        }
                        if (blockedCount > 0) {
                            item {
                                Text("$blockedCount 个源已屏蔽 · 在设置中恢复",
                                    color = Dim, fontSize = 11.sp,
                                    modifier = Modifier.padding(vertical = 6.dp))
                            }
                        }
                        items(playable, key = { it.key + it.name }) { site ->
                            SiteRow(site, blocked.contains(site.key), onToggleBlock) { onPick(site) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeCard(title: String, body: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Card)
            .padding(14.dp)
    ) {
        Text(title, color = Warn, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        Text(body, color = Dim, fontSize = 11.5.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun SiteRow(site: Site, isBlocked: Boolean, onToggleBlock: (String) -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Card)
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Card2),
            contentAlignment = Alignment.Center
        ) {
            Text(
                site.name.take(1),
                color = Pri, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                site.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                (if (site.isSpider) "Spider" else "API") + " · type=${site.type}" +
                        if (site.searchable) " · 可搜索" else "",
                color = if (site.isSpider) Pri2 else Dim, fontSize = 11.sp
            )
        }
        TextButton(onClick = { onToggleBlock(site.key) }) {
            Text(if (isBlocked) "恢复" else "屏蔽",
                color = if (isBlocked) Ok else Dim, fontSize = 10.5.sp)
        }
    }
}
