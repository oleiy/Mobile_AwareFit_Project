package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.domain.calc.TrendPoint

/** Tyle jednostek ma co najmniej cała wysokość, żeby zmiana o 0,2 nie wyglądała jak skok. */
private const val MIN_SPAN = 2.0

/**
 * Mała linia bez osi: odstępy są takie jak między datami, a kropka stoi na końcu (z [hasStart] także na początku).
 * [hasArea] wypełnia miejsce pod linią. Jeden pomiar to sama kropka na końcu przerywanej linii.
 * Czytnik ją pomija, więc wartości i zmiana muszą stać obok jako tekst.
 */
@Composable
fun TrendLine(points: List<TrendPoint>, modifier: Modifier = Modifier, hasStart: Boolean = false, hasArea: Boolean = false) {
    val color = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val radius = 3.dp.toPx()
        if (points.size == 1) {
            val end = Offset(size.width - radius, size.height / 2)
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))
            drawLine(emptyColor, Offset(0f, end.y), end, 1.dp.toPx(), pathEffect = dash)
            drawCircle(color, radius, end)
            return@Canvas
        }
        val low = points.minOf { it.value }
        val high = points.maxOf { it.value }
        val span = maxOf(high - low, MIN_SPAN)
        val middle = (low + high) / 2
        val firstDay = points.first().date.toEpochDay()
        val days = (points.last().date.toEpochDay() - firstDay).coerceAtLeast(1)
        val offsets = points.map {
            Offset(
                x = radius + (it.date.toEpochDay() - firstDay) / days.toFloat() * (size.width - 2 * radius),
                y = size.height / 2 - ((it.value - middle) / span).toFloat() * (size.height - 2 * radius),
            )
        }
        val path = Path().apply {
            offsets.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
        }
        if (hasArea) {
            val area = Path().apply {
                addPath(path)
                lineTo(offsets.last().x, size.height)
                lineTo(offsets.first().x, size.height)
                close()
            }
            drawPath(area, color.copy(alpha = 0.14f))
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (hasStart) drawCircle(color, radius, offsets.first())
        drawCircle(color, radius, offsets.last())
    }
}
