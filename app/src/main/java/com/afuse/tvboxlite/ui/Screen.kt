package com.afuse.tvboxlite.ui

sealed class Screen {
    object Sites : Screen()
    object Settings : Screen()
    object About : Screen()
    object Logs : Screen()
    object Backup : Screen()
    data class Home(val siteKey: String) : Screen()
    data class Detail(val siteKey: String, val vodId: String) : Screen()
    data class Play(
        val url: String,
        val title: String,
        val headers: Map<String, String> = emptyMap(),
        val epName: String = "",
        val epIndex: Int = 0,
        val siteKey: String = "",
        val vodId: String = "",
        val startPositionMs: Long = 0L,
        val playerType: Int = 0,
        val fileName: String? = null
    ) : Screen()
}
