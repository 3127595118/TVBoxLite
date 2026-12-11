package com.afuse.tvboxlite.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ══════════════════════════════════════════
 *  Galaxy 风格组件（移植 uiverse 视觉语言）
 *  - 大圆角 18~22dp
 *  - 渐变描边
 *  - 按下缩放回弹
 *  - 柔和发光
 * ══════════════════════════════════════════ */

val R18 = RoundedCornerShape(18.dp)
val R14 = RoundedCornerShape(14.dp)
val R10 = RoundedCornerShape(10.dp)

/** 按下缩放 + 无涟漪点击 */
@Composable
fun Modifier.pressable(
    scaleDown: Float = 0.96f,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "press"
    )
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(
            interactionSource = src,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/** 渐变描边卡片 */
@Composable
fun GalaxyCard(
    modifier: Modifier = Modifier,
    radius: Dp = 18.dp,
    colors: List<Color> = listOf(Pri.copy(alpha = 0.7f), Pri2.copy(alpha = 0.5f)),
    strokeWidth: Dp = 1.2.dp,
    fill: Color = Card,
    glow: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    val base = if (onClick != null) {
        modifier.clip(shape).pressable(scaleDown = 0.98f, onClick = onClick)
    } else modifier.clip(shape)

    Box(
        base
            .then(
                if (glow) Modifier.drawBehind {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Pri.copy(alpha = 0.13f), Color.Transparent)
                        ),
                        cornerRadius = CornerRadius(radius.toPx() * 1.6f)
                    )
                } else Modifier
            )
            .background(
                Brush.verticalGradient(listOf(fill, fill.blend(Color.Black, 0.10f))),
                shape
            )
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(colors),
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = strokeWidth.toPx())
                )
            },
        content = content
    )
}

private fun Color.blend(other: Color, ratio: Float): Color = Color(
    red = red * (1 - ratio) + other.red * ratio,
    green = green * (1 - ratio) + other.green * ratio,
    blue = blue * (1 - ratio) + other.blue * ratio,
    alpha = alpha
)

/** 主按钮：渐变填充 + 内高光 */
@Composable
fun GalaxyButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    colors: List<Color> = listOf(Pri, Pri2),
    onClick: () -> Unit
) {
    val shape = R18
    Box(
        modifier
            .clip(shape)
            .pressable(scaleDown = 0.94f, enabled = enabled, onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.Transparent)
                    ),
                    cornerRadius = CornerRadius(18.dp.toPx()),
                    size = size.copy(height = size.height * 0.55f)
                )
            }
            .background(
                if (enabled) Brush.linearGradient(colors)
                else Brush.linearGradient(listOf(Card2, Card2)),
                shape
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                color = if (enabled) Color.White else Dim,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** 幽灵按钮：描边 + 透明底 */
@Composable
fun GalaxyGhostButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val shape = R14
    Row(
        modifier
            .clip(shape)
            .pressable(scaleDown = 0.95f, onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Line, Line.copy(alpha = 0.4f))
                    ),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .heightIn(min = 42.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Dim, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, color = Dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** 胶囊 chip：选中时渐变发光 */
@Composable
fun GalaxyChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier
            .clip(shape)
            .pressable(scaleDown = 0.93f, onClick = onClick)
            .then(
                if (selected) Modifier.drawBehind {
                    drawRoundRect(
                        brush = Brush.linearGradient(listOf(Pri, Pri2)),
                        cornerRadius = CornerRadius(999.dp.toPx())
                    )
                } else Modifier
                    .drawBehind {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Line, Line.copy(alpha = 0.35f))
                            ),
                            cornerRadius = CornerRadius(999.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
            )
            .padding(horizontal = 15.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            color = if (selected) Color.White else Dim,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** 图标按钮：圆形 + 描边 */
@Composable
fun GalaxyIconButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Ink,
    size: Dp = 40.dp,
    onClick: () -> Unit
) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(999.dp))
            .pressable(scaleDown = 0.9f, onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.06f))
                    ),
                    cornerRadius = CornerRadius(size.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

/** 分区标题：左侧色条 + 标题 + 渐隐分隔线 */
@Composable
fun GalaxySectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(3.dp).height(14.dp).clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(Pri, Pri2)))
        )
        Spacer(Modifier.width(8.dp))
        Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.weight(1f).height(1.dp)
                .background(Brush.horizontalGradient(listOf(Line, Color(0x00000000))))
        )
        trailing?.invoke()
    }
}

/** 发光进度条 */
@Composable
fun GalaxyProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp
) {
    val shape = RoundedCornerShape(999.dp)
    BoxWithConstraints(
        modifier.clip(shape).height(height).background(Card2)
    ) {
        val w = maxWidth * progress.coerceIn(0f, 1f)
        Box(
            Modifier.width(w).fillMaxHeight().clip(shape)
                .background(Brush.horizontalGradient(listOf(Pri, Pri2)))
        )
    }
}
