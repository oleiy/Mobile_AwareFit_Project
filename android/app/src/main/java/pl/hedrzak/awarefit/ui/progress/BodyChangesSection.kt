package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.MetricTrend
import pl.hedrzak.awarefit.domain.calc.TrendPeriod
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.TrendLine
import pl.hedrzak.awarefit.ui.component.ViewToggle
import pl.hedrzak.awarefit.ui.component.alignTextToEnd
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.measurement.label
import pl.hedrzak.awarefit.ui.measurement.metricText

/** Pomiary ciała w czasie: waga z linią i obwody w wierszach, ostatni pomiar wobec pierwszego w okresie. */
@Composable
fun BodyChangesSection(
    changes: BodyChanges,
    onPeriodSelected: (TrendPeriod) -> Unit,
    onHistoryClick: () -> Unit,
    onAddClick: () -> Unit,
) {
    val title = @Composable { modifier: Modifier ->
        CardHeader(stringResource(R.string.measurements_title), modifier) {
            if (changes.hasMeasurements) {
                // Dla czytnika pełna nazwa, bo „Historia” to także zakładka z treningami.
                val description = stringResource(R.string.measurements_history)
                TextButton(onHistoryClick, Modifier.alignTextToEnd().semantics { contentDescription = description }) {
                    Text(stringResource(R.string.measurements_history_short), Modifier.clearAndSetSemantics {})
                }
            }
        }
    }
    if (!changes.hasMeasurements) {
        AwareSection {
            title(Modifier)
            MutedText(stringResource(R.string.body_changes_empty))
            FilledTonalButton(onAddClick, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.measurement_add))
            }
        }
        return
    }
    AwareSection(header = { title(Modifier.padding(vertical = 8.dp)) }) {
        ViewToggle(
            options = listOf(
                TrendPeriod.MONTHS_3 to stringResource(R.string.period_months, 3),
                TrendPeriod.YEAR to stringResource(R.string.period_year),
                TrendPeriod.ALL to stringResource(R.string.period_all),
            ),
            selected = changes.period,
            onSelect = onPeriodSelected,
        )
        if (changes.trends.isEmpty()) {
            MutedText(stringResource(R.string.body_changes_none_in_period))
            return@AwareSection
        }
        val (weight, circumferences) = changes.trends.partition { it.metric == BodyMetric.WEIGHT }
        weight.forEach { Weight(it) }
        if (circumferences.isNotEmpty()) {
            Text(
                stringResource(R.string.measurements_circumferences),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            )
            circumferences.forEachIndexed { index, trend ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Circumference(trend)
            }
        }
        if (changes.trends.any { it.change != null }) {
            Text(
                stringResource(R.string.body_changes_info),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Weight(trend: MetricTrend) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val description = trendDescription(trend)
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column {
            Text(stringResource(trend.metric.label), style = MaterialTheme.typography.labelMedium, color = muted)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Text(metricText(trend.metric, trend.last.value), style = MaterialTheme.typography.titleLarge)
                if (trend.change == null) MutedText(stringResource(R.string.body_changes_one)) else Change(trend)
            }
        }
        if (trend.change != null) {
            TrendLine(trend.points, Modifier.fillMaxWidth().height(56.dp), hasStart = true)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(trend.first, trend.last).forEach {
                    Text(
                        stringResource(R.string.plan_joined, formatDate(it.date), metricText(trend.metric, it.value)),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun Circumference(trend: MetricTrend) {
    val description = trendDescription(trend)
    val name = @Composable { modifier: Modifier ->
        Text(stringResource(trend.metric.label), modifier, style = MaterialTheme.typography.bodyMedium)
    }
    val value = @Composable { Text(metricText(trend.metric, trend.last.value), style = MaterialTheme.typography.titleSmall) }
    val row = Modifier.fillMaxWidth().padding(vertical = 4.dp).clearAndSetSemantics { contentDescription = description }
    if (LocalDensity.current.fontScale >= 1.3f) {
        Column(row) {
            name(Modifier)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                value()
                Change(trend)
            }
        }
        return
    }
    Row(row, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        name(Modifier.weight(1f))
        Box(Modifier.width(48.dp).height(20.dp)) {
            if (trend.change != null) TrendLine(trend.points, Modifier.matchParentSize())
        }
        Box(Modifier.weight(1.2f), Alignment.CenterEnd) { value() }
        Box(Modifier.weight(1.3f), Alignment.CenterEnd) { Change(trend) }
    }
}

/** Strzałka i liczba w kolorze pomocniczym: wzrost nie jest z góry dobry ani zły. */
@Composable
private fun Change(trend: MetricTrend) {
    val change = trend.change ?: return MutedText(stringResource(R.string.value_missing))
    if (change == 0.0) return MutedText(stringResource(R.string.measurement_no_change))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painterResource(if (change > 0) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        MutedText(metricText(trend.metric, abs(change)))
    }
}

/** „Waga: 82,4 kg, spadek o 1,6 kg od 25 września 2026”. */
@Composable
private fun trendDescription(trend: MetricTrend): String {
    val change = trend.change
    val summary = when {
        change == null -> stringResource(R.string.body_changes_one)
        change == 0.0 -> stringResource(R.string.body_changes_same, formatLongDate(trend.first.date))
        else -> stringResource(
            if (change > 0) R.string.body_changes_up else R.string.body_changes_down,
            metricText(trend.metric, abs(change)),
            formatLongDate(trend.first.date),
        )
    }
    return stringResource(
        R.string.body_changes_description,
        stringResource(trend.metric.label),
        metricText(trend.metric, trend.last.value),
        summary,
    )
}
