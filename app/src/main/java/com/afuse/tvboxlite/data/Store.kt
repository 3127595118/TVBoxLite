package com.afuse.tvboxlite.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object Store {
    private const val P = "tvbox_lite"
    private fun sp(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)

    const val DEFAULT_URL = "https://bus.fddei.eu.cc/static/fongmi.json"

    // ───── 配置列表 ─────
    fun configs(ctx: Context): List<CfgEntry> {
        val raw = sp(ctx).getString("cfgs", null) ?: return listOf(CfgEntry("默认", DEFAULT_URL))
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                CfgEntry(o.optString("name"), o.optString("url"))
            }
        }.getOrElse { listOf(CfgEntry("默认", DEFAULT_URL)) }
    }

    fun saveConfigs(ctx: Context, list: List<CfgEntry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("name", it.name).put("url", it.url))
        }
        sp(ctx).edit().putString("cfgs", arr.toString()).apply()
    }

    fun addConfig(ctx: Context, entry: CfgEntry) {
        val l = configs(ctx).filterNot { it.url == entry.url }.toMutableList()
        l.add(0, entry)
        saveConfigs(ctx, l.take(20))
    }

    fun removeConfig(ctx: Context, url: String) {
        saveConfigs(ctx, configs(ctx).filterNot { it.url == url })
    }

    var currentUrl: String? = null   // 内存态，由 MainActivity 维护

    fun activeUrl(ctx: Context): String =
        currentUrl ?: sp(ctx).getString("cur_url", null) ?: configs(ctx).firstOrNull()?.url ?: DEFAULT_URL

    fun setActive(ctx: Context, url: String) {
        currentUrl = url
        sp(ctx).edit().putString("cur_url", url).apply()
    }

    fun cachedJson(ctx: Context): String? = sp(ctx).getString("cfg_json", null)

    fun saveJson(ctx: Context, url: String, json: String) {
        sp(ctx).edit().putString("cfg_json", json).putString("cfg_url", url).apply()
    }

    // ───── 观看记录 ─────
    fun history(ctx: Context): List<HistoryItem> {
        val raw = sp(ctx).getString("hist", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                HistoryItem(
                    o.optString("s"), o.optString("id"), o.optString("n"),
                    o.optString("p"), o.optString("ep"), o.optLong("ts")
                )
            }
        }.getOrElse { emptyList() }
    }

    fun addHistory(ctx: Context, h: HistoryItem) {
        val l = history(ctx).filterNot { it.siteKey == h.siteKey && it.vodId == h.vodId }.toMutableList()
        l.add(0, h)
        val arr = JSONArray()
        l.take(100).forEach {
            arr.put(JSONObject().put("s", it.siteKey).put("id", it.vodId).put("n", it.name)
                .put("p", it.pic).put("ep", it.episode).put("ts", it.ts))
        }
        sp(ctx).edit().putString("hist", arr.toString()).apply()
    }

    fun clearHistory(ctx: Context) = sp(ctx).edit().remove("hist").apply()

    // ───── 收藏 ─────
    fun favorites(ctx: Context): List<FavItem> {
        val raw = sp(ctx).getString("fav", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                FavItem(o.optString("s"), o.optString("id"), o.optString("n"),
                    o.optString("p"), o.optLong("ts"))
            }
        }.getOrElse { emptyList() }
    }

    fun isFav(ctx: Context, siteKey: String, vodId: String) =
        favorites(ctx).any { it.siteKey == siteKey && it.vodId == vodId }

    fun toggleFav(ctx: Context, f: FavItem): Boolean {
        val cur = favorites(ctx).toMutableList()
        val idx = cur.indexOfFirst { it.siteKey == f.siteKey && it.vodId == f.vodId }
        val added: Boolean
        if (idx >= 0) { cur.removeAt(idx); added = false } else { cur.add(0, f); added = true }
        val arr = JSONArray()
        cur.forEach {
            arr.put(JSONObject().put("s", it.siteKey).put("id", it.vodId).put("n", it.name)
                .put("p", it.pic).put("ts", it.ts))
        }
        sp(ctx).edit().putString("fav", arr.toString()).apply()
        return added
    }

    // ───── 播放进度 ─────
    fun progress(ctx: Context): List<Progress> {
        val raw = sp(ctx).getString("prog", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Progress(
                    o.optString("s"), o.optString("id"), o.optString("n"), o.optString("p"),
                    o.optString("f"), o.optString("ep"), o.optInt("ei"),
                    o.optLong("pos"), o.optLong("dur"), o.optLong("ts")
                )
            }
        }.getOrElse { emptyList() }
    }

    fun getProgress(ctx: Context, siteKey: String, vodId: String): Progress? =
        progress(ctx).firstOrNull { it.siteKey == siteKey && it.vodId == vodId }

    fun saveProgress(ctx: Context, p: Progress) {
        val l = progress(ctx).filterNot { it.siteKey == p.siteKey && it.vodId == p.vodId }.toMutableList()
        l.add(0, p)
        val arr = JSONArray()
        l.take(200).forEach {
            arr.put(JSONObject().put("s", it.siteKey).put("id", it.vodId).put("n", it.name)
                .put("p", it.pic).put("f", it.flag).put("ep", it.epName).put("ei", it.epIndex)
                .put("pos", it.positionMs).put("dur", it.durationMs).put("ts", it.ts))
        }
        sp(ctx).edit().putString("prog", arr.toString()).apply()
    }

    fun removeProgress(ctx: Context, siteKey: String, vodId: String) {
        val l = progress(ctx).filterNot { it.siteKey == siteKey && it.vodId == vodId }
        val arr = JSONArray()
        l.forEach {
            arr.put(JSONObject().put("s", it.siteKey).put("id", it.vodId).put("n", it.name)
                .put("p", it.pic).put("f", it.flag).put("ep", it.epName).put("ei", it.epIndex)
                .put("pos", it.positionMs).put("dur", it.durationMs).put("ts", it.ts))
        }
        sp(ctx).edit().putString("prog", arr.toString()).apply()
    }

    fun clearProgress(ctx: Context) = sp(ctx).edit().remove("prog").apply()

    // ───── 搜索历史 ─────
    fun searchHistory(ctx: Context): List<String> {
        val raw = sp(ctx).getString("shist", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrElse { emptyList() }
    }

    fun addSearchHistory(ctx: Context, kw: String) {
        if (kw.isBlank()) return
        val l = searchHistory(ctx).filterNot { it == kw }.toMutableList()
        l.add(0, kw)
        val arr = JSONArray()
        l.take(20).forEach { arr.put(it) }
        sp(ctx).edit().putString("shist", arr.toString()).apply()
    }

    fun clearSearchHistory(ctx: Context) = sp(ctx).edit().remove("shist").apply()

    // ───── 播放器偏好 ─────
    fun playerPrefs(ctx: Context) = PlayerPrefs(
        playerType = sp(ctx).getInt("p_type", 0),
        resizeMode = sp(ctx).getInt("p_resize", 0),
        speed = sp(ctx).getFloat("p_speed", 1f),
        skipIntro = sp(ctx).getInt("p_skip", 0),
        skipOutro = sp(ctx).getInt("p_skipout", 0),
        longPressSpeed = sp(ctx).getFloat("p_lpspeed", 2f),
        autoNext = sp(ctx).getBoolean("p_autonext", true),
        subtitleSize = sp(ctx).getInt("p_subsize", 1)
    )

    fun savePlayerPrefs(ctx: Context, p: PlayerPrefs) {
        sp(ctx).edit()
            .putInt("p_type", p.playerType)
            .putInt("p_resize", p.resizeMode)
            .putFloat("p_speed", p.speed)
            .putInt("p_skip", p.skipIntro)
            .putInt("p_skipout", p.skipOutro)
            .putFloat("p_lpspeed", p.longPressSpeed)
            .putBoolean("p_autonext", p.autoNext)
            .putInt("p_subsize", p.subtitleSize)
            .apply()
    }

    // ───── 界面偏好 ─────
    fun uiPrefs(ctx: Context) = UiPrefs(
        darkTheme = sp(ctx).getBoolean("ui_dark", true),
        accent = sp(ctx).getInt("ui_accent", 0),
        gridCols = sp(ctx).getInt("ui_cols", 3),
        tvMode = sp(ctx).getBoolean("ui_tv", false)
    )

    fun saveUiPrefs(ctx: Context, u: UiPrefs) {
        sp(ctx).edit()
            .putBoolean("ui_dark", u.darkTheme)
            .putInt("ui_accent", u.accent)
            .putInt("ui_cols", u.gridCols)
            .putBoolean("ui_tv", u.tvMode)
            .apply()
    }

    // ───── 站点屏蔽 ─────
    fun blockedSites(ctx: Context): Set<String> {
        val raw = sp(ctx).getString("blocked", null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        }.getOrElse { emptySet() }
    }

    fun toggleBlocked(ctx: Context, key: String): Boolean {
        val cur = blockedSites(ctx).toMutableSet()
        val on = if (cur.contains(key)) { cur.remove(key); false } else { cur.add(key); true }
        val arr = JSONArray()
        cur.forEach { arr.put(it) }
        sp(ctx).edit().putString("blocked", arr.toString()).apply()
        return on
    }

    // ───── 当前源 ─────
    fun selectedSite(ctx: Context): String =
        sp(ctx).getString("site_key", "") ?: ""

    fun saveSelectedSite(ctx: Context, key: String) {
        sp(ctx).edit().putString("site_key", key).apply()
    }
}
