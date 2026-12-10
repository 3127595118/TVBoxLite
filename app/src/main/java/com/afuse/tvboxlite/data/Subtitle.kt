package com.afuse.tvboxlite.data

import java.io.File

/** 字幕条目 */
data class SubtitleEntry(val startMs: Long, val endMs: Long, val text: String)

/** SRT 字幕解析（外挂字幕文件） */
object SubtitleParser {
    fun parse(file: File): List<SubtitleEntry> = runCatching {
        val text = file.readText(Charsets.UTF_8).replace("\r", "")
        val out = mutableListOf<SubtitleEntry>()
        val blocks = text.split(Regex("\\n\\s*\\n"))
        for (b in blocks) {
            val lines = b.lines().filter { it.isNotBlank() }
            if (lines.size < 3) continue
            val timeLine = lines.getOrNull(1) ?: continue
            val arrow = timeLine.indexOf("-->")
            if (arrow < 0) continue
            val start = parseTime(timeLine.substring(0, arrow).trim())
            val end = parseTime(timeLine.substring(arrow + 3).trim().substringBefore(" "))
            val content = lines.drop(2).joinToString("\n") {
                it.replace(Regex("<[^>]+>"), "")
            }
            out += SubtitleEntry(start, end, content)
        }
        out
    }.getOrElse { emptyList() }

    private fun parseTime(s: String): Long {
        return runCatching {
            val parts = s.split(":", ".")
            val h = parts[0].toLong()
            val m = parts[1].toLong()
            val sec = parts[2].toLong()
            val ms = parts.getOrNull(3)?.padEnd(3, '0')?.take(3)?.toLong() ?: 0
            ((h * 60 + m) * 60 + sec) * 1000 + ms
        }.getOrDefault(0)
    }
}

/** 字幕查找 */
object SubtitleUtil {
    fun at(list: List<SubtitleEntry>, ms: Long): String? =
        list.firstOrNull { ms in it.startMs..it.endMs }?.text
}
