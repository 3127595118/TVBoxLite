package com.afuse.tvboxlite

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.*
import com.afuse.tvboxlite.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val activity = this
        CrashHandler(this).install()
        AppCtx.set(this)
        LogBook.attach(this)
        LogBook.add("I", "TVBox Lite 启动 v${BuildConfig.VERSION_NAME}")

        setContent {
            val ctx0 = activity
            var uiSeed by remember { mutableIntStateOf(0) }
            val initialUi = remember { Store.uiPrefs(ctx0) }
            LaunchedEffect(Unit) {
                ThemeState.dark = initialUi.darkTheme
                ThemeState.accent = initialUi.accent
            }

            TvBoxTheme {
                val ctx = activity
                val scope = rememberCoroutineScope()

                // 主题key，改动时强制整棵树重组
                key(uiSeed) {
                var tab by remember { mutableIntStateOf(0) }
                var overlay by remember { mutableStateOf<Screen?>(null) }

                var config by remember { mutableStateOf<TvConfig?>(null) }
                var loading by remember { mutableStateOf(true) }
                var error by remember { mutableStateOf<String?>(null) }

                var configs by remember { mutableStateOf(Store.configs(ctx)) }
                var activeUrl by remember { mutableStateOf(Store.activeUrl(ctx)) }
                var prefs by remember { mutableStateOf(Store.playerPrefs(ctx)) }
                var uiPrefs by remember { mutableStateOf(Store.uiPrefs(ctx)) }

                var favs by remember { mutableStateOf(Store.favorites(ctx)) }
                var hist by remember { mutableStateOf(Store.history(ctx)) }
                var progresses by remember { mutableStateOf(Store.progress(ctx)) }
                var update by remember { mutableStateOf<UpdateInfo?>(null) }
                var blocked by remember { mutableStateOf(Store.blockedSites(ctx)) }
                var selectedSiteKey by remember { mutableStateOf(Store.selectedSite(ctx)) }
                var showSourcePicker by remember { mutableStateOf(false) }

                // 返回键：弹层 → 关闭；覆盖页 → 回主界面；Tab≠0 → 回第一个 Tab；否则交给系统
                BackHandler(enabled = showSourcePicker || overlay != null || tab != 0) {
                    when {
                        showSourcePicker -> showSourcePicker = false
                        overlay != null -> overlay = null
                        tab != 0 -> tab = 0
                    }
                }

                fun loadConfig(url: String) {
                    loading = true; error = null
                    Store.setActive(ctx, url)
                    activeUrl = url
                    scope.launch {
                        try {
                            val json = withContext(Dispatchers.IO) { Net.get(url) }
                            val cfg = withContext(Dispatchers.Default) { ConfigParser.parse(json) }
                            Store.saveJson(ctx, url, json)
                            // 先初始化 spider，再放出 config，避免首页抢跑
                            SpiderEngine.attach(ctx)
                            if (cfg.spider.isNotBlank()) {
                                SpiderEngine.setUrl(cfg.spider)
                                try {
                                    withContext(Dispatchers.IO) {
                                        SpiderEngine.init(ctx, cfg.spider)
                                    }
                                    if (SpiderEngine.isReady()) LogBook.add("I", "Spider 就绪")
                                    else LogBook.add("E", "Spider 未就绪: ${SpiderEngine.error()}")
                                } catch (e: Throwable) {
                                    LogBook.add("E", "Spider 初始化异常: ${e.javaClass.simpleName}: ${e.message}")
                                }
                            }
                            config = cfg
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

                LaunchedEffect(Unit) { loadConfig(activeUrl) }

                // 配置就绪后，自动选中上次的源或第一个可用源
                LaunchedEffect(config) {
                    val cfg = config ?: return@LaunchedEffect
                    val avail = cfg.sites.filter { it.playable && !blocked.contains(it.key) }
                    if (avail.isEmpty()) return@LaunchedEffect
                    if (avail.none { it.key == selectedSiteKey }) {
                        selectedSiteKey = avail.first().key
                        Store.saveSelectedSite(ctx, selectedSiteKey)
                    }
                }

                fun checkUpdate() {
                    scope.launch {
                        val r = withContext(Dispatchers.IO) {
                            UpdateChecker.check(BuildConfig.VERSION_NAME)
                        }
                        update = r
                        if (r?.hasUpdate == true) {
                            val i = Intent(Intent.ACTION_VIEW, Uri.parse(r.url))
                            runCatching { ctx.startActivity(i) }
                        }
                    }
                }

                // 覆盖层有效性检查：站点被删/换配置时自动关闭（不在组合期间写状态）
                LaunchedEffect(overlay, config) {
                    val o = overlay ?: return@LaunchedEffect
                    val cfg = config ?: return@LaunchedEffect
                    val invalid = when (o) {
                        is Screen.Home -> cfg.sites.none { it.key == o.siteKey }
                        is Screen.Detail -> cfg.sites.none { it.key == o.siteKey }
                        else -> false
                    }
                    if (invalid) overlay = null
                }

                // ─── 覆盖层 ───
                val ov = overlay
                if (ov != null) {
                    when (ov) {
                        is Screen.Home -> {
                            val site = config?.sites?.firstOrNull { it.key == ov.siteKey }
                            if (site != null) HomeScreen(
                                site = site,
                                cols = if (uiPrefs.tvMode) 3 else uiPrefs.gridCols,
                                tvMode = uiPrefs.tvMode,
                                onBack = { overlay = null },
                                onOpenDetail = { id -> overlay = Screen.Detail(site.key, id) }
                            )
                        }

                        is Screen.Detail -> {
                            val site = config?.sites?.firstOrNull { it.key == ov.siteKey }
                            if (site != null) {
                                val prog = progresses.firstOrNull {
                                    it.siteKey == ov.siteKey && it.vodId == ov.vodId
                                }
                                DetailScreen(
                                    site = site,
                                    vodId = ov.vodId,
                                    resumeProgress = prog,
                                    isFav = favs.any { it.siteKey == ov.siteKey && it.vodId == ov.vodId },
                                    onToggleFav = { name, pic ->
                                        Store.toggleFav(ctx, FavItem(ov.siteKey, ov.vodId, name, pic,
                                            System.currentTimeMillis()))
                                        favs = Store.favorites(ctx)
                                    },
                                    onClearProgress = {
                                        Store.removeProgress(ctx, ov.siteKey, ov.vodId)
                                        progresses = Store.progress(ctx)
                                    },
                                    onBack = { overlay = null },
                                    onOpenRelated = { id -> overlay = Screen.Detail(site.key, id) },
                                    onPlay = { url, title, epName, epIdx, headers ->
                                        overlay = Screen.Play(url, title, headers, epName, epIdx,
                                            ov.siteKey, ov.vodId,
                                            progresses.firstOrNull {
                                                it.siteKey == ov.siteKey && it.vodId == ov.vodId && it.epIndex == epIdx
                                            }?.positionMs ?: 0L,
                                            prefs.playerType, fileName = null
                                        )
                                    }
                                )
                            }
                        }

                        is Screen.Play -> PlayerScreen(
                            url = ov.url,
                            title = ov.title,
                            prefs = prefs,
                            headers = ov.headers,
                            startPositionMs = ov.startPositionMs,
                            hasNext = false,
                            onNext = {},
                            onProgress = { pos, dur ->
                                Store.saveProgress(ctx, Progress(
                                    ov.siteKey, ov.vodId, ov.title, "", ov.epName, ov.epName,
                                    ov.epIndex, pos, dur, System.currentTimeMillis()
                                ))
                                progresses = Store.progress(ctx)
                            },
                            onBack = { overlay = null }
                        )

                        is Screen.Settings -> SettingsScreen(
                            activeUrl = activeUrl,
                            configs = configs,
                            prefs = prefs,
                            uiPrefs = uiPrefs,
                            onSwitch = { c -> overlay = null; loadConfig(c.url) },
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
                            onPrefs = { p -> prefs = p; Store.savePlayerPrefs(ctx, p) },
                            onUiPrefs = { u ->
                                uiPrefs = u
                                Store.saveUiPrefs(ctx, u)
                                ThemeState.dark = u.darkTheme
                                ThemeState.accent = u.accent
                                uiSeed++
                            },
                            onQrResult = { url ->
                                Store.addConfig(ctx, CfgEntry("扫码配置", url))
                                configs = Store.configs(ctx)
                                overlay = null
                                loadConfig(url)
                            },
                            onClearCache = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        ctx.filesDir.listFiles()?.filter {
                                            it.name == "spider" || it.name == "opt"
                                        }?.forEach { it.deleteRecursively() }
                                    }
                                    LogBook.add("I", "缓存已清理")
                                    loadConfig(activeUrl)
                                }
                                overlay = null
                            },
                            onBack = { overlay = null }
                        )

                        is Screen.About -> AboutScreen(onBack = { overlay = null })
                        is Screen.Logs -> LogScreen(onBack = { overlay = null })
                        is Screen.Backup -> BackupScreen(onBack = { overlay = null })
                        else -> Unit
                    }
                } else {

                // ─── 主界面 ───
                Scaffold(
                    containerColor = Bg,
                    bottomBar = {
                        NavigationBar(containerColor = Surf, tonalElevation = 0.dp) {
                            listOf(
                                Triple("源", Icons.Default.Home, 0),
                                Triple("搜索", Icons.Default.Search, 1),
                                Triple("收藏", Icons.Default.Favorite, 2),
                                Triple("我的", Icons.Default.Person, 3)
                            ).forEach { (label, icon, idx) ->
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
                            0 -> {
                                val site = config?.sites?.firstOrNull { it.key == selectedSiteKey }
                                if (site != null) {
                                    HomeFeedScreen(
                                        site = site,
                                        cols = uiPrefs.gridCols,
                                        tvMode = uiPrefs.tvMode,
                                        onOpenDetail = { id -> overlay = Screen.Detail(site.key, id) },
                                        onOpenSearch = { tab = 1 },
                                        onOpenSettings = { overlay = Screen.Settings },
                                        onOpenSourcePicker = { showSourcePicker = true }
                                    )
                                } else {
                                    SiteListScreen(
                                        config = config, blocked = blocked, loading = loading, error = error,
                                        onRefresh = { loadConfig(activeUrl) },
                                        onOpenSettings = { overlay = Screen.Settings },
                                        onToggleBlock = { k ->
                                            Store.toggleBlocked(ctx, k)
                                            blocked = Store.blockedSites(ctx)
                                        },
                                        onPick = { s ->
                                            selectedSiteKey = s.key
                                            Store.saveSelectedSite(ctx, s.key)
                                        }
                                    )
                                }
                            }

                            1 -> SearchScreen(
                                config = config,
                                onOpenDetail = { sk, id -> overlay = Screen.Detail(sk, id) }
                            )

                            2 -> LibraryScreen(
                                favorites = favs,
                                history = hist,
                                progresses = progresses,
                                onOpenDetail = { sk, id -> overlay = Screen.Detail(sk, id) },
                                onClearHistory = { Store.clearHistory(ctx); hist = Store.history(ctx) },
                                onClearProgress = { Store.clearProgress(ctx); progresses = Store.progress(ctx) },
                                onRemoveFav = { f -> Store.toggleFav(ctx, f); favs = Store.favorites(ctx) }
                            )

                            else -> MineScreen(
                                update = update,
                                onCheckUpdate = { checkUpdate() },
                                onOpenSettings = { overlay = Screen.Settings },
                                onOpenAbout = { overlay = Screen.About },
                                onOpenLogs = { overlay = Screen.Logs },
                                onOpenBackup = { overlay = Screen.Backup },
                                progressCount = progresses.size,
                                favCount = favs.size,
                                cfgCount = configs.size
                            )
                        }
                    }

                    // 换源弹层
                    if (showSourcePicker) {
                        SourcePickerSheet(
                            config = config,
                            currentKey = selectedSiteKey,
                            blocked = blocked,
                            onPick = { s ->
                                selectedSiteKey = s.key
                                Store.saveSelectedSite(ctx, s.key)
                                showSourcePicker = false
                            },
                            onToggleBlock = { k ->
                                Store.toggleBlocked(ctx, k)
                                blocked = Store.blockedSites(ctx)
                            },
                            onOpenSettings = {
                                showSourcePicker = false
                                overlay = Screen.Settings
                            },
                            onDismiss = { showSourcePicker = false }
                        )
                    }
                }
                } // else (overlay == null)
                } // key(uiSeed)
            }
        }
    }
}
