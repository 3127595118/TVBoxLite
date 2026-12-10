package com.afuse.tvboxlite.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/** 流光骨架块 */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(6.dp)) {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val x by infinite.animateFloat(
        initialValue = -400f, targetValue = 800f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "x"
    )
    Box(
        modifier.clip(shape).background(
            Brush.linearGradient(
                colors = listOf(Card, Card2, Card),
                start = Offset(x, 0f),
                end = Offset(x + 300f, 300f)
            )
        )
    )
}

/** 网格骨架（首页加载占位） */
@Composable
fun GridSkeleton(cols: Int = 3, rows: Int = 3) {
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        repeat(rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                repeat(cols) {
                    Column(Modifier.weight(1f)) {
                        ShimmerBox(Modifier.fillMaxWidth().aspectRatio(0.72f), RoundedCornerShape(10.dp))
                        Spacer(Modifier.height(6.dp))
                        ShimmerBox(Modifier.fillMaxWidth().height(12.dp))
                        Spacer(Modifier.height(3.dp))
                        ShimmerBox(Modifier.fillMaxWidth(0.6f).height(10.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
