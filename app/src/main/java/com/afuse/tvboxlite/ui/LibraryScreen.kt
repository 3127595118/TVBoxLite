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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afuse.tvboxlite.data.FavItem
import com.afuse.tvboxlite.data.HistoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    favorites: List<FavItem>,
    history: List<HistoryItem>,
    onOpenDetail: (String, String) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveFav: (FavItem) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    Column(Modifier.fillMaxSize().background(Bg)) {
        // tab
        TabRow(
            selectedTabIndex = tab,
            containerColor = Surf,
            contentColor = Pri,
            divider = {}
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 },
                text = { Text("收藏 ${favorites.size}", fontSize = 13.sp,
                    fontWeight = if (tab == 0) FontWeight.Bold else FontWeight.Normal) })
            Tab(selected = tab == 1, onClick = { tab = 1 },
                text = { Text("记录 ${history.size}", fontSize = 13.sp,
                    fontWeight = if (tab == 1) FontWeight.Bold else FontWeight.Normal) })
        }

        Box(Modifier.fillMaxSize()) {
            if (tab == 0) {
                if (favorites.isEmpty()) EmptyHint("还没有收藏", "在详情页点右上角 ☆ 收藏")
                else LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(favorites, key = { it.siteKey + it.vodId }) { f ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(Card).clickable { onOpenDetail(f.siteKey, f.vodId) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Thumb(f.pic, f.name)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f.name, color = Ink, fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text(fmt.format(Date(f.ts)), color = Dim, fontSize = 10.5.sp)
                            }
                            TextButton(onClick = { onRemoveFav(f) }) {
                                Text("移除", color = Err, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            } else {
                if (history.isEmpty()) EmptyHint("还没有观看记录", "播放过的内容会出现在这里")
                else LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = onClearHistory) {
                                Text("清空记录", color = Dim, fontSize = 11.5.sp)
                            }
                        }
                    }
                    items(history, key = { it.siteKey + it.vodId }) { h ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(Card).clickable { onOpenDetail(h.siteKey, h.vodId) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Thumb(h.pic, h.name)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.name, color = Ink, fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                Text("看到 ${h.episode}", color = Pri, fontSize = 10.5.sp)
                                Spacer(Modifier.height(2.dp))
                                Text(fmt.format(Date(h.ts)), color = Dim, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Thumb(pic: String, name: String) {
    Box(
        Modifier.width(56.dp).height(78.dp)
            .clip(RoundedCornerShape(7.dp)).background(Card2),
        contentAlignment = Alignment.Center
    ) {
        if (pic.isNotBlank()) AsyncImage(
            model = pic, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
        ) else Text(name.take(1), color = Pri, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyHint(title: String, sub: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("📭", fontSize = 32.sp)
            Spacer(Modifier.height(10.dp))
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(sub, color = Dim, fontSize = 11.5.sp)
        }
    }
}
