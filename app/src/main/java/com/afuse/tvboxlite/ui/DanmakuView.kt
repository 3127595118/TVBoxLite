package com.afuse.tvboxlite.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextShadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afuse.tvboxlite.data.Danmaku

/**
 * 轻量弹幕层。按时间轴显示，横向滚动。
 */
@Composable
fun DanmakuLayer(
    danmakus: List<Danmaku>,
    currentMs: Long,
    enabled: Boolean,
    alpha: Float = 0.8f,
    fontSize: Int = 1,
    modifier: Modifier = Modifier
) {
    if (!enabled || danmakus.isEmpty()) return

    val size = when (fontSize) {
        0 -> 12.sp
        2 -> 18.sp
        else -> 15.sp
    }

    // 当前时间窗口内的弹幕（8 秒内）
    val active = danmakus.filter { d ->
        currentMs >= d.timeMs && currentMs - d.timeMs < 8000L
    }.take(20)

    Box(modifier.fillMaxSize()) {
        active.forEachIndexed { idx, d ->
            val progress = ((currentMs - d.timeMs) / 8000f).coerceIn(0f, 1f)
            val lane = idx % 8
            Text(
                d.text,
                color = Color(d.color.toInt()).copy(alpha = alpha),
                fontSize = size,
                fontWeight = FontWeight.Bold,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = TextShadow(Color.Black, blurRadius = 4f)
                ),
                modifier = Modifier
                    .offset(x = (800 * (1 - progress)).dp, y = (60 + lane * 42).dp)
                    .widthIn(max = 400.dp)
            )
        }
    }
}
