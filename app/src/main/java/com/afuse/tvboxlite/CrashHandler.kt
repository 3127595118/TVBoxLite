package com.afuse.tvboxlite

import android.content.Context
import java.io.File

/** 全局崩溃捕获：把堆栈写到文件，避免闪退后无迹可寻 */
class CrashHandler(private val ctx: Context) : Thread.UncaughtExceptionHandler {
    private val default = Thread.getDefaultUncaughtExceptionHandler()

    fun install() {
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(t: Thread, e: Throwable) {
        try {
            val sb = StringBuilder()
            sb.append("=== TVBoxLite CRASH ===\n")
            sb.append("Time: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}\n")
            sb.append("Thread: ${t.name}\n")
            sb.append("Version: ${BuildConfig.VERSION_NAME}\n\n")
            sb.append(e.stackTraceToString())
            val f = File(ctx.filesDir, "crash.txt")
            f.writeText(sb.toString())
            // 同时写到公共目录，方便用户取出
            try {
                val pub = java.io.File(
                    android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_DOWNLOADS),
                    "TVBoxLite-crash.txt")
                pub.writeText(sb.toString())
            } catch (_: Throwable) {}
        } catch (_: Throwable) {
        }
        // 记录到内存日志
        try { com.afuse.tvboxlite.data.LogBook.add("E", "CRASH: ${e.javaClass.simpleName}: ${e.message}") } catch (_: Throwable) {}
        default?.uncaughtException(t, e)
    }

    companion object {
        fun readCrash(ctx: Context): String? {
            val f = File(ctx.filesDir, "crash.txt")
            return if (f.exists()) f.readText() else null
        }

        fun clearCrash(ctx: Context) {
            File(ctx.filesDir, "crash.txt").delete()
        }
    }
}
