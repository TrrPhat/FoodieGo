package com.app.foodiego.ui.components.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.foodiego.ui.theme.FoodieColors as C
import com.app.foodiego.ui.theme.FoodieRadii
import com.app.foodiego.ui.theme.FoodieStroke

/** Striped scalloped valance of a street-food cart: the signature edge of the app. */
@Composable
fun AwningEdge(modifier: Modifier = Modifier, backdrop: Color = C.Background, height: Dp = 20.dp) {
    val paints = listOf(C.PaintChili, C.PaintCream)
    val line = C.Outline
    Canvas(modifier.fillMaxWidth().height(height).background(backdrop)) {
        val stroke = FoodieStroke.card.toPx()
        // Odd count so both ends finish on chili
        val count = (size.width / (height * 1.5f).toPx()).toInt().coerceAtLeast(3) or 1
        val w = size.width / count
        val drop = size.height - stroke
        repeat(count) { index ->
            val flap = Path().apply {
                moveTo(index * w, 0f)
                lineTo(index * w, drop * 0.35f)
                cubicTo(index * w, drop * 1.2f, (index + 1) * w, drop * 1.2f, (index + 1) * w, drop * 0.35f)
                lineTo((index + 1) * w, 0f)
                close()
            }
            drawPath(flap, paints[index % 2])
            drawPath(flap, line, style = Stroke(stroke))
        }
    }
}

/** Painted wall of sun rays used behind big mascot moments. */
@Composable
fun SunburstField(
    modifier: Modifier = Modifier,
    paint: Color = C.PaintYellow,
    ray: Color = C.PaintCream.copy(alpha = 0.55f),
    originY: Float = 0.4f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.background(paint).clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * originY)
            val radius = size.height + size.width
            repeat(14) { index ->
                drawArc(
                    color = ray,
                    startAngle = index * 360f / 14f,
                    sweepAngle = 180f / 14f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2)
                )
            }
        }
        content()
    }
}

/** What Bếp Pin shouts. The tail points at the mascot standing on the left. */
@Composable
fun SpeechBubble(
    modifier: Modifier = Modifier,
    color: Color = C.Surface,
    content: @Composable BoxScope.() -> Unit
) {
    val line = C.Outline
    val drop = C.HardShadow
    Box(
        modifier
            .drawWithCache {
                val tail = 12.dp.toPx()
                val radius = CornerRadius(FoodieRadii.card.toPx())
                val body = Path().apply {
                    addRoundRect(RoundRect(Rect(tail, 0f, size.width, size.height), radius))
                }
                val y = size.height * 0.58f
                val pointer = Path().apply {
                    moveTo(tail + 2f, y - 10.dp.toPx())
                    lineTo(0f, y + 4.dp.toPx())
                    lineTo(tail + 2f, y + 10.dp.toPx())
                    close()
                }
                val bubble = Path().apply { op(body, pointer, PathOperation.Union) }
                val offset = FoodieStroke.dropSmall.toPx()
                onDrawBehind {
                    drawContext.transform.translate(offset, offset)
                    drawPath(bubble, drop)
                    drawContext.transform.translate(-offset, -offset)
                    drawPath(bubble, color)
                    drawPath(bubble, line, style = Stroke(FoodieStroke.card.toPx()))
                }
            }
            .padding(start = 12.dp),
        content = content
    )
}

/** Sector paints of the wheel; neighbours never share a colour. */
fun wheelPaint(index: Int, segments: Int): Color {
    val paints = listOf(C.PaintYellow, C.PaintSky, C.PaintPink, C.PaintHerb, C.PaintCream)
    val slot = index % paints.size
    return if (index == segments - 1 && slot == 0 && segments > 1) paints[2] else paints[slot]
}

/** Fairground rim, bulbs and sectors shared by the teaser and the real wheel. */
fun DrawScope.drawFairWheel(segments: Int, litPhase: Int) {
    val line = FoodieStroke.card.toPx()
    val outer = size.minDimension / 2f - line / 2f
    val rim = outer * 0.12f
    val inner = outer - rim
    drawCircle(C.PaintChili, outer)
    drawCircle(C.Outline, outer, style = Stroke(line))
    val box = Offset(center.x - inner, center.y - inner)
    val sector = 360f / segments
    repeat(segments) { index ->
        drawArc(wheelPaint(index, segments), -90f + index * sector, sector, true, box, Size(inner * 2, inner * 2))
        if (segments > 1) drawArc(C.PaintInk, -90f + index * sector, sector, true, box, Size(inner * 2, inner * 2), style = Stroke(line))
    }
    drawCircle(C.PaintInk, inner, style = Stroke(line))
    val bulbs = 20
    repeat(bulbs) { index ->
        val angle = Math.toRadians(index * 360.0 / bulbs)
        val radius = outer - rim / 2f
        drawCircle(
            color = if ((index + litPhase) % 2 == 0) C.PaintYellow else C.PaintCream,
            radius = rim * 0.26f,
            center = Offset(center.x + radius * kotlin.math.cos(angle).toFloat(), center.y + radius * kotlin.math.sin(angle).toFloat())
        )
    }
}
