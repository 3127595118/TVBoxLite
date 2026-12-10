package com.afuse.tvboxlite.data

/** 订阅配置条目 */
data class CfgEntry(val name: String, val url: String)

/** 观看记录 */
data class HistoryItem(
    val siteKey: String,
    val vodId: String,
    val name: String,
    val pic: String,
    val episode: String,
    val ts: Long
)

/** 收藏 */
data class FavItem(
    val siteKey: String,
    val vodId: String,
    val name: String,
    val pic: String,
    val ts: Long
)

/** 播放进度（精确续播） */
data class Progress(
    val siteKey: String,
    val vodId: String,
    val name: String,
    val pic: String,
    val flag: String,
    val epName: String,
    val epIndex: Int,
    val positionMs: Long,
    val durationMs: Long,
    val ts: Long
) {
    val percent: Int
        get() = if (durationMs <= 0) 0 else ((positionMs * 100) / durationMs).toInt().coerceIn(0, 100)
    val remainingMin: Int
        get() = if (durationMs <= 0) 0 else (((durationMs - positionMs) / 60000).toInt()).coerceAtLeast(0)
}

/** 播放器偏好 */
data class PlayerPrefs(
    val playerType: Int = 0,     // 0=ExoPlayer 1=系统播放器 2=外部应用
    val resizeMode: Int = 0,
    val speed: Float = 1f,
    val skipIntro: Int = 0,
    val skipOutro: Int = 0,
    val longPressSpeed: Float = 2f,
    val autoNext: Boolean = true,
    val subtitleSize: Int = 1
)

/** 播放器类型 */
object PlayerType {
    const val EXO = 0
    const val SYSTEM = 1
    const val EXTERNAL = 2
    val names = listOf("ExoPlayer（推荐）", "系统播放器", "外部应用")
}

/** 界面偏好 */
data class UiPrefs(
    val darkTheme: Boolean = true,
    val accent: Int = 0,
    val gridCols: Int = 3,
    val tvMode: Boolean = false
)

/** 弹幕条目 */
data class Danmaku(
    val timeMs: Long,
    val text: String,
    val color: Int = 0xFFFFFF,
    val mode: Int = 0
)

/** 更新信息 */
data class UpdateInfo(
    val latest: String,
    val current: String,
    val url: String,
    val notes: String
) {
    val hasUpdate: Boolean
        get() = latest.isNotBlank() && latest != current
}
