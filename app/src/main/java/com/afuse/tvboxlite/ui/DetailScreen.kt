package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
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
import com.afuse.tvboxlite.data.Site
import com.afuse.tvboxlite.data.SiteApi
import com.afuse.tvboxlite.data.SpiderEngine
import com.afuse.tvboxlite.data.VodDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    site: Site,
    vodId: String,
    resumeProgress: com.afuse.tvboxlite.data.Progress?,
    isFav: Boolean,
    onToggleFav: (String, String) -> Unit,
    onClearProgress: () -> Unit,
    onBack: () -> Unit,
    onOpenRelated: ((String) -> Unit)? = null,
    onPlay: (String, String, String, Int, Map<String, String>) -> Unit
) {
    val api = remember(site.key) { SiteApi(site) }
    var detail by remember { mutableStateOf<VodDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var lineIdx by remember { mutableStateOf(0) }
    var resolving by remember { mutableStateOf<String?>(null) }
    var related by remember { mutableStateOf<List<com.afuse.tvboxlite.data.Vod>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(vodId) {
        try {
            detail = withContext(Dispatchers.IO) { api.detail(vodId) }
            detail?.let { d ->
                related = withContext(Dispatchers.IO) { api.related(d.name, vodId) }
            }
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        detail?.name ?: "详情",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
                },
                actions = {
                    IconButton(onClick = {
                        detail?.let { onToggleFav(it.name, it.pic) }
                    }) {
                        Icon(
                            if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            null,
                            tint = if (isFav) Warn else Dim
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Pri)
                }

                error != null || detail == null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("无法获取详情", color = Err, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(error ?: "该源可能不支持此内容", color = Dim, fontSize = 12.sp)
                }

                else -> {
                    val d = detail!!
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        // 续播提示
                        resumeProgress?.let { p ->
                            if (p.positionMs > 0 && p.percent < 95) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Card2)
                                        .clickable {
                                            // 直接续播上次那集
                                            val eps = d.playUrl.getOrNull(p.epIndex.coerceAtMost(d.playUrl.lastIndex)) ?: emptyList()
                                            val ep = eps.getOrNull(0)
                                            if (ep != null) {
                                                val flag = d.playFrom.getOrNull(p.epIndex.coerceAtMost(d.playFrom.lastIndex)).orEmpty()
                                                scope.launch {
                                                    val r = withContext(Dispatchers.IO) {
                                                        runCatching { api.resolvePlay(flag, ep.second) }.getOrNull()
                                                    }
                                                    if (r != null && r.url.isNotBlank()) {
                                                        onPlay(r.url, "${d.name} ${ep.first}", ep.first, 0, r.headers)
                                                    }
                                                }
                                            }
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("▶️", fontSize = 16.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("继续观看 ${p.epName}", color = Ink, fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold)
                                        Text("已看 ${p.percent}% · 剩 ${p.remainingMin} 分钟",
                                            color = Dim, fontSize = 10.5.sp)
                                    }
                                    TextButton(onClick = onClearProgress) {
                                        Text("清除", color = Err, fontSize = 11.sp)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }

                        // 头部信息
                        Row(Modifier.fillMaxWidth().padding(16.dp)) {
                            Box(
                                Modifier
                                    .width(110.dp)
                                    .aspectRatio(0.72f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Card)
                            ) {
                                if (d.pic.isNotBlank()) AsyncImage(
                                    model = d.pic, contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(8.dp))
                                val meta = listOfNotNull(
                                    d.year.takeIf { it.isNotBlank() },
                                    d.area.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, color = Dim, fontSize = 11.5.sp)
                                    Spacer(Modifier.height(4.dp))
                                }
                                if (d.director.isNotBlank()) {
                                    Text("导演：${d.director}", color = Dim, fontSize = 11.sp, maxLines = 1)
                                    Spacer(Modifier.height(2.dp))
                                }
                                if (d.actor.isNotBlank()) {
                                    Text("主演：${d.actor}", color = Dim, fontSize = 11.sp, maxLines = 2,
                                        overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        if (d.content.isNotBlank()) {
                            Text(
                                d.content,
                                color = Dim, fontSize = 11.5.sp, lineHeight = 18.sp,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                maxLines = 6, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(16.dp))
                        }

                        // 播放线路
                        if (d.playFrom.size > 1) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(d.playFrom.indices.toList()) { i ->
                                    val on = i == lineIdx
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (on) Pri else Card)
                                            .clickable { lineIdx = i }
                                            .padding(horizontal = 13.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            d.playFrom.getOrNull(i).orEmpty().ifBlank { "线路${i + 1}" },
                                            color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        // 选集
                        val eps = d.playUrl.getOrNull(lineIdx) ?: emptyList()
                        if (eps.isEmpty()) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("该线路暂无播放地址", color = Dim, fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                "选集（${eps.size}）",
                                color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                            ) {
                                gridItems(eps) { ep ->
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Card)
                                            .clickable {
                                                val flag = d.playFrom.getOrNull(lineIdx).orEmpty()
                                                val epName = ep.first
                                                scope.launch {
                                                    resolving = epName
                                                    val r = withContext(Dispatchers.IO) {
                                                        runCatching { api.resolvePlay(flag, ep.second) }.getOrNull()
                                                    }
                                                    resolving = null
                                                    if (r != null && r.url.isNotBlank()) {
                                                        onPlay(r.url, "${d.name} $epName", epName, eps.indexOf(ep), r.headers)
                                                    } else {
                                                        error = SpiderEngine.error() ?: "无法解析播放地址"
                                                    }
                                                }
                                            }
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (resolving == ep.first) "…" else ep.first,
                                            color = if (resolving == ep.first) Pri else Ink,
                                            fontSize = 11.5.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        // 相关推荐
                        if (related.isNotEmpty()) {
                            Spacer(Modifier.height(18.dp))
                            Text("相关推荐", color = Ink, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp))
                            Spacer(Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(related) { v ->
                                    Column(Modifier.width(100.dp).clickable { onOpenRelated?.invoke(v.id) }) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(0.72f)
                                            .clip(RoundedCornerShape(8.dp)).background(Card2)) {
                                            if (v.pic.isNotBlank()) coil.compose.AsyncImage(
                                                model = v.pic, contentDescription = null,
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize())
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Text(v.name, color = Ink, fontSize = 11.sp, maxLines = 2,
                                            overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
