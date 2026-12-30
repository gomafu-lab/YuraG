package com.example.yurag.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yurag.core.Comfort
import com.example.yurag.core.GPoint
import com.example.yurag.core.MeterEngine
import com.example.yurag.core.MeterFrame
import com.example.yurag.core.Thresholds
import kotlin.math.sqrt

/** 外周のG */
private const val FULL_SCALE_G = 0.5
private const val RING_COUNT = 5

/**
 * 円メーター。[frame] は描画のときだけ読むので、
 * センサー値が変わっても再描画だけで済み、再コンポーズは起きない。
 */
@Composable
fun GMeter(frame: () -> MeterFrame, thresholds: Thresholds, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outline
    val labelStyle = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)

    Canvas(modifier) {
        val f = frame()
        val dotRadius = 13.dp.toPx()
        val rimWidth = 6.dp.toPx()
        // 点が外周にあっても欠けないだけの余白を取る
        val radius = size.minDimension / 2 - dotRadius
        if (radius <= 0f) return@Canvas

        fun ringRadius(g: Double) = (g / FULL_SCALE_G).toFloat() * radius
        fun position(p: GPoint): Offset {
            val scale = if (p.total > FULL_SCALE_G) FULL_SCALE_G / p.total else 1.0
            return Offset(
                center.x + ringRadius(p.x * scale),
                center.y - ringRadius(p.y * scale),
            )
        }

        // 目盛り
        val thin = 1.dp.toPx()
        val grid = gridColor.copy(alpha = 0.6f)
        for (i in 1 until RING_COUNT) {
            drawCircle(grid, radius * i / RING_COUNT, style = Stroke(thin))
        }
        val dx = Offset(radius, 0f)
        val dy = Offset(0f, radius)
        drawLine(grid, center - dx, center + dx, thin)
        drawLine(grid, center - dy, center + dy, thin)

        // しきい値
        val thresholdStroke = Stroke(1.5.dp.toPx())
        drawCircle(
            Comfort.CAUTION.color.copy(alpha = 0.7f), ringRadius(thresholds.cautionG),
            style = thresholdStroke,
        )
        drawCircle(
            Comfort.STRONG.color.copy(alpha = 0.7f), ringRadius(thresholds.strongG),
            style = thresholdStroke,
        )

        // 外周
        drawCircle(f.comfort.color, radius, style = Stroke(rimWidth))

        for (i in 1 until RING_COUNT) {
            val label = measurer.measure("0.$i", labelStyle)
            val d = radius * i / RING_COUNT / sqrt(2f)
            drawText(label, topLeft = center + Offset(d + 2.dp.toPx(), d))
        }

        // 軌跡(古いほど薄い)
        val now = f.trail.lastOrNull()?.timestampNs ?: 0L
        for (i in 1 until f.trail.size) {
            val age = (now - f.trail[i].timestampNs).toFloat() / MeterEngine.TRAIL_NS
            drawLine(
                color = Color.White.copy(alpha = 0.6f * (1f - age).coerceIn(0f, 1f)),
                start = position(f.trail[i - 1].point),
                end = position(f.trail[i].point),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Butt,
            )
        }

        val dot = position(f.point)
        drawCircle(f.comfort.color, dotRadius, dot)
        drawCircle(Color.White, dotRadius, dot, style = Stroke(2.dp.toPx()))
    }
}
