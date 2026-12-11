package com.afuse.tvboxlite.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * TVBox 标准内容协议（type 0/1/4 的纯 HTTP 站点）
 *   首页   api?filter=true            -> class / filters
 *   分类   api?ac=videolist&t=&pg=    -> list / page / pagecount
 *   详情   api?ac=videolist&ids=      -> list
 *   搜索   api?wd=                    -> list
 */
class SiteApi(private val site: Site) {

    /** 统一取原始 JSON：API 型走 HTTP，Spider 型走 JAR */
    private fun fetchApi(query: String): String {
        return if (site.isSpider) {
            // 竞态保护：首页可能比 spider 初始化更早触发
            if (!SpiderEngine.isReady() && !SpiderEngine.ensureReady()) {
                error(SpiderEngine.error() ?: "Spider 未就绪")
            }
            when {
                query.startsWith("filter") -> SpiderEngine.home(site.api, site.ext)
                query.startsWith("ac=videolist&t=") -> {
                    val tid = Regex("t=([^&]*)").find(query)?.groupValues?.get(1) ?: ""
                    val pg = Regex("pg=([^&]*)").find(query)?.groupValues?.get(1) ?: "1"
                    SpiderEngine.category(site.api, site.ext, tid, pg, true, HashMap())
                }
                query.startsWith("ac=videolist&ids=") -> {
                    val id = query.removePrefix("ac=videolist&ids=")
                    SpiderEngine.detail(site.api, site.ext, id)
                }
                query.startsWith("wd=") -> {
                    val kw = java.net.URLDecoder.decode(query.removePrefix("wd="), "UTF-8")
                    SpiderEngine.search(site.api, site.ext, kw)
                }
                else -> null
            } ?: ""
        } else {
            Net.get(Net.join(site.api, query))
        }
    }

    fun home(): HomeData {
        val raw = fetchApi("filter=true")
        if (raw.isBlank()) error(SpiderEngine.error() ?: "该源无响应")
        val root = JSONObject(raw)

        val cats = mutableListOf<Category>()
        root.optJSONArray("class")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                cats += Category(o.optString("type_id"), o.optString("type_name"))
            }
        }

        val filters = mutableMapOf<String, List<FilterKey>>()
        root.optJSONObject("filters")?.let { f ->
            val it = f.keys()
            while (it.hasNext()) {
                val tid = it.next()
                val list = f.optJSONArray(tid) ?: continue
                val keys = mutableListOf<FilterKey>()
                for (i in 0 until list.length()) {
                    val k = list.optJSONObject(i) ?: continue
                    val vals = mutableListOf<Pair<String, String>>()
                    k.optJSONArray("value")?.let { v ->
                        for (j in 0 until v.length()) {
                            val vo = v.optJSONObject(j) ?: continue
                            vals += vo.optString("n") to vo.optString("v")
                        }
                    }
                    keys += FilterKey(k.optString("key"), k.optString("name"), vals)
                }
                filters[tid] = keys
            }
        }
        return HomeData(cats, filters)
    }

    fun category(tid: String, page: Int, filter: String = ""): VodPage {
        var q = "ac=videolist&t=$tid&pg=$page"
        if (filter.isNotEmpty()) q += "&f=$filter"
        val raw = fetchApi(q)
        if (raw.isBlank()) error(SpiderEngine.error() ?: "该源无响应")
        return parsePage(raw)
    }

    fun detail(id: String): VodDetail? {
        val raw = fetchApi("ac=videolist&ids=$id")
        if (raw.isBlank()) error(SpiderEngine.error() ?: "该源无响应")
        val root = JSONObject(raw)
        val arr = root.optJSONArray("list") ?: return null
        if (arr.length() == 0) return null
        val o = arr.optJSONObject(0) ?: return null

        val fromRaw = o.optString("vod_play_from", "")
        val urlRaw = o.optString("vod_play_url", "")
        val froms = if (fromRaw.contains("$$$")) fromRaw.split("$$$") else listOf(fromRaw)
        val groups = if (urlRaw.contains("$$$")) urlRaw.split("$$$") else listOf(urlRaw)

        val playUrl = mutableListOf<List<Pair<String, String>>>()
        for (g in groups) {
            val eps = mutableListOf<Pair<String, String>>()
            if (g.isNotBlank()) {
                for (seg in g.split("#")) {
                    if (seg.isBlank()) continue
                    val idx = seg.indexOf('$')
                    if (idx > 0) {
                        val nm = seg.substring(0, idx)
                        val u = seg.substring(idx + 1)
                        if (u.isNotBlank()) eps += nm to u
                    } else if (seg.startsWith("http")) {
                        eps += "播放" to seg
                    }
                }
            }
            playUrl += eps
        }

        return VodDetail(
            id = o.optString("vod_id"),
            name = o.optString("vod_name"),
            pic = o.optString("vod_pic"),
            content = o.optString("vod_content").replace(Regex("<[^>]+>"), "").trim(),
            playFrom = froms,
            playUrl = playUrl,
            year = o.optString("vod_year"),
            area = o.optString("vod_area"),
            actor = o.optString("vod_actor"),
            director = o.optString("vod_director")
        )
    }

    fun search(keyword: String): List<Vod> {
        val raw = fetchApi("wd=${Net.enc(keyword)}")
        if (raw.isBlank()) return emptyList()
        return parsePage(raw).list
    }

    /** 最近更新（TVBox 常用 ac=videolist&pg=1 不带 tid） */
    fun latest(page: Int = 1): VodPage {
        val raw = fetchApi("ac=videolist&pg=$page")
        if (raw.isBlank()) return VodPage(emptyList(), page, 1)
        return parsePage(raw)
    }

    /** 相关推荐：搜索同名关键词，排除自身 */
    fun related(name: String, excludeId: String): List<Vod> {
        if (name.isBlank()) return emptyList()
        val key = name.take(12)
        return search(key).filter { it.id != excludeId }.take(12)
    }

    /**
     * 解析播放地址。
     * API 型：vod_play_url 里就是直链，直接返回。
     * Spider 型：需要调 playerContent(flag, id) 换真实地址。
     */
    fun resolvePlay(flag: String, raw: String): SpiderEngine.PlayResult? {
        if (!site.isSpider) {
            // API 型：raw 本身就是 m3u8/mp4 地址
            return if (raw.startsWith("http")) SpiderEngine.PlayResult(raw, emptyMap(), 0) else null
        }
        // Spider 型：raw 形如 "flag$id" 或纯 id
        val id = if (raw.contains("$")) raw.substringAfterLast("$") else raw
        val f = if (raw.contains("$")) raw.substringBefore("$") else flag
        val json = SpiderEngine.player(site.api, site.ext, f, id) ?: return null
        return SpiderEngine.parsePlay(json)
    }

    private fun parsePage(raw: String): VodPage {
        val root = JSONObject(raw)
        val list = mutableListOf<Vod>()
        root.optJSONArray("list")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list += Vod(
                    id = o.optString("vod_id"),
                    name = o.optString("vod_name"),
                    pic = o.optString("vod_pic"),
                    remarks = o.optString("vod_remarks"),
                    year = o.optString("vod_year"),
                    area = o.optString("vod_area")
                )
            }
        }
        return VodPage(
            list = list,
            page = root.optInt("page", 1),
            pageCount = root.optInt("pagecount", 1)
        )
    }
}
