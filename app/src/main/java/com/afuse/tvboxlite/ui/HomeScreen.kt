package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import com.afuse.tvboxlite.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    site: Site,
    cols: Int = 3,
    tvMode: Boolean = false,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val api = remember(site.key) { SiteApi(site) }
    var home by remember { mutableStateOf<HomeData?>(null) }
    var curCat by remember { mutableStateOf<Category?>(null) }
    var page by remember { mutableStateOf(1) }
    var pageCount by remember { mutableStateOf(1) }
    var items by remember { mutableStateOf<List<Vod>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var filterSel by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    fun loadPage(cat: Category, p: Int) {
        loading = true
        error = null
        val f = filterSel.entries.joinToString("&") { "${it.key}=${it.value}" }
        scope.launch {
            try {
                val res = withContext(Dispatchers.IO) { api.category(cat.id, p, f) }
                items = if (p == 1) res.list else items + res.list
                page = res.page
                pageCount = res.pageCount
            } catch (e: Exception) {
                error = e.message ?: "加载失败"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(site.key) {
        try {
            val h = withContext(Dispatchers.IO) { api.home() }
            home = h
            h.categories.firstOrNull()?.let {
                curCat = it
                loadPage(it, 1)
            }
        } catch (e: Exception) {
            error = e.message ?: "首页加载失败"
            loading = false
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(site.name, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("API 源 · type=${site.type}", fontSize = 10.5.sp, color = Dim)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // 分类横滑
            // 最近更新快捷入口
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Button(
                    onClick = {
                        curCat = null
                        items = emptyList()
                        scope.launch {
                            loading = true
                            val r = withContext(Dispatchers.IO) { api.latest(1) }
                            items = r.list
                            page = r.page; pageCount = r.pageCount
                            loading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Card2)
                ) {
                    Text("🕐 最近更新", color = Ink, fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold)
                }
            }

            home?.let { h ->
                if (h.categories.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(h.categories) { cat ->
                            val on = curCat?.id == cat.id
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (on) Pri else Card)
                                    .clickable {
                                        if (curCat?.id != cat.id) {
                                            curCat = cat
                                            filterSel = emptyMap()
                                            items = emptyList()
                                            loadPage(cat, 1)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    cat.name,
                                    color = if (on) androidx.compose.ui.graphics.Color.White else Dim,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // 筛选器
            val keys = home?.filters?.get(curCat?.id) ?: emptyList()
            if (keys.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    keys.take(3).forEach { fk ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                fk.name, color = Dim, fontSize = 10.5.sp,
                                modifier = Modifier.width(46.dp), maxLines = 1
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    val on = filterSel[fk.key].isNullOrBlank()
                                    Chip("全部", on) {
                                        filterSel = filterSel - fk.key
                                        curCat?.let { loadPage(it, 1) }
                                    }
                                }
                                items(fk.values) { (n, v) ->
                                    val on = filterSel[fk.key] == v
                                    Chip(n, on) {
                                        filterSel = filterSel + (fk.key to v)
                                        curCat?.let { loadPage(it, 1) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols.coerceIn(2, 5)),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    gridItems(items, key = { it.id + it.name }) { v ->
                        VodCard(v, tvMode) { onOpenDetail(v.id) }
                    }
                    item {
                        if (loading) {
                            Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Pri, modifier = Modifier.size(24.dp))
                            }
                        } else if (page < pageCount && items.isNotEmpty()) {
                            Box(
                                Modifier.fillMaxWidth().padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(onClick = {
                                    if (curCat == null) {
                                        scope.launch {
                                            loading = true
                                            val r = withContext(Dispatchers.IO) { api.latest(page + 1) }
                                            items = items + r.list
                                            page = r.page; pageCount = r.pageCount
                                            loading = false
                                        }
                                    } else {
                                        loadPage(curCat!!, page + 1)
                                    }
                                }) {
                                    Text("加载更多（${page}/${pageCount}）", color = Pri, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }

                if (items.isEmpty() && loading) {
                    GridSkeleton(cols = cols)
                }

                error?.let { msg ->
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("出错了", color = Err, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(msg, color = Dim, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { curCat?.let { loadPage(it, 1) } }) { Text("重试") }
                    }
                }
            }
        }
    }
}

@Composable
private fun VodCard(v: Vod, tvMode: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }
        .then(if (tvMode) Modifier.padding(4.dp) else Modifier)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(10.dp))
                .background(Card)
        ) {
            if (v.pic.isNotBlank()) {
                AsyncImage(
                    model = v.pic,
                    contentDescription = v.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(v.name.take(1), color = Pri, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (v.remarks.isNotBlank()) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(androidx.compose.ui.graphics.Color(0xCC000000))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(v.remarks, color = androidx.compose.ui.graphics.Color.White, fontSize = 9.5.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            v.name,
            color = Ink, fontSize = 12.5.sp, lineHeight = 16.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) Pri.copy(alpha = 0.25f) else Card)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text,
            color = if (selected) Pri else Dim,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
