package com.afuse.tvboxlite.data

import org.json.JSONArray
import org.json.JSONObject

/** TVBox 配置站点。type 0/1/4 = 纯 HTTP API（可用）；3 = Spider（需要 JAR，不支持） */
data class Site(
    val key: String,
    val name: String,
    val type: Int,
    val api: String,
    val ext: String,
    val searchable: Boolean
) {
    /** API 型：api 是 http 地址；Spider 型：api 是 csp_ 类名 */
    val isApi: Boolean get() = type != 3 && api.startsWith("http")
    val isSpider: Boolean get() = type == 3 && api.startsWith("csp_")
    val playable: Boolean get() = isApi || isSpider
}

data class TvConfig(
    val sites: List<Site>,
    val parses: List<Parse>,
    val flags: List<String>,
    val spider: String = ""
)

data class Parse(val name: String, val type: Int, val url: String)

object ConfigParser {

    fun parse(json: String): TvConfig {
        val root = JSONObject(json)
        val sites = mutableListOf<Site>()
        root.optJSONArray("sites")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val api = o.optString("api", "")
                val type = o.optInt("type", 0)
                sites += Site(
                    key = o.optString("key", ""),
                    name = o.optString("name", "未命名"),
                    type = type,
                    api = api,
                    ext = o.optString("ext", ""),
                    searchable = o.optInt("searchable", 1) == 1
                )
            }
        }
        val parses = mutableListOf<Parse>()
        root.optJSONArray("parses")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                parses += Parse(
                    o.optString("name", ""),
                    o.optInt("type", 0),
                    o.optString("url", "")
                )
            }
        }
        val flags = mutableListOf<String>()
        root.optJSONArray("flags")?.let { arr ->
            for (i in 0 until arr.length()) flags += arr.optString(i)
        }
        return TvConfig(sites, parses, flags, root.optString("spider", ""))
    }
}

/** 分类 */
data class Category(val id: String, val name: String)

/** 筛选器键值 */
data class FilterKey(val key: String, val name: String, val values: List<Pair<String, String>>)

/** 列表项 */
data class Vod(
    val id: String,
    val name: String,
    val pic: String,
    val remarks: String,
    val year: String,
    val area: String
)

/** 详情 */
data class VodDetail(
    val id: String,
    val name: String,
    val pic: String,
    val content: String,
    val playFrom: List<String>,
    val playUrl: List<List<Pair<String, String>>>,
    val year: String,
    val area: String,
    val actor: String,
    val director: String
)

/** 主页数据 */
data class HomeData(val categories: List<Category>, val filters: Map<String, List<FilterKey>>)

/** 分页列表 */
data class VodPage(val list: List<Vod>, val page: Int, val pageCount: Int)
