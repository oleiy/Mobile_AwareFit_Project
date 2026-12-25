package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Linia wyników z kolejnych treningów (zasady_ui 2.6), każdy punkt z wartością. Gdy wartości się nie mieszczą,
 * zostaje ostatnia albo dotknięta. Czytnik dostaje cały wykres jako jedno zdanie.
 */
@Composable
fun ProgressChart(
    values: List<Double>,
    labels: List<String>,
    axis: List<Double>,
    format: (Double) -> String,
    description: String,
    /** Kolor karty; oddziela wartości od linii, która pod nimi przechodzi. */
    background: Color,
    modifier: Modifier = Modifier,
) {
    var selected by remember(values) { mutableIntStateOf(values.lastIndex) }
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val axisStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant)
    val valueStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurface)
    val axisLabels = axis.map(format)
    // Wysokość rośnie z tekstem, żeby podpisy nie zjadły wykresu.
    val height = 160.dp + 40.dp * (LocalDensity.current.fontScale - 1).coerceAtLeast(0f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { contentDescription = description }
            .pointerInput(values, axisLabels) {
                detectTapGestures { tap ->
                    val left = axisLabels.maxOf { measurer.measure(it, axisStyle).size.width } + 8.dp.toPx()
                    val slot = (size.width - left) / values.size
                    if (tap.x >= left) selected = ((tap.x - left) / slot).toInt().coerceIn(0, values.lastIndex)
                }
            },
    ) {
        val axisTexts = axisLabels.map { measurer.measure(it, axisStyle) }
        val xTexts = labels.map { measurer.measure(it, axisStyle) }
        val valueTexts = values.map { measurer.measure(format(it), valueStyle) }
        val left = axisTexts.maxOf { it.size.width } + 8.dp.toPx()
        val gap = 6.dp.toPx()
        val top = valueTexts.maxOf { it.size.height } + gap
        val bottom = size.height - xTexts.maxOf { it.size.height } - 4.dp.toPx()
        val slot = (size.width - left) / values.size
        fun y(value: Double) = bottom - ((value - axis.first()) / (axis.last() - axis.first())).toFloat() * (bottom - top)

        axis.forEachIndexed { index, line ->
            drawLine(colors.outlineVariant, Offset(left, y(line)), Offset(size.width, y(line)), 1.dp.toPx())
            val text = axisTexts[index]
            drawText(text, topLeft = Offset(0f, (y(line) - text.size.height / 2f).coerceIn(0f, size.height - text.size.height)))
        }

        val points = values.mapIndexed { index, value -> Offset(left + slot * (index + 0.5f), y(value)) }
        val path = Path().apply {
            points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
        }
        drawPath(path, colors.primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEach { drawCircle(colors.primary, 4.dp.toPx(), it) }

        val showsAll = valueTexts.all { it.size.width <= slot - 2.dp.toPx() }
        val marked = if (showsAll) values.lastIndex else selected
        // Podpisy dat, które by się stykały, pokazujemy co kilka, licząc od ostatniego.
        val widest = xTexts.maxOf { it.size.width }.toFloat()
        val step = ceil((maxOf(widest, widest * 1.5f - slot / 2) + 4.dp.toPx()) / slot).toInt().coerceAtLeast(1)
        points.forEachIndexed { index, point ->
            if (showsAll || index == selected) {
                val text = valueTexts[index]
                val x = (point.x - text.size.width / 2f).coerceIn(left, size.width - text.size.width)
                val topLeft = Offset(x, point.y - text.size.height - gap)
                drawText(text, background, topLeft, drawStyle = Stroke(4.dp.toPx(), join = StrokeJoin.Round))
                // Obrys zostaje w pędzlu tekstu, dlatego wypełnienie trzeba podać wprost.
                drawText(text, colors.onSurface, topLeft, drawStyle = Fill)
            }
            if (index == marked || (values.lastIndex - index) % step == 0 && abs(index - marked) >= step) {
                val text = xTexts[index]
                val color = if (!showsAll && index == marked) colors.onSurface else colors.onSurfaceVariant
                val x = (point.x - text.size.width / 2f).coerceIn(left, size.width - text.size.width)
                drawText(text, color, Offset(x, bottom + 4.dp.toPx()))
            }
        }
    }
}
