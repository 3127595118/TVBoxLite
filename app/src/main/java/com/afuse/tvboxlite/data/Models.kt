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

/** 播放器偏好 */
data class PlayerPrefs(
    val resizeMode: Int = 0,   // 0=适应 1=填充 2=拉伸 3=裁剪
    val speed: Float = 1f,
    val skipIntro: Int = 0     // 秒，0 = 关闭
)

/** VIP 状态 */
data class VipState(
    val vip: Boolean = false,
    val expire: Long = 0L,
    val daysLeft: Int = 0,
    val token: String = ""
)
