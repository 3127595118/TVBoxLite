package com.afuse.tvboxlite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.*
import com.afuse.tvboxlite.data.SpiderEngine
import com.afuse.tvboxlite.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val activity = this

        setContent {
            TvBoxTheme {
                val ctx = activity
                val scope = rememberCoroutineScope()

                var tab by remember { mutableIntStateOf(0) }
                var overlay by remember { mutableStateOf<Screen?>(null) }

                var config by remember { mutableStateOf<TvConfig?>(null) }
                var loading by remember { mutableStateOf(true) }
                var error by remember { mutableStateOf<String?>(null) }

                var configs by remember { mutableStateOf(Store.configs(ctx)) }
                var activeUrl by remember { mutableStateOf(Store.activeUrl(ctx)) }
                var prefs by remember { mutableStateOf(Store.playerPrefs(ctx)) }
                var vip by remember { mutableStateOf(VipState(token = Store.vipToken(ctx))) }

                var favs by remember { mutableStateOf(Store.favorites(ctx)) }
                var hist by remember { mutableStateOf(Store.history(ctx)) }

                fun loadConfig(url: String) {
                    loading = true; error = null
                    Store.setActive(ctx, url)
                    activeUrl = url
                    scope.launch {
                        try {
                            val json = withContext(Dispatchers.IO) { Net.get(url) }
                            val cfg = withContext(Dispatchers.Default) { ConfigParser.parse(json) }
                            Store.saveJson(ctx, url, json)
                            config = cfg
                            // 有 spider 字段就加载 JAR
                            if (cfg.spider.isNotBlank()) {
                                withContext(Dispatchers.IO) {
                                    SpiderEngine.init(ctx, cfg.spider)
                                }
                            }
                        } catch (e: Exception) {
                            error = e.message ?: "加载失败"
                            Store.cachedJson(ctx)?.let {
                                config = runCatching { ConfigParser.parse(it) }.getOrNull()
                            }
                        } finally {
                            loading = false
                        }
                    }
                }

                // 首次：拉配置 + 校验 VIP
                LaunchedEffect(Unit) {
                    loadConfig(activeUrl)
                    if (Store.vipToken(ctx).isNotBlank()) {
                        withContext(Dispatchers.IO) { Cloud.status(Store.vipToken(ctx)) }
                            .onSuccess { vip = it }
                    }
                }

                // ─── 覆盖层页面 ───
                val ov = overlay
                if (ov != null) {
                    when (ov) {
                        is Screen.Home -> {
                            val site = config?.sites?.firstOrNull { it.key == ov.siteKey }
                            if (site == null) overlay = null
                            else HomeScreen(
                                site = site,
                                onBack = { overlay = null },
                                onOpenDetail = { id -> overlay = Screen.Detail(site.key, id) }
                            )
                        }

                        is Screen.Detail -> {
                            val site = config?.sites?.firstOrNull { it.key == ov.siteKey }
                            if (site == null) overlay = null
                            else DetailScreen(
                                site = site,
                                vodId = ov.vodId,
                                isFav = favs.any { it.siteKey == ov.siteKey && it.vodId == ov.vodId },
                                onToggleFav = { name, pic ->
                                    Store.toggleFav(ctx, FavItem(ov.siteKey, ov.vodId, name, pic,
                                        System.currentTimeMillis()))
                                    favs = Store.favorites(ctx)
                                },
                                onBack = { overlay = null },
                                onPlay = { url, title, epName, headers ->
                                    Store.addHistory(ctx, HistoryItem(
                                        ov.siteKey, ov.vodId,
                                        favs.firstOrNull { it.vodId == ov.vodId }?.name
                                            ?: config?.sites?.firstOrNull { it.key == ov.siteKey }?.name
                                            ?: "",
                                        favs.firstOrNull { it.vodId == ov.vodId }?.pic ?: "",
                                        epName, System.currentTimeMillis()
                                    ))
                                    hist = Store.history(ctx)
                                    overlay = Screen.Play(url, title, headers)
                                }
                            )
                        }

                        is Screen.Play -> PlayerScreen(
                            url = ov.url,
                            title = ov.title,
                            prefs = prefs,
                            headers = ov.headers,
                            onBack = { overlay = null }
                        )

                        is Screen.Settings -> SettingsScreen(
                            activeUrl = activeUrl,
                            configs = configs,
                            prefs = prefs,
                            vip = vip,
                            onSwitch = { c ->
                                overlay = null
                                loadConfig(c.url)
                            },
                            onAdd = { c ->
                                Store.addConfig(ctx, c)
                                configs = Store.configs(ctx)
                                overlay = null
                                loadConfig(c.url)
                            },
                            onRemove = { c ->
                                Store.removeConfig(ctx, c.url)
                                configs = Store.configs(ctx)
                            },
                            onPrefs = { p ->
                                prefs = p
                                Store.savePlayerPrefs(ctx, p)
                            },
                            onBack = { overlay = null }
                        )

                        else -> overlay = null
                    }
                    return@TvBoxTheme
                }

                // ─── 主界面（4 个 Tab）───
                Scaffold(
                    containerColor = Bg,
                    bottomBar = {
                        NavigationBar(containerColor = Surf, tonalElevation = 0.dp) {
                            val items = listOf(
                                Triple("源", Icons.Default.Home, 0),
                                Triple("搜索", Icons.Default.Search, 1),
                                Triple("收藏", Icons.Default.Favorite, 2),
                                Triple("我的", Icons.Default.Person, 3)
                            )
                            items.forEach { (label, icon, idx) ->
                                NavigationBarItem(
                                    selected = tab == idx,
                                    onClick = { tab = idx },
                                    icon = { Icon(icon, null, modifier = Modifier.size(21.dp)) },
                                    label = { Text(label, fontSize = 10.5.sp,
                                        fontWeight = if (tab == idx) FontWeight.Bold else FontWeight.Normal) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Pri,
                                        selectedTextColor = Pri,
                                        unselectedIconColor = Dim,
                                        unselectedTextColor = Dim,
                                        indicatorColor = Card2
                                    )
                                )
                            }
                        }
                    }
                ) { pad ->
                    Box(Modifier.fillMaxSize().padding(pad)) {
                        when (tab) {
                            0 -> SiteListScreen(
                                config = config,
                                loading = loading,
                                error = error,
                                onRefresh = { loadConfig(activeUrl) },
                                onOpenSettings = { overlay = Screen.Settings },
                                onPick = { site -> overlay = Screen.Home(site.key) }
                            )

                            1 -> SearchScreen(
                                config = config,
                                vip = vip,
                                onOpenDetail = { sk, id -> overlay = Screen.Detail(sk, id) }
                            )

                            2 -> LibraryScreen(
                                favorites = favs,
                                history = hist,
                                onOpenDetail = { sk, id -> overlay = Screen.Detail(sk, id) },
                                onClearHistory = {
                                    Store.clearHistory(ctx); hist = Store.history(ctx)
                                },
                                onRemoveFav = { f ->
                                    Store.toggleFav(ctx, f); favs = Store.favorites(ctx)
                                }
                            )

                            else -> MineScreen(
                                vip = vip,
                                onVipChange = { v ->
                                    vip = v
                                    Store.saveVipToken(ctx, v.token)
                                },
                                onOpenSettings = { overlay = Screen.Settings }
                            )
                        }
                    }
                }

            }
        }
    }
}
