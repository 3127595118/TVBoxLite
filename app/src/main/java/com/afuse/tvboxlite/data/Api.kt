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

    fun home(): HomeData {
        val raw = Net.get(Net.join(site.api, "filter=true"))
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
        val raw = Net.get(Net.join(site.api, q))
        return parsePage(raw)
    }

    fun detail(id: String): VodDetail? {
        val raw = Net.get(Net.join(site.api, "ac=videolist&ids=$id"))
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
        val raw = Net.get(Net.join(site.api, "wd=${Net.enc(keyword)}"))
        return parsePage(raw).list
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
