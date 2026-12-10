package com.afuse.tvboxlite.ui

sealed class Screen {
    object Sites : Screen()
    object Settings : Screen()
    data class Home(val siteKey: String) : Screen()
    data class Detail(val siteKey: String, val vodId: String) : Screen()
    data class Play(
        val url: String,
        val title: String,
        val headers: Map<String, String> = emptyMap()
    ) : Screen()
}
