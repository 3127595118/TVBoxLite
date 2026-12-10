package com.afuse.tvboxlite.data

import android.content.Context
import org.json.JSONObject

/** 全量备份 / 恢复。导出为一个 JSON 文件，包含配置、收藏、记录、进度、偏好。 */
object Backup {

    private const val VERSION = 1

    fun export(ctx: Context): String {
        val o = JSONObject()
        o.put("version", VERSION)
        o.put("exportedAt", System.currentTimeMillis())
        o.put("configs", cfgArray(ctx))
        o.put("favorites", favArray(ctx))
        o.put("history", histArray(ctx))
        o.put("progress", progArray(ctx))
        o.put("playerPrefs", JSONObject().apply {
            val p = Store.playerPrefs(ctx)
            put("playerType", p.playerType).put("resizeMode", p.resizeMode)
                .put("speed", p.speed.toDouble()).put("skipIntro", p.skipIntro)
                .put("skipOutro", p.skipOutro).put("longPressSpeed", p.longPressSpeed.toDouble())
                .put("autoNext", p.autoNext).put("subtitleSize", p.subtitleSize)
        })
        o.put("uiPrefs", JSONObject().apply {
            val u = Store.uiPrefs(ctx)
            put("darkTheme", u.darkTheme).put("accent", u.accent)
                .put("gridCols", u.gridCols).put("tvMode", u.tvMode)
        })
        return o.toString(2)
    }

    fun import(ctx: Context, json: String): Result<Int> = runCatching {
        val o = JSONObject(json)
        val v = o.optInt("version", 0)
        if (v > VERSION) error("备份版本 $v 高于当前支持版本 $VERSION")

        var count = 0
        // 配置
        o.optJSONArray("configs")?.let { arr ->
            val list = (0 until arr.length()).map {
                val x = arr.getJSONObject(it)
                CfgEntry(x.optString("name"), x.optString("url"))
            }.filter { it.url.isNotBlank() }
            if (list.isNotEmpty()) {
                Store.saveConfigs(ctx, list)
                count += list.size
            }
        }
        // 收藏 / 记录 / 进度：直接写 SharedPreferences
        o.optJSONArray("favorites")?.let {
            ctx.getSharedPreferences("tvbox_lite", Context.MODE_PRIVATE)
                .edit().putString("fav", it.toString()).apply(); count += it.length()
        }
        o.optJSONArray("history")?.let {
            ctx.getSharedPreferences("tvbox_lite", Context.MODE_PRIVATE)
                .edit().putString("hist", it.toString()).apply(); count += it.length()
        }
        o.optJSONArray("progress")?.let {
            ctx.getSharedPreferences("tvbox_lite", Context.MODE_PRIVATE)
                .edit().putString("prog", it.toString()).apply(); count += it.length()
        }
        // 偏好
        o.optJSONObject("playerPrefs")?.let { p ->
            Store.savePlayerPrefs(ctx, PlayerPrefs(
                playerType = p.optInt("playerType"),
                resizeMode = p.optInt("resizeMode"),
                speed = p.optDouble("speed", 1.0).toFloat(),
                skipIntro = p.optInt("skipIntro"),
                skipOutro = p.optInt("skipOutro"),
                longPressSpeed = p.optDouble("longPressSpeed", 2.0).toFloat(),
                autoNext = p.optBoolean("autoNext", true),
                subtitleSize = p.optInt("subtitleSize", 1)
            ))
        }
        o.optJSONObject("uiPrefs")?.let { u ->
            Store.saveUiPrefs(ctx, UiPrefs(
                darkTheme = u.optBoolean("darkTheme", true),
                accent = u.optInt("accent"),
                gridCols = u.optInt("gridCols", 3),
                tvMode = u.optBoolean("tvMode")
            ))
        }
        count
    }.onFailure { }

    private fun cfgArray(ctx: Context) = org.json.JSONArray().apply {
        Store.configs(ctx).forEach { put(JSONObject().put("name", it.name).put("url", it.url)) }
    }

    private fun favArray(ctx: Context) = org.json.JSONArray().apply {
        Store.favorites(ctx).forEach {
            put(JSONObject().put("s", it.siteKey).put("id", it.vodId)
                .put("n", it.name).put("p", it.pic).put("ts", it.ts))
        }
    }

    private fun histArray(ctx: Context) = org.json.JSONArray().apply {
        Store.history(ctx).forEach {
            put(JSONObject().put("s", it.siteKey).put("id", it.vodId).put("n", it.name)
                .put("p", it.pic).put("ep", it.episode).put("ts", it.ts))
        }
    }

    private fun progArray(ctx: Context) = org.json.JSONArray().apply {
        Store.progress(ctx).forEach {
            put(JSONObject().put("s", it.siteKey).put("id", it.vodId).put("n", it.name)
                .put("p", it.pic).put("f", it.flag).put("ep", it.epName).put("ei", it.epIndex)
                .put("pos", it.positionMs).put("dur", it.durationMs).put("ts", it.ts))
        }
    }
}
