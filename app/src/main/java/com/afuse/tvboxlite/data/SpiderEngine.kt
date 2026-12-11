package com.afuse.tvboxlite.data

import android.content.Context
import dalvik.system.DexClassLoader
import org.json.JSONObject
import java.io.File
import java.util.HashMap

/**
 * TVBox Spider 引擎。
 *
 * 流程：
 *   1. 下载配置里 spider 字段指向的 JAR（通常是 .jpg 伪装）
 *   2. DexClassLoader 加载
 *   3. 反射实例化 csp_XXX 类
 *   4. 调用 homeContent / categoryContent / detailContent / searchContent / playerContent
 *
 * Spider 返回的 JSON 与 API 型站点格式一致，复用同一套解析。
 */
object SpiderEngine {

    private var loader: DexClassLoader? = null
    private var jarPath: String? = null
    private val instances = HashMap<String, Any>()

    @Volatile
    private var ready = false
    @Volatile
    private var lastError: String? = null

    fun error(): String? = lastError

    private fun fail(msg: String) {
        lastError = msg
        LogBook.add("E", "Spider: $msg")
    }

    /** 初始化：下载并加载 JAR。url 形如 "http://x/y.jpg;md5;abc" */
    fun init(ctx: Context, spiderUrl: String) {
        if (ready && jarPath != null) return
        if (spiderUrl.isBlank()) {
            fail("配置没有 spider 字段")
            return
        }

        // 解析 md5
        val parts = spiderUrl.split(";md5;")
        val url = parts[0].trim()
        val md5 = parts.getOrNull(1)?.trim()?.lowercase()

        try {
            val dir = File(ctx.filesDir, "spider")
            if (!dir.exists()) dir.mkdirs()

            val name = url.substringAfterLast('/').ifBlank { "spider.jar" }
            val f = File(dir, name)

            // 已有且校验通过就复用
            if (!(f.exists() && f.length() > 0 && (md5 == null || md5File(f) == md5))) {
                if (f.exists()) f.delete()
                val bytes = Net.getBytes(url)
                f.writeBytes(bytes)
                if (md5 != null) {
                    val got = md5File(f)
                    if (got != md5) {
                        f.delete()
                        fail("spider 校验失败 md5=$got 期望=$md5")
                        return
                    }
                }
            }

            val opt = File(dir, "opt")
            if (!opt.exists()) opt.mkdirs()

            val newLoader = DexClassLoader(
                f.absolutePath,
                opt.absolutePath,
                null,
                ctx.classLoader
            )
            loader = newLoader
            jarPath = f.absolutePath
            instances.clear()

            // ═══ 关键：引导 JAR 内部的 Init ═══
            // Init.init 里做 check-cast Application，必须传 Application
            // 之后 DexNative 的 clinit 才能从 assets/ 提取 wexguard_vX.so 并 System.load
            val app = ctx.applicationContext as? android.app.Application
            if (app == null) {
                fail("无法获取 Application，Spider 不可用")
                return
            }
            try {
                val initCls = newLoader.loadClass("com.github.catvod.spider.Init")
                initCls.getMethod("init", android.content.Context::class.java)
                    .invoke(null, app)
                LogBook.add("I", "Spider Init 引导完成")
            } catch (e: Throwable) {
                val cause = e.cause ?: e
                fail("Init 引导失败: ${cause.javaClass.simpleName}: ${cause.message}")
                return
            }

            ready = true
            lastError = null
        } catch (e: Throwable) {
            fail("加载 spider 失败: ${e.message}")
        }
    }

    fun isReady() = ready && loader != null

    /** 当前配置的 spider URL（MainActivity 解析配置时写入） */
    @Volatile
    private var currentUrl: String = ""

    fun setUrl(url: String) {
        if (url.isNotBlank() && url != currentUrl) {
            currentUrl = url
            // 换了 spider，旧实例作废
            ready = false
            instances.clear()
        }
    }

    /** 惰性初始化：调用方发现未就绪时现场拉起 */
    fun ensureReady(): Boolean {
        if (isReady()) return true
        val spiderUrl = currentUrl
        if (spiderUrl.isBlank()) {
            fail("配置没有 spider 字段，无法使用 Spider 源")
            return false
        }
        val c = appCtx ?: AppCtx.get() ?: run {
            fail("缺少 Context，无法初始化 spider")
            return false
        }
        init(c, spiderUrl)
        return isReady()
    }

