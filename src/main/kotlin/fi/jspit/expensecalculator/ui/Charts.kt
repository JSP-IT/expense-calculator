package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.MathContext

data class Slice(val label: String, val value: BigDecimal, val color: Color)

private fun BigDecimal.ratio(of: BigDecimal): Float =
    if (of.signum() == 0) 0f else divide(of, MathContext.DECIMAL64).toFloat()

/**
 * A donut chart. The legend next to it carries the same information as text, and [description] is read by
 * screen readers.
 */
@Composable
fun DonutChart(slices: List<Slice>, description: String, size: Dp = 180.dp, centerText: String? = null, centerLabel: String? = null) {
    val total = slices.fold(BigDecimal.ZERO) { a, s -> a + s.value }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val measurer = rememberTextMeasurer()
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(size).semantics { contentDescription = description }) {
        val stroke = this.size.minDimension * 0.16f
        val inset = stroke / 2
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        var start = -90f
        val gap = if (slices.size > 1) 1.2f else 0f
        for (s in slices) {
            val sweep = s.value.ratio(total) * 360f
            if (sweep > gap) drawArc(s.color, start + gap / 2, sweep - gap, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            start += sweep
        }
        if (centerText != null) {
            val value = measurer.measure(centerText, TextStyle(fontSize = 17.sp, color = onSurface, fontFeatureSettings = "tnum"))
            val label = centerLabel?.let { measurer.measure(it, TextStyle(fontSize = 11.sp, color = muted)) }
            val totalH = value.size.height + (label?.size?.height ?: 0)
            val top = (this.size.height - totalH) / 2
            drawText(value, topLeft = Offset((this.size.width - value.size.width) / 2, top))
            label?.let { drawText(it, topLeft = Offset((this.size.width - it.size.width) / 2, top + value.size.height)) }
        }
    }
}

private fun DrawScope.label(
    measurer: TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    color: Color,
    center: Boolean = false,
    right: Boolean = false,
    size: Float = 11f,
    maxWidth: Float? = null,
) {
    val layout = measurer.measure(
        text,
        TextStyle(fontSize = size.sp, color = color),
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = maxWidth?.let { Constraints(maxWidth = it.toInt().coerceAtLeast(1)) } ?: Constraints(),
    )
    val dx = when {
        center -> layout.size.width / 2f
        right -> layout.size.width.toFloat()
        else -> 0f
    }
    drawText(layout, topLeft = Offset(x - dx, y - layout.size.height / 2f))
}

