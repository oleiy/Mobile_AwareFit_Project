package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.VolumePeriod
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.Stats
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

/** Objętość w Progresie (J1, J9, J10): kafelki z porównaniem i wykres. */
@Composable
fun VolumeCard(series: VolumeSeries, onPeriodSelected: (VolumePeriod) -> Unit) {
    val isMonthly = series.period.isMonthly
    val current = tonnesText(series.current.volumeKg) to
        stringResource(if (isMonthly) R.string.volume_this_month else R.string.volume_this_week)
    AwareCard {
        Text(
            stringResource(if (isMonthly) R.string.volume_monthly else R.string.volume_weekly),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        // Nad kafelkami, bo „Rok” zmienia także je, nie tylko wykres.
        PeriodToggle(VolumePeriod.entries, series.period, onPeriodSelected)
        if (series.hasTrend) {
            val change = series.changePercent
            val changeText = if (change == null) {
                stringResource(R.string.value_missing_word)
            } else {
                stringResource(R.string.volume_change, (if (change > 0) "+" else "") + formatNumber(change, maxDecimals = 1))
            }
            Stats(
                current,
                tonnesText(series.previous.volumeKg) to
                    if (isMonthly) formatMonth(YearMonth.from(series.previous.start)) else stringResource(R.string.volume_last_week),
                changeText to stringResource(R.string.volume_change_label),
            )
            VolumeChart(series)
        } else {
            Stats(current, formatNumber(series.current.workoutCount) to stringResource(R.string.calendar_workouts))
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
    }
}