    /** TVBox 约定：csp_XXX 是标记，真实类名是 com.github.catvod.spider.XXX */
    fun resolveClass(api: String): String = when {
        api.contains(".") -> api
        api.startsWith("csp_") -> "com.github.catvod.spider." + api.removePrefix("csp_")
        else -> "com.github.catvod.spider." + api
    }

    /** 取得（或创建）某个 csp 类的实例 */
    private fun spider(api: String, ext: String): Any? {
        val l = loader ?: return null
        val key = "$api|$ext"
        instances[key]?.let { return it }
        val clsName = resolveClass(api)
        return try {
            val cls = l.loadClass(clsName)
            val obj = cls.getDeclaredConstructor().newInstance()
            // init(Context, String)
            try {
                cls.getMethod("init", android.content.Context::class.java, String::class.java)
                    .invoke(obj, appCtx, ext)
            } catch (_: Throwable) {
                try {
                    cls.getMethod("init", android.content.Context::class.java)
                        .invoke(obj, appCtx)
                } catch (_: Throwable) {
                }
            }
            instances[key] = obj
            obj
        } catch (e: Throwable) {
            fail("实例化 $clsName 失败: ${e.message}")
        }
    }

    private var appCtx: Context? = null

    fun attach(ctx: Context) {
        appCtx = ctx.applicationContext
    }

    // ─────────── 业务方法（返回 JSON 字符串） ───────────

    fun home(api: String, ext: String): String? = call(api, ext, "homeContent") { o ->
        o.javaClass.getMethod("homeContent", Boolean::class.javaPrimitiveType)
            .invoke(o, true) as? String
    }

    fun category(api: String, ext: String, tid: String, pg: String, filter: Boolean,
                 extend: HashMap<String, String>): String? =
        call(api, ext, "categoryContent") { o ->
            o.javaClass.getMethod(
                "categoryContent",
                String::class.java, String::class.java,
                Boolean::class.javaPrimitiveType, HashMap::class.java
            ).invoke(o, tid, pg, filter, extend) as? String
        }

    fun detail(api: String, ext: String, id: String): String? = call(api, ext, "detailContent") { o ->
        o.javaClass.getMethod("detailContent", List::class.java)
            .invoke(o, listOf(id)) as? String
    }

    fun search(api: String, ext: String, key: String): String? = call(api, ext, "searchContent") { o ->
        o.javaClass.getMethod("searchContent", String::class.java, Boolean::class.javaPrimitiveType)
            .invoke(o, key, false) as? String
    }

    fun player(api: String, ext: String, flag: String, id: String): String? =
        call(api, ext, "playerContent") { o ->
            o.javaClass.getMethod(
                "playerContent",
                String::class.java, String::class.java, List::class.java
            ).invoke(o, flag, id, ArrayList<String>()) as? String
        }

    private fun call(api: String, ext: String, name: String, block: (Any) -> String?): String? {
        if (!isReady()) {
            lastError = "spider 未就绪"
            return null
        }
        val obj = spider(api, ext) ?: return null
        return try {
            val r = block(obj)
            if (r.isNullOrBlank()) lastError = "$name 返回空"
            r
        } catch (e: Throwable) {
            val cause = e.cause ?: e
            fail("$name 异常: ${cause.javaClass.simpleName}: ${cause.message}")
            null
        }
    }

    private fun md5File(f: File): String {
        val md = java.security.MessageDigest.getInstance("MD5")
        f.inputStream().use { ins ->
            val buf = ByteArray(8192)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Spider 播放结果解析 */
    data class PlayResult(val url: String, val headers: Map<String, String>, val parse: Int)

    fun parsePlay(json: String): PlayResult? = runCatching {
        val o = JSONObject(json)
        val url = o.optString("url", "")
        if (url.isBlank()) return null
        val h = mutableMapOf<String, String>()
        o.optJSONObject("header")?.let { hd ->
            val it = hd.keys()
            while (it.hasNext()) {
                val k = it.next()
                h[k] = hd.optString(k)
            }
        }
        PlayResult(url, h, o.optInt("parse", 0))
    }.getOrNull()
}
