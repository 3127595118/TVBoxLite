package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.Site
import com.afuse.tvboxlite.data.TvConfig

/** 换源弹层 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcePickerSheet(
    config: TvConfig?,
    currentKey: String,
    blocked: Set<String>,
    onPick: (Site) -> Unit,
    onToggleBlock: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surf,
        dragHandle = {
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                contentAlignment = Alignment.Center) {
                Box(Modifier.width(34.dp).height(4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(Line))
            }
        }
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("选择内容源", color = Ink, fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                config?.let {
                    Text("${it.sites.count { s -> s.playable }} 个可用",
                        color = Dim, fontSize = 11.sp)
                }
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = onOpenSettings) {
                    Text("管理", color = Pri, fontSize = 11.5.sp)
                }
            }

            // 搜索框
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
                    .height(36.dp).clip(RoundedCornerShape(18.dp)).background(Card)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🔍", fontSize = 12.sp)
                Spacer(Modifier.width(7.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = Ink, fontSize = 13.sp
                    ),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text("筛选源名称", color = Dim, fontSize = 13.sp)
                            }
                            inner()
                        }
                    }
                )
            }

            val all = config?.sites?.filter { it.playable } ?: emptyList()
            val shown = if (query.isBlank()) all
            else all.filter { it.name.contains(query, true) || it.key.contains(query, true) }

            if (shown.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center) {
                    Text(if (all.isEmpty()) "没有可用的源" else "没有匹配的源",
                        color = Dim, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(shown, key = { it.key + it.name }) { s ->
                        val on = s.key == currentKey
                        val isBlocked = blocked.contains(s.key)
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (on) Card2 else Card)
                                .clickable { if (!on) onPick(s) }
                                .padding(horizontal = 13.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 类型徽标
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                    .background(if (s.isSpider) Pri2.copy(alpha = 0.18f)
                                    else Pri.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (s.isSpider) "S" else "A",
                                    color = if (s.isSpider) Pri2 else Pri,
                                    fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.name, color = if (on) Pri else Ink, fontSize = 13.5.sp,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    (if (s.isSpider) "Spider" else "API") +
                                            if (isBlocked) " · 已屏蔽" else "",
                                    color = if (isBlocked) Warn else Dim, fontSize = 10.sp
                                )
                            }
                            if (on) {
                                Text("使用中", color = Pri, fontSize = 10.5.sp)
                            } else {
                                TextButton(onClick = { onToggleBlock(s.key) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                    Text(
                                        if (isBlocked) "恢复" else "屏蔽",
                                        color = if (isBlocked) Ok else Dim, fontSize = 10.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
