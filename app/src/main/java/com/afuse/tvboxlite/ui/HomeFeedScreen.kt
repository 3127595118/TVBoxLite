package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.afuse.tvboxlite.data.Category
import com.afuse.tvboxlite.data.Site
import com.afuse.tvboxlite.data.SiteApi
import com.afuse.tvboxlite.data.Vod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class FeedSection(val title: String, val items: List<Vod>, val catId: String?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    site: Site,
    siteCount: Int,
    cols: Int = 3,
    tvMode: Boolean = false,
    onOpenDetail: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSourcePicker: () -> Unit
) {
    val api = remember(site.key) { SiteApi(site) }
    val scope = rememberCoroutineScope()

    var banner by remember { mutableStateOf<List<Vod>>(emptyList()) }
    var sections by remember { mutableStateOf<List<FeedSection>>(emptyList()) }
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(site.key) {
        loading = true
        error = null
        banner = emptyList()
        sections = emptyList()
        try {
            val h = withContext(Dispatchers.IO) { api.home() }
            categories = h.categories

            val built = mutableListOf<FeedSection>()
            val first = h.categories.firstOrNull()

            // 第一个分类 -> banner + 第一个分区
            if (first != null) {
                val p1 = withContext(Dispatchers.IO) {
                    runCatching { api.category(first.id, 1) }.getOrNull()
                }
                if (p1 != null && p1.list.isNotEmpty()) {
                    banner = p1.list.take(5)
                    built += FeedSection(first.name, p1.list, first.id)
                }
            }

            // 最近更新（部分源不支持，失败忽略）
            val latest = withContext(Dispatchers.IO) {
                runCatching { api.latest(1) }.getOrNull()
            }
            if (latest != null && latest.list.isNotEmpty()) {
                built.add(0, FeedSection("最近更新", latest.list, null))
                if (banner.isEmpty()) banner = latest.list.take(5)
            }

            // 再补 1-2 个分类
            for (c in h.categories.drop(1).take(2)) {
                val p = withContext(Dispatchers.IO) {
                    runCatching { api.category(c.id, 1) }.getOrNull()
                }
                if (p != null && p.list.isNotEmpty()) {
                    built += FeedSection(c.name, p.list, c.id)
                }
            }

            sections = built
            if (banner.isEmpty() && built.isEmpty()) {
                error = "这个源没有返回内容"
            }
        } catch (e: Exception) {
            error = e.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(Bg),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // ═══ 顶栏（叠在 banner 上）═══
        item {
            Box {
                // banner
                if (banner.isNotEmpty()) {
                    BannerCarousel(
                        items = banner,
                        onPick = { onOpenDetail(it.id) }
                    )
                } else {
                    Box(
                        Modifier.fillMaxWidth().height(200.dp)
                            .background(Brush.verticalGradient(listOf(Card2, Bg)))
                    )
                }

                // 顶栏浮层
                Row(
                    Modifier.fillMaxWidth()
                        .background(Brush.verticalGradient(
                            listOf(Color(0xCC000000), Color(0x00000000))))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TVBox", color = Color.White, fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(10.dp))
                    // 源切换器
                    Row(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(Color(0x33FFFFFF))
                            .clickable { onOpenSourcePicker() }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            site.name,
                            color = Color.White, fontSize = 11.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 110.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("▾", color = Color.White, fontSize = 10.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onOpenSearch, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Search, "搜索", tint = Color.White,
                            modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Settings, "设置", tint = Color.White,
                            modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // ═══ 加载 / 错误 ═══
        if (loading) {
            item { GridSkeleton(cols = cols, rows = 2) }
        }

        error?.let { msg ->
            item {
                Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("⚠️", fontSize = 30.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("内容加载失败", color = Ink, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(msg, color = Dim, fontSize = 11.5.sp)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { onOpenSourcePicker() }) {
                        Text("换个源试试", fontSize = 12.5.sp)
                    }
                }
            }
        }

        // ═══ 分区 ═══
        items(sections, key = { it.title }) { sec ->
            SectionRow(
                title = sec.title,
                items = sec.items,
                onPick = { onOpenDetail(it.id) }
            )
        }
    }
}

/* ────────── Banner 轮播 ────────── */

@Composable
private fun BannerCarousel(items: List<Vod>, onPick: (Vod) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    // 自动轮播
    LaunchedEffect(items.size) {
        if (items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(5000)
            val next = (pagerState.currentPage + 1) % items.size
            runCatching { pagerState.animateScrollToPage(next) }
        }
    }

    Box(Modifier.fillMaxWidth().height(280.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val v = items[page]
            Box(Modifier.fillMaxSize().clickable { onPick(v) }) {
                if (v.pic.isNotBlank()) {
                    AsyncImage(
                        model = v.pic, contentDescription = v.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Card2, Bg))))
                }
                // 底部渐变，让文字可读
                Box(Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.45f to Color(0x00000000),
                        1f to Color(0xF20E1117)
                    )
                ))
                // 文字信息
                Column(
                    Modifier.align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 16.dp, bottom = 40.dp)
                ) {
                    if (v.remarks.isNotBlank()) {
                        Box(
                            Modifier.clip(RoundedCornerShape(5.dp))
                                .background(Pri)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(v.remarks, color = Color.White, fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(7.dp))
                    }
                    Text(v.name, color = Color.White, fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    val meta = listOfNotNull(
                        v.year.takeIf { it.isNotBlank() },
                        v.area.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, color = Color(0xCCFFFFFF), fontSize = 11.5.sp)
                    }
                }
            }
        }

        // 页码指示器
        if (items.size > 1) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items.forEachIndexed { i, _ ->
                    Box(
                        Modifier.size(if (i == pagerState.currentPage) 16.dp else 6.dp, 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == pagerState.currentPage) Pri
                                else Color(0x66FFFFFF)
                            )
                    )
                }
            }
        }
    }
}

/* ────────── 横滑分区 ────────── */

@Composable
private fun SectionRow(title: String, items: List<Vod>, onPick: (Vod) -> Unit) {
    Column(Modifier.padding(top = 18.dp, bottom = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.weight(1f).height(1.dp)
                    .background(Brush.horizontalGradient(
                        listOf(Line, Color(0x00000000))))
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items.take(20), key = { it.id + it.name }) { v ->
                PosterCard(v, onPick)
            }
        }
    }
}

@Composable
private fun PosterCard(v: Vod, onPick: (Vod) -> Unit) {
    Column(Modifier.width(112.dp).clickable { onPick(v) }) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(0.7f)
                .clip(RoundedCornerShape(11.dp))
                .background(Card)
        ) {
            if (v.pic.isNotBlank()) {
                AsyncImage(
                    model = v.pic, contentDescription = v.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(v.name.take(1), color = Pri, fontSize = 22.sp,
                        fontWeight = FontWeight.Bold)
                }
            }
            // 底部渐变 + 备注
            if (v.remarks.isNotBlank()) {
                Box(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter).height(32.dp)
                        .background(Brush.verticalGradient(
                            listOf(Color(0x00000000), Color(0xCC000000))))
                )
                Text(
                    v.remarks, color = Color(0xEEFFFFFF), fontSize = 9.5.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            v.name, color = Ink, fontSize = 12.sp, lineHeight = 16.sp,
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
    }
}
