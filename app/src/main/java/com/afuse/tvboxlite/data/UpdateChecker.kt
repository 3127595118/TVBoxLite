package com.afuse.tvboxlite.data

import org.json.JSONObject

/** 从 GitHub Releases 检查更新 */
object UpdateChecker {

    private const val API = "https://api.github.com/repos/3127595118/TVBoxLite/releases/latest"

    fun check(current: String): UpdateInfo? = runCatching {
        val raw = Net.get(API)
        val o = JSONObject(raw)
        val tag = o.optString("tag_name", "").removePrefix("v")
        if (tag.isBlank()) return null
        UpdateInfo(
            latest = tag,
            current = current,
            url = o.optString("html_url", ""),
            notes = o.optString("body", "")
        )
    }.getOrNull()
}
