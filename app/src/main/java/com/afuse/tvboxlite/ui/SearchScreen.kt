package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afuse.tvboxlite.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SearchHit(val siteName: String, val siteKey: String, val vod: Vod)

@Composable
fun SearchScreen(
    config: TvConfig?,
    vip: VipState,
    onOpenDetail: (String, String) -> Unit
) {
    var kw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var hits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val kb = LocalSoftwareKeyboardController.current

    fun doSearch() {
        val q = kw.trim()
        if (q.isEmpty() || config == null) return
        kb?.hide()
        busy = true; msg = null; hits = emptyList()
        scope.launch {
            // 免费版只搜第一个源；VIP 全源并发
            val sites = config.sites.filter { it.playable }
            val use = if (Cloud.canUseCrossSearch(vip)) sites else sites.take(1)
            if (use.isEmpty()) {
                msg = "没有可搜索的 API 型源"
                busy = false
                return@launch
            }
            val acc = mutableListOf<SearchHit>()
            for (s in use) {
                try {
                    val r = withContext(Dispatchers.IO) { SiteApi(s).search(q) }
                    acc += r.map { SearchHit(s.name, s.key, it) }
                } catch (_: Exception) {
                }
            }
            hits = acc
            if (acc.isEmpty()) msg = "没有找到「$q」"
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        // 搜索框
        Row(
            Modifier.fillMaxWidth().background(Surf).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f).height(40.dp)
                    .clip(RoundedCornerShape(20.dp)).background(Card)
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = Dim, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                TextField(
                    value = kw, onValueChange = { kw = it },
                    placeholder = { Text("搜索影片、剧集", color = Dim, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        focusedTextColor = Ink, unfocusedTextColor = Ink
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { doSearch() })
                )
            }
            Spacer(Modifier.width(9.dp))
            Button(
                onClick = { doSearch() },
                enabled = !busy && kw.isNotBlank(),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Pri),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) { Text("搜索", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }

        if (!Cloud.canUseCrossSearch(vip)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(
                    "免费版仅搜索第一个源 · 开通 VIP 可全源搜索",
                    color = Warn, fontSize = 10.5.sp
                )
            }
        }

        Box(Modifier.fillMaxSize()) {
            when {
                busy -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Pri)
                        Spacer(Modifier.height(12.dp))
                        Text("搜索中…", color = Dim, fontSize = 12.sp)
                    }
                }

                msg != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(msg!!, color = Dim, fontSize = 13.sp)
                }

                hits.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 34.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("输入关键词开始搜索", color = Dim, fontSize = 12.5.sp)
                    }
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text("${hits.size} 个结果", color = Dim, fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 4.dp))
                    }
                    items(hits, key = { it.siteKey + it.vod.id }) { h ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(Card).clickable { onOpenDetail(h.siteKey, h.vod.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.width(56.dp).height(78.dp)
                                    .clip(RoundedCornerShape(7.dp)).background(Card2)
                            ) {
                                if (h.vod.pic.isNotBlank()) AsyncImage(
                                    model = h.vod.pic, contentDescription = null,
                                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.vod.name, color = Ink, fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                val meta = listOfNotNull(
                                    h.vod.year.takeIf { it.isNotBlank() },
                                    h.vod.area.takeIf { it.isNotBlank() },
                                    h.vod.remarks.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) Text(meta, color = Dim, fontSize = 10.5.sp,
                                    maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                Text(h.siteName, color = Pri, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
