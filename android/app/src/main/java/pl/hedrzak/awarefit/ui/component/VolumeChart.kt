package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.util.Locale
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

private val dayLabel = DateTimeFormatter.ofPattern("dd.MM", Locale.forLanguageTag("pl-PL"))

/** „24,6 t”. */
@Composable
fun tonnesText(volumeKg: Double) = stringResource(R.string.value_tonnes, formatNumber(volumeKg / 1000, maxDecimals = 1))

/** Małe słupki bez podpisów, od najstarszego. Przy [isLastOngoing] ostatni ma sam obrys, tak samo jak na dużym wykresie. */
@Composable
fun MiniBars(values: List<Double>, modifier: Modifier = Modifier, isLastOngoing: Boolean = false, gap: Dp = 6.dp) {
    val barColor = AwareColors.bar
    val ongoingColor = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val highest = values.maxOrNull() ?: 0.0
        if (highest <= 0) return@Canvas
        val space = gap.toPx()
        val outline = 1.5.dp.toPx()
        val width = (size.width - space * (values.size - 1)) / values.size
        values.forEachIndexed { index, value ->
            if (value <= 0) return@forEachIndexed
            // Mała wartość ma być widoczna jako słupek, a nie kreska.
            val height = (value / highest * size.height).toFloat().coerceAtLeast(outline * 4)
            val topLeft = Offset(index * (width + space), size.height - height)
            val radius = CornerRadius(minOf(4.dp.toPx(), height / 2, width / 2))
            if (isLastOngoing && index == values.lastIndex) {
                val inset = outline / 2
                drawRoundRect(
                    ongoingColor,
                    topLeft + Offset(inset, inset),
                    Size(width - outline, height - outline),
                    radius,
                    Stroke(outline),
                )
            } else {
                drawRoundRect(barColor, topLeft, Size(width, height), radius)
            }
        }
    }
}

/**
 * Słupki objętości od zera (zasady_ui 2.6), bez osi: wyróżniony jest ostatni pełny okres, a bieżący, który jeszcze trwa,
 * ma sam obrys. Tonaż stoi nad nimi i nad dotkniętym słupkiem; czytnik dostaje cały wykres jako jedno zdanie.
 */
@Composable
fun VolumeChart(series: VolumeSeries, modifier: Modifier = Modifier) {
    val currentIndex = series.buckets.lastIndex
    val fullIndex = currentIndex - 1
    var selected by rememberSaveable(series.period) { mutableIntStateOf(fullIndex) }
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val barColor = AwareColors.bar
    val labelStyle = MaterialTheme.typography.bodySmall
    val valueStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurface)
    val months = stringArrayResource(R.array.months_short)
    val ongoing = stringResource(R.string.chart_ongoing)
    val labels = series.buckets.mapIndexed { index, bucket ->
        when {
            index == currentIndex -> ongoing
            series.period.isMonthly -> months[bucket.start.monthValue - 1]
            else -> dayLabel.format(bucket.start)
        }
    }
    val tonnes = series.buckets.map { it.volumeKg / 1000 }
    val description = stringResource(
        if (series.period.isMonthly) R.string.chart_months_description else R.string.chart_weeks_description,
        series.buckets.size,
        tonnesText(series.current.volumeKg),
        tonnesText(series.buckets.maxOf { it.volumeKg }),
    )
    // Wysokość rośnie z tekstem, żeby podpisy nie zjadły słupków.
    val height = 192.dp + 40.dp * (LocalDensity.current.fontScale - 1).coerceAtLeast(0f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { contentDescription = description }
            .pointerInput(series.period) {
                detectTapGestures { tap -> selected = (tap.x / size.width * series.buckets.size).toInt().coerceIn(0, currentIndex) }
            },
    ) {
        val slot = size.width / series.buckets.size
        val gap = 4.dp.toPx()
        val labelTexts = labels.map { measurer.measure(it, labelStyle) }
        val valueTexts = tonnes.map { measurer.measure(formatNumber(it, maxDecimals = 1), valueStyle) }
        val top = valueTexts.maxOf { it.size.height } + gap
        val bottom = size.height - labelTexts.maxOf { it.size.height } - gap
        val barWidth = (slot - 8.dp.toPx()).coerceIn(slot * 0.6f, 56.dp.toPx().coerceAtLeast(slot * 0.6f))
        val outline = 2.dp.toPx()
        fun center(index: Int) = slot * (index + 0.5f)
        fun barTop(index: Int) = bottom - (tonnes[index] / tonnes.max()).toFloat() * (bottom - top)
        fun textLeft(index: Int, width: Int) = (center(index) - width / 2f).coerceIn(0f, size.width - width)

        tonnes.indices.filter { tonnes[it] > 0 }.forEach { index ->
            val left = center(index) - barWidth / 2
            val barHeight = bottom - barTop(index)
            val radius = CornerRadius(minOf(8.dp.toPx(), barWidth / 2, barHeight / 2))
            if (index == currentIndex) {
                // Obrys rysuje się po obu stronach krawędzi, więc odsuwamy go do środka.
                drawRoundRect(
                    colors.primary,
                    Offset(left + outline / 2, barTop(index) + outline / 2),
                    Size(barWidth - outline, (barHeight - outline).coerceAtLeast(0f)),
                    radius,
                    Stroke(outline),
                )
            } else {
                drawRoundRect(if (index == fullIndex) colors.primary else barColor, Offset(left, barTop(index)), Size(barWidth, barHeight), radius)
            }
        }
        // Od najważniejszego; napis, który wszedłby na poprzedni, znika.
        val order = listOf(selected, fullIndex, currentIndex).distinct()
        val shownValues = mutableListOf<ClosedFloatingPointRange<Float>>()
        order.filter { tonnes[it] > 0 }.forEach { index ->
            val text = valueTexts[index]
            val left = textLeft(index, text.size.width)
            val right = left + text.size.width
            if (shownValues.any { left < it.endInclusive + gap && right > it.start - gap }) return@forEach
            shownValues += left..right
            // Liczba bywa szersza od słupka, więc staje nad najwyższym z tych, które zasłania.
            val highest = tonnes.indices
                .filter { center(it) + barWidth / 2 > left && center(it) - barWidth / 2 < right }
                .minOf { barTop(it) }
            drawText(text, topLeft = Offset(left, highest - text.size.height - gap / 2))
        }
        val shownLabels = mutableListOf<ClosedFloatingPointRange<Float>>()
        (order + tonnes.indices.reversed().filter { it !in order }).forEach { index ->
            val text = labelTexts[index]
            val left = textLeft(index, text.size.width)
            val right = left + text.size.width
            if (shownLabels.any { left < it.endInclusive + gap && right > it.start - gap }) return@forEach
            shownLabels += left..right
            val color = if (index == selected) colors.onSurface else colors.onSurfaceVariant
            drawText(text, color, Offset(left, bottom + gap))
        }
    }
}
