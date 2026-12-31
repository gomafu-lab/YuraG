package com.example.yurag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yurag.core.GPoint
import com.example.yurag.core.MeterEngine
import com.example.yurag.core.MeterFrame
import com.example.yurag.core.MeterScale
import com.example.yurag.core.Thresholds
import java.util.Locale
import kotlin.math.sqrt

/**
 * 円メーター。[frame] は描画のときだけ読むので、
 * センサー値が変わっても再描画だけで済み、再コンポーズは起きない。
 */
@Composable
fun GMeter(
    frame: () -> MeterFrame,
    thresholds: Thresholds,
    fullScaleCentiG: Int,
    modifier: Modifier = Modifier,
) {
    val fullScaleG = fullScaleCentiG / 100.0
    val gridRings = MeterScale.gridRings(fullScaleCentiG)
    val measurer = rememberTextMeasurer()
    val lineColor = LocalContentColor.current
    val labelStyle = TextStyle(color = lineColor, fontSize = 12.sp)

    Canvas(modifier) {
        val f = frame()
        val dotRadius = 13.dp.toPx()
        val rimWidth = 6.dp.toPx()
        // 点が外周にあっても欠けないだけの余白を取る
        val radius = size.minDimension / 2 - dotRadius
        if (radius <= 0f) return@Canvas

        fun ringRadius(g: Double) = (g / fullScaleG).toFloat() * radius
        fun position(p: GPoint): Offset {
            val limited = p.limitedTo(fullScaleG)
            return Offset(center.x + ringRadius(limited.x), center.y - ringRadius(limited.y))
        }

        // 目盛り
        val thin = 1.dp.toPx()
        val grid = lineColor.copy(alpha = 0.45f)
        for (ring in gridRings) {
            drawCircle(grid, ringRadius(ring / 100.0), style = Stroke(thin))
        }
        val dx = Offset(radius, 0f)
        val dy = Offset(0f, radius)
        drawLine(grid, center - dx, center + dx, thin)
        drawLine(grid, center - dy, center + dy, thin)

        // しきい値は破線(外周より外なら描かない)
        val dash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))
        for (g in listOf(thresholds.cautionG, thresholds.strongG)) {
            if (g < fullScaleG) {
                drawCircle(
                    lineColor, ringRadius(g),
                    style = Stroke(2.dp.toPx(), pathEffect = dash),
                )
            }
        }

        // 外周
        drawCircle(lineColor, radius, style = Stroke(rimWidth))

        // 目盛りの値。外周の値は円のすぐ外に置く
        for (ring in gridRings + fullScaleCentiG) {
            val label = measurer.measure(ringLabel(ring), labelStyle)
            val gap = if (ring == fullScaleCentiG) rimWidth / 2 else 0f
            val d = ringRadius(ring / 100.0) / sqrt(2f) + gap
            drawText(label, topLeft = center + Offset(d + 2.dp.toPx(), d))
        }

        // 軌跡(古いほど薄い)
        val now = f.trail.lastOrNull()?.timestampNs ?: 0L
        for (i in 1 until f.trail.size) {
            val age = (now - f.trail[i].timestampNs).toFloat() / MeterEngine.TRAIL_NS
            drawLine(
                color = lineColor.copy(alpha = 0.6f * (1f - age).coerceIn(0f, 1f)),
                start = position(f.trail[i - 1].point),
                end = position(f.trail[i].point),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Butt,
            )
        }

        val dot = position(f.point)
        drawCircle(lineColor, dotRadius, dot)
    }
}

private fun ringLabel(centiG: Int) =
    if (centiG % 10 == 0) "0.${centiG / 10}" else String.format(Locale.ROOT, "0.%02d", centiG)
