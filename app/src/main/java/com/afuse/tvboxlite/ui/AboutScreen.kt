package com.afuse.tvboxlite.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text("关于", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = Ink) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surf)
            )
        }
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Card)) {
                Column(Modifier.padding(18.dp)) {
                    Text("TVBox Lite", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(4.dp))
                    Text("版本 ${com.afuse.tvboxlite.BuildConfig.VERSION_NAME}",
                        color = Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "轻量 TVBox 客户端。走 TVBox 标准内容协议，支持 API 型与 Spider 型站点。",
                        color = Dim, fontSize = 12.sp, lineHeight = 18.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Section("功能")
            listOf(
                "API 型站点（type 0/1/4）",
                "Spider 型站点（type 3，动态加载 JAR）",
                "分类浏览 + 筛选器",
                "多线路切换 + 选集",
                "跨源搜索",
                "精确进度续播 + 下一集自动播放",
                "播放器自选：ExoPlayer / 系统 / 外部应用",
                "多配置管理",
                "收藏与观看记录",
                "二维码导入配置"
            ).forEach { Text("· $it", color = Dim, fontSize = 12.sp, lineHeight = 22.sp) }

            Spacer(Modifier.height(14.dp))
            Section("致谢")
            Text(
                "内容协议参考 TVBox 与 FongMi\n播放器基于 AndroidX Media3\n" +
                        "Spider 加载机制参考 CatVod",
                color = Dim, fontSize = 12.sp, lineHeight = 20.sp
            )

            Spacer(Modifier.height(14.dp))
            Section("声明")
            Text(
                "本应用仅作为客户端，不提供任何内容源。\n" +
                        "所有内容均来自用户自行配置的第三方接口，\n" +
                        "与本应用开发者无关。",
                color = Dim, fontSize = 11.5.sp, lineHeight = 19.sp
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun Section(t: String) {
    Text(t, color = Pri, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp))
}
