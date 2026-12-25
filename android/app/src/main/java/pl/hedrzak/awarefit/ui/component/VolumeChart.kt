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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.calc.axisValues
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

private val dayLabel = DateTimeFormatter.ofPattern("dd.MM", Locale.forLanguageTag("pl-PL"))

/** „24,6 t”. */
@Composable
fun tonnesText(volumeKg: Double) = stringResource(R.string.value_tonnes, formatNumber(volumeKg / 1000, maxDecimals = 1))

/**
 * Słupki objętości od zera (zasady_ui 2.6), każdy z wpisanym tonażem. Gdy liczby się nie mieszczą,
 * tracą miejsce po przecinku, a przy dużym tekście zostaje tylko bieżący albo dotknięty słupek; czytnik dostaje cały wykres jako jedno zdanie.
 */
@Composable
fun VolumeChart(series: VolumeSeries, modifier: Modifier = Modifier) {
    var selected by rememberSaveable(series.period) { mutableIntStateOf(series.buckets.lastIndex) }
    val measurer = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val palette = AwareColors
    val axisStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant)
    val valueStyle: TextStyle = MaterialTheme.typography.labelSmall.copy(color = colors.onSurface)
    val months = stringArrayResource(R.array.months_short)
    val labels = series.buckets.map {
        if (series.period.isMonthly) months[it.start.monthValue - 1] else dayLabel.format(it.start)
    }
    val tonnes = series.buckets.map { it.volumeKg / 1000 }
    val axis = axisValues(tonnes.max())
    val axisLabels = axis.map { formatNumber(it, maxDecimals = 2) }
    val description = stringResource(
        if (series.period.isMonthly) R.string.chart_months_description else R.string.chart_weeks_description,
        series.buckets.size,
        tonnesText(series.current.volumeKg),
        tonnesText(series.buckets.maxOf { it.volumeKg }),
    )
    // Wysokość rośnie z tekstem, żeby podpisy nie zjadły słupków.
    val height = 160.dp + 40.dp * (LocalDensity.current.fontScale - 1).coerceAtLeast(0f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { contentDescription = description }
            .pointerInput(series.period) {
                detectTapGestures { tap ->
                    val left = axisLabels.maxOf { measurer.measure(it, axisStyle).size.width } + 8.dp.toPx()
                    val slot = (size.width - left) / series.buckets.size
                    if (tap.x >= left) selected = ((tap.x - left) / slot).toInt().coerceIn(0, series.buckets.lastIndex)
                }
            },
    ) {
        val axisTexts = axisLabels.map { measurer.measure(it, axisStyle) }
        val xTexts = labels.map { measurer.measure(it, axisStyle) }
        val left = axisTexts.maxOf { it.size.width } + 8.dp.toPx()
        val slot = (size.width - left) / series.buckets.size
        // Puste = liczby nie mieszczą się nad wszystkimi słupkami.
        val values = listOf(1, 0).firstNotNullOfOrNull { decimals ->
            tonnes.map { measurer.measure(formatNumber(it, maxDecimals = decimals), valueStyle) }
                .takeIf { texts -> texts.all { it.size.width <= slot - 1.dp.toPx() } }
        }
        val value = measurer.measure(formatNumber(tonnes[selected], maxDecimals = 1), valueStyle)
        val marked = if (values == null) selected else tonnes.lastIndex
        val top = value.size.height + 4.dp.toPx()
        val bottom = size.height - xTexts.maxOf { it.size.height } - 4.dp.toPx()
        val plot = bottom - top
        axis.forEachIndexed { index, line ->
            val y = bottom - (line / axis.last()).toFloat() * plot
            drawLine(colors.outlineVariant, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
            val text = axisTexts[index]
            drawText(text, topLeft = Offset(0f, (y - text.size.height / 2f).coerceIn(0f, size.height - text.size.height)))
        }
        val barWidth = slot * 0.6f
        // Podpisy, które by się stykały, pokazujemy co kilka, licząc od ostatniego.
        // Skrajny podpis jest dosuwany do krawędzi, więc potrzebuje więcej miejsca niż środkowe.
        val widest = xTexts.maxOf { it.size.width }.toFloat()
        val step = ceil((maxOf(widest, widest * 1.5f - slot / 2) + 4.dp.toPx()) / slot).toInt().coerceAtLeast(1)
        tonnes.forEachIndexed { index, t ->
            val center = left + slot * (index + 0.5f)
            val barTop = bottom - (t / axis.last()).toFloat() * plot
            if (t > 0) {
                val radius = CornerRadius(4.dp.toPx())
                drawRoundRect(
                    palette.barGradient(barTop, bottom),
                    Offset(center - barWidth / 2, barTop),
                    Size(barWidth, bottom - barTop),
                    radius,
                )
                values?.get(index)?.let {
                    drawText(it, topLeft = Offset(center - it.size.width / 2f, barTop - it.size.height - 2.dp.toPx()))
                }
            }
            // Okres z podpisaną wartością jest podpisany zawsze; sąsiednie podpisy, które by na niego weszły, znikają.
            val isLabelled = (tonnes.lastIndex - index) % step == 0 && abs(index - marked) >= step
            if (index == marked || isLabelled) {
                val text = xTexts[index]
                drawText(text, if (values == null && index == marked) colors.onSurface else colors.onSurfaceVariant, topLeft = Offset((center - text.size.width / 2f).coerceIn(left, size.width - text.size.width), bottom + 4.dp.toPx()))
            }
        }
        if (values != null) return@Canvas
        val center = left + slot * (selected + 0.5f)
        val valueLeft = (center - value.size.width / 2f).coerceIn(left, size.width - value.size.width)
        // Podpis bywa szerszy od słupka, więc staje nad najwyższym z tych, które zasłania.
        val covered = tonnes.filterIndexed { index, _ ->
            val middle = left + slot * (index + 0.5f)
            middle + barWidth / 2 > valueLeft && middle - barWidth / 2 < valueLeft + value.size.width
        }
        val coveredTop = bottom - (covered.max() / axis.last()).toFloat() * plot
        drawText(value, topLeft = Offset(valueLeft, coveredTop - value.size.height - 2.dp.toPx()))
    }
}
