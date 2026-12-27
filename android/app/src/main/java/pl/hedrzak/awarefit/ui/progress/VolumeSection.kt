package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import kotlin.math.abs
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.ViewToggle
import pl.hedrzak.awarefit.ui.component.VolumeChart
import pl.hedrzak.awarefit.ui.component.tonnesText
import pl.hedrzak.awarefit.ui.format.formatMonth
import pl.hedrzak.awarefit.ui.format.formatNumber

/** Okres: 4, 8, 12 tygodni, a w Progresie także rok. */
@Composable
fun PeriodToggle(periods: List<VolumePeriod>, selected: VolumePeriod, onSelect: (VolumePeriod) -> Unit) {
    ViewToggle(
        options = periods.map { period ->
            period to when (period) {
                VolumePeriod.WEEKS_4 -> stringResource(R.string.period_weeks, 4)
                VolumePeriod.WEEKS_8 -> stringResource(R.string.period_weeks, 8)
                VolumePeriod.WEEKS_12 -> stringResource(R.string.period_weeks, 12)
                VolumePeriod.YEAR -> stringResource(R.string.period_year)
            }
        },
        selected = selected,
        onSelect = onSelect,
    )
}

/** Objętość w Progresie (J1, J9, J10): ostatni pełny tydzień albo miesiąc dużą liczbą, pod nim słupki i okres. */
@Composable
fun VolumeSection(series: VolumeSeries, onPeriodSelected: (VolumePeriod) -> Unit) {
    val isMonthly = series.period.isMonthly
    AwareSection {
        if (series.hasTrend) {
            BigVolume(
                label = if (isMonthly) {
                    stringResource(R.string.volume_month, formatMonth(YearMonth.from(series.previous.start)).lowercase())
                } else {
                    stringResource(R.string.volume_last_week)
                },
                volumeKg = series.previous.volumeKg,
                detail = series.changePercent?.let {
                    val sign = if (it > 0) "+" else if (it < 0) "−" else ""
                    stringResource(R.string.volume_change, sign + formatNumber(abs(it), maxDecimals = 1))
                },
            )
            VolumeChart(series)
        } else {
            val count = series.current.workoutCount
            BigVolume(
                label = stringResource(if (isMonthly) R.string.volume_this_month else R.string.volume_this_week),
                volumeKg = series.current.volumeKg,
                detail = pluralStringResource(R.plurals.workout_count, count, count),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Icon(painterResource(R.drawable.ic_info), contentDescription = null, Modifier.size(20.dp), tint = muted)
                Text(
                    stringResource(if (isMonthly) R.string.volume_no_trend_months else R.string.volume_no_trend),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            }
        }
        PeriodToggle(VolumePeriod.entries, series.period, onPeriodSelected)
    }
}

@Composable
private fun BigVolume(label: String, volumeKg: Double, detail: String?) {
    Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
        MutedText(label)
        val style = MaterialTheme.typography.displayMedium
        // Liczba nie może złamać się w środku, więc przy dużym tekście się zmniejsza.
        Text(
            tonnesText(volumeKg),
            style = style,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
        )
        if (detail != null) {
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}