/** Twelve monthly bars with an average line. */
@Composable
fun MonthBars(values: List<BigDecimal>, labels: List<String>, average: BigDecimal, averageText: String, maxText: String, description: String) {
    val bar = MaterialTheme.colorScheme.primary
    val grid = LocalExtraColors.current.grid
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.tertiary
    val measurer = rememberTextMeasurer()
    Canvas(Modifier.fillMaxWidth().height(200.dp).semantics { contentDescription = description }) {
        val max = values.maxOrNull()?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
        val left = 4f
        val top = 18f
        val bottom = size.height - 22f
        val slot = (size.width - left) / values.size
        drawLine(grid, Offset(left, bottom), Offset(size.width, bottom), 1.5f)
        label(measurer, maxText, left, 6f, muted)
        drawLine(grid, Offset(left, top), Offset(size.width, top), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        values.forEachIndexed { i, v ->
            val h = (bottom - top) * v.ratio(max)
            val x = left + i * slot + slot * 0.18f
            drawRoundRect(bar, Offset(x, bottom - h), Size(slot * 0.64f, h), androidx.compose.ui.geometry.CornerRadius(4f, 4f))
            label(measurer, labels[i], left + i * slot + slot / 2, size.height - 9f, muted, center = true)
        }
        val ay = bottom - (bottom - top) * average.ratio(max)
        drawLine(accent, Offset(left, ay), Offset(size.width, ay), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
        label(measurer, averageText, size.width - 4f, ay - 10f, accent, right = true)
    }
}

/**
 * Revenue and total costs as lines over revenue from 0 to twice the break-even point (or the expected revenue).
 * The lines cross at break-even; the expected revenue is marked.
 */
@Composable
fun BreakEvenChart(
    fixedMonthly: BigDecimal,
    variableRatio: BigDecimal,
    breakEven: BigDecimal?,
    expected: BigDecimal,
    revenueLabel: String,
    costLabel: String,
    breakEvenLabel: String?,
    expectedLabel: String,
    axisMaxLabel: (BigDecimal) -> String,
    description: String,
) {
    val colors = LocalExtraColors.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    Canvas(Modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = description }) {
        val candidates = listOfNotNull(breakEven?.multiply(BigDecimal(2)), expected.multiply(BigDecimal("1.25")), fixedMonthly.multiply(BigDecimal(2)))
        val xMax = candidates.maxOrNull()?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
        val costAtMax = fixedMonthly + xMax.multiply(variableRatio)
        val yMax = maxOf(xMax, costAtMax)
        val left = 8f
        val top = 26f
        val bottom = size.height - 26f
        val right = size.width - 8f
        fun px(v: BigDecimal) = left + (right - left) * v.ratio(xMax)
        fun py(v: BigDecimal) = bottom - (bottom - top) * v.ratio(yMax)

        drawLine(colors.grid, Offset(left, bottom), Offset(right, bottom), 1.5f)
        drawLine(colors.grid, Offset(left, top), Offset(left, bottom), 1.5f)
        label(measurer, axisMaxLabel(xMax), right, size.height - 10f, muted, right = true)
        label(measurer, "0", left, size.height - 10f, muted)

        // Loss and profit areas are implied by the lines; draw the lines thick and with labels.
        drawLine(colors.revenue, Offset(px(BigDecimal.ZERO), py(BigDecimal.ZERO)), Offset(px(xMax), py(xMax)), 5f, StrokeCap.Round)
        drawLine(colors.cost, Offset(px(BigDecimal.ZERO), py(fixedMonthly)), Offset(px(xMax), py(costAtMax)), 5f, StrokeCap.Round)

        if (breakEven != null && breakEven <= xMax) {
            val x = px(breakEven)
            val y = py(breakEven)
            drawLine(muted, Offset(x, y), Offset(x, bottom), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
            drawCircle(onSurface, 7f, Offset(x, y))
            breakEvenLabel?.let { label(measurer, it, x, y - 16f, onSurface, center = true, size = 12f) }
        }
        if (expected.signum() > 0 && expected <= xMax) {
            val x = px(expected)
            drawLine(colors.revenue.copy(alpha = 0.6f), Offset(x, top), Offset(x, bottom), 1.5f)
            label(measurer, expectedLabel, x, top - 12f, colors.revenue, center = true)
        }
        // Legend inside the chart, upper left.
        drawLine(colors.revenue, Offset(left + 14f, top + 10f), Offset(left + 40f, top + 10f), 5f, StrokeCap.Round)
        label(measurer, revenueLabel, left + 48f, top + 10f, onSurface)
        drawLine(colors.cost, Offset(left + 14f, top + 32f), Offset(left + 40f, top + 32f), 5f, StrokeCap.Round)
        label(measurer, costLabel, left + 48f, top + 32f, onSurface)
    }
}

/** Horizontal bars for one figure across scenarios. Negative values grow to the left of the zero line. */
@Composable
fun CompareBars(values: List<Pair<String, BigDecimal?>>, colors: List<Color>, format: (BigDecimal) -> String, empty: String, description: String) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val grid = LocalExtraColors.current.grid
    val measurer = rememberTextMeasurer()
    Canvas(Modifier.fillMaxWidth().height((values.size * 40 + 8).dp).semantics { contentDescription = description }) {
        val present = values.mapNotNull { it.second }
        val maxAbs = present.maxOfOrNull { it.abs() }?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
        val hasNegative = present.any { it.signum() < 0 }
        val labelWidth = size.width * 0.32f
        val valueWidth = size.width * 0.2f
        val chartLeft = labelWidth
        val chartRight = size.width - valueWidth
        val zero = if (hasNegative) (chartLeft + chartRight) / 2 else chartLeft
        val span = if (hasNegative) (chartRight - chartLeft) / 2 else chartRight - chartLeft
        drawLine(grid, Offset(zero, 0f), Offset(zero, size.height), 1.5f)
        values.forEachIndexed { i, (name, v) ->
            val rowH = (size.height - 8f) / values.size
            val cy = rowH * i + rowH / 2
            label(measurer, name, 0f, cy, onSurface, maxWidth = labelWidth - 10f)
            if (v == null) {
                label(measurer, empty, chartLeft + 8f, cy, muted)
            } else {
                val w = span * v.abs().ratio(maxAbs)
                val x = if (v.signum() < 0) zero - w else zero
                drawRoundRect(colors[i % colors.size], Offset(x, cy - 10f), Size(maxOf(w, 2f), 20f), androidx.compose.ui.geometry.CornerRadius(4f, 4f))
                label(measurer, format(v), size.width, cy, onSurface, right = true)
            }
        }
    }
}
