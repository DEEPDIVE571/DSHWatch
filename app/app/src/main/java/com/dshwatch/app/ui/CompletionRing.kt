package com.dshwatch.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 运动感淡绿色（完成/对勾强调色）。 */
val SportyGreen = Color(0xFF4ADE80)

/** 像素对勾图案（5x5，true=填充）。 */
private val CHECK_PIXELS = arrayOf(
    booleanArrayOf(true, false, false, false, false),
    booleanArrayOf(true, true, false, false, false),
    booleanArrayOf(false, true, false, false, false),
    booleanArrayOf(false, true, false, false, false),
    booleanArrayOf(false, true, true, true, false)
)

/**
 * 像素进度圆环：由一圈方块组成，按进度顺时针逐个点亮（运动感淡绿），
 * 前沿方块带光晕（"运动的活力线条"），填满后中心出现绿色像素对勾。
 * @param progress 0f..1f（按已完成步骤占比，填满速率与步骤同步）
 * @param blocks 圆环方块数量
 * @param stroke 方块大小
 */
@Composable
fun CompletionRing(
    progress: Float,
    size: Dp = 52.dp,
    stroke: Dp = 4.dp,
    blocks: Int = 24,
    showCheckOnFull: Boolean = true,
    animate: Boolean = true,
    trackColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    color: Color = SportyGreen
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (animate) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        },
        label = "pixelRing"
    )
    val frontierColor = Color(0xFFB9FFC4)
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val block = stroke.toPx()
            val cx = size.toPx() / 2f
            val cy = cx
            val radius = cx - block / 2f - block * 0.4f
            val n = blocks.coerceAtLeast(8)
            val filled = (animated * n).toInt().coerceIn(0, n)
            val frontier = (filled - 1).coerceAtLeast(0)
            for (i in 0 until n) {
                val angle = -PI / 2 + i * 2 * PI / n
                val bx = (cx + radius * cos(angle) - block / 2f).toFloat()
                val by = (cy + radius * sin(angle) - block / 2f).toFloat()
                val isFrontier = i == frontier && filled < n && filled > 0
                when {
                    isFrontier -> {
                        // 前沿：光晕 + 亮块（运动的活力线条）
                        drawRect(
                            color = frontierColor.copy(alpha = 0.35f),
                            topLeft = Offset(bx - block * 0.45f, by - block * 0.45f),
                            size = Size(block * 1.9f, block * 1.9f)
                        )
                        drawRect(frontierColor, topLeft = Offset(bx, by), size = Size(block, block))
                    }
                    i < filled -> drawRect(color, topLeft = Offset(bx, by), size = Size(block, block))
                    else -> drawRect(trackColor, topLeft = Offset(bx, by), size = Size(block, block))
                }
            }
            if (showCheckOnFull && animated >= 0.999f) {
                // 中心像素对勾
                val p = (block * 1.1f)
                val startX = cx - (5 * p) / 2f
                val startY = cy - (5 * p) / 2f
                for (r in CHECK_PIXELS.indices) {
                    for (c in CHECK_PIXELS[r].indices) {
                        if (CHECK_PIXELS[r][c]) {
                            drawRect(
                                color,
                                topLeft = Offset(startX + c * p, startY + r * p),
                                size = Size(p, p)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 一次性自动填满的像素小圆环（用于动态里的"本轮完成"提示）。 */
@Composable
fun AutoFillCheckRing(size: Dp = 18.dp, stroke: Dp = 2.dp) {
    var done by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        done = 1f
    }
    CompletionRing(progress = done, size = size, stroke = stroke)
}
