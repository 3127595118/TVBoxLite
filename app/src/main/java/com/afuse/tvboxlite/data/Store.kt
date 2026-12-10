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

    // ───── 播放器偏好 ─────
    fun playerPrefs(ctx: Context) = PlayerPrefs(
        resizeMode = sp(ctx).getInt("p_resize", 0),
        speed = sp(ctx).getFloat("p_speed", 1f),
        skipIntro = sp(ctx).getInt("p_skip", 0)
    )

    fun savePlayerPrefs(ctx: Context, p: PlayerPrefs) {
        sp(ctx).edit().putInt("p_resize", p.resizeMode)
            .putFloat("p_speed", p.speed).putInt("p_skip", p.skipIntro).apply()
    }

    // ───── VIP ─────
    fun vipToken(ctx: Context): String = sp(ctx).getString("vip_token", "") ?: ""

    fun saveVipToken(ctx: Context, t: String) {
        sp(ctx).edit().putString("vip_token", t).apply()
    }
}
