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

/** 运动感淡绿色（完成/圆环强调色）。 */
val SportyGreen = Color(0xFF4ADE80)

/**
 * 内容完成提示图标：OIP-C.jpg（DeepSeek 鲸鱼 logo）像素化后的 14x14 网格，
 * 0 = 透明，其余为原图绿色像素（ARGB）。
 */
private val OIP_GLYPH = arrayOf(
    longArrayOf(0x00000000, 0x00000000, 0x00000000, 0xFF7FB183, 0xFF469350, 0xFF388A41, 0xFF519858, 0xFF98C19E, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0x00000000, 0xFF3E8F47, 0xFF428D4C, 0xFF66986D, 0xFF749D7A, 0xFF609665, 0xFF36883F, 0xFF61A069, 0x00000000, 0xFFA1D078, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0xFF41904A, 0xFF55915B, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0xFF539952, 0xFF70B44A, 0xFF85C24C, 0xFFA9C492, 0x00000000, 0x00000000),
    longArrayOf(0xFF8BB990, 0xFF418B4A, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0xFF9AC974, 0xFF7ABF43, 0xFF92B477, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0xFF519858, 0xFF6A9972, 0x00000000, 0xFFB3D09A, 0x00000000, 0x00000000, 0x00000000, 0xFFA3CF80, 0xFF82C349, 0xFF5D9D45, 0xFF6C896B, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0xFF398B43, 0xFF7FA282, 0xFFA9C58E, 0xFF7ABD43, 0xFFB1D592, 0x00000000, 0xFFAAD288, 0xFF75BB3C, 0xFFA8C988, 0xFF628F62, 0xFF5E845D, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0xFF3F8F48, 0xFF7DA383, 0x00000000, 0xFF99CA70, 0xFF84C151, 0xFF8FC65F, 0xFF7FC049, 0xFF90BD6F, 0x00000000, 0xFF6F9A6E, 0xFF648E61, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0xFF65A56C, 0xFF57955D, 0x00000000, 0x00000000, 0xFF98C96F, 0xFF7CBF45, 0xFF92BE6D, 0x00000000, 0x00000000, 0xFF5C975B, 0xFF7C9B7B, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0xFFAFCFB4, 0xFF388941, 0xFF9DB99F, 0x00000000, 0x00000000, 0xFFA2C883, 0x00000000, 0x00000000, 0xFF8AB188, 0xFF468A47, 0x00000000, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0xFF6EA975, 0xFF3C8D45, 0xFF9FC3A3, 0x00000000, 0x00000000, 0x00000000, 0xFF83AB83, 0xFF428C44, 0xFF7D9E7F, 0x00000000, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0x00000000, 0xFF72A878, 0xFF35883E, 0xFF3E8E48, 0xFF46924F, 0xFF418D46, 0xFF468C48, 0xFF7E9C7E, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0x00000000, 0x00000000, 0x00000000, 0xFF799E7C, 0xFF6F9B73, 0xFF7E9F81, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000),
    longArrayOf(0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000)
)

private const val OIP_SIZE = 14

/**
 * 像素进度圆环：由一圈方块组成，按进度顺时针逐个点亮（运动感淡绿），
 * 前沿方块带光晕（"运动的活力线条"），填满后中心出现像素化的 DeepSeek
 * 鲸鱼 logo（内容完成的动态提示）。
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
                // 中心：像素化的 DeepSeek 鲸鱼 logo（缩小）
                val p = size.toPx() * 0.034f
                val startX = cx - (OIP_SIZE * p) / 2f
                val startY = cy - (OIP_SIZE * p) / 2f
                for (r in 0 until OIP_SIZE) {
                    val row = OIP_GLYPH[r]
                    for (c in 0 until OIP_SIZE) {
                        val argb = row[c]
                        if (argb == 0L) continue
                        drawRect(
                            color = Color(argb.toInt()),
                            topLeft = Offset(startX + c * p, startY + r * p),
                            size = Size(p, p)
                        )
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
