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
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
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
                    val playable = config.sites.filter { it.playable }
                    val spider = config.sites.count { !it.playable }

                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (spider > 0) {
                            item {
                                NoticeCard(
                                    "有 $spider 个 Spider 型源被隐藏",
                                    "Spider 源需要执行 JAR，网页/纯 HTTP 客户端跑不了。当前只显示 API 型源。"
                                )
                            }
                        }
                        if (playable.isEmpty()) {
                            item {
                                NoticeCard(
                                    "没有可用的 API 型源",
                                    "你的配置全部是 Spider 型。换一个含 type 0/1 站点 的配置即可。"
                                )
                            }
                        }
                        items(playable, key = { it.key + it.name }) { site ->
                            SiteRow(site) { onPick(site) }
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
private fun SiteRow(site: Site, onClick: () -> Unit) {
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
                "API 型 · type=${site.type}" + if (site.searchable) " · 可搜索" else "",
                color = Dim, fontSize = 11.sp
            )
        }
        Text("›", color = Dim, fontSize = 20.sp)
    }
}
