package com.afuse.tvboxlite.data

import android.util.Log
import java.io.File

/** 本地日志：记录关键事件和错误，设置页可查看，排障用。 */
object LogBook {

    private const val TAG = "TVBoxLite"
    private const val MAX = 300
    private val items = mutableListOf<Entry>()

    data class Entry(val time: String, val level: String, val msg: String) {
        val line: String get() = "$time [$level] $msg"
    }

    @Synchronized
    fun add(level: String, msg: String) {
        val e = Entry(
            java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.getDefault())
                .format(java.util.Date()), level, msg.take(300)
        )
        items.add(0, e)
        while (items.size > MAX) items.removeAt(items.lastIndex)
        when (level) {
            "E" -> Log.e(TAG, msg)
            "W" -> Log.w(TAG, msg)
            else -> Log.i(TAG, msg)
        }
        // 同时落盘，重启后可读
        runCatching { file(AppCtx.get())?.let { write(it) } }
    }

    @Synchronized
    fun all(): List<Entry> = items.toList()

    @Synchronized
    fun text(): String = items.joinToString("\n") { it.line }

    @Synchronized
    fun clear() {
        items.clear()
        runCatching { file(AppCtx.get())?.delete() }
    }

    private var appCtx: android.content.Context? = null
    fun attach(ctx: android.content.Context) { appCtx = ctx.applicationContext }

    private fun file(ctx: android.content.Context?) =
        ctx?.let { java.io.File(it.filesDir, "logbook.txt") }

    private fun write(f: File) {
        f.writeText(text())
    }
}

/** 全局 Context 持有者（给 LogBook 落盘用） */
object AppCtx {
    private var ctx: android.content.Context? = null
    fun set(c: android.content.Context) { ctx = c.applicationContext }
    fun get() = ctx
}
