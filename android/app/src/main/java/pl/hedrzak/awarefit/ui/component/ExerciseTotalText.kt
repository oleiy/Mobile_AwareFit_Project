package pl.hedrzak.awarefit.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseTotal
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber

/** „4 serie · 3 200 kg”; w trybach bez kilogramów powtórzenia, czas albo dystans. */
@Composable
fun setsAndTotalText(setCount: Int, total: ExerciseTotal, logType: LogType): String = stringResource(
    R.string.session_sets_and_total,
    pluralStringResource(R.plurals.set_count, setCount, setCount),
    when (total) {
        is ExerciseTotal.Volume -> stringResource(R.string.value_kg, formatNumber(total.kg, maxDecimals = 0))
        is ExerciseTotal.Reps -> pluralStringResource(R.plurals.rep_count, total.count, formatNumber(total.count))
        is ExerciseTotal.Time -> formatDuration(total.seconds)
        is ExerciseTotal.Distance -> if (logType.isDistanceInKm) {
            stringResource(R.string.value_km, formatNumber(total.meters / 1000.0))
        } else {
            stringResource(R.string.value_m, formatNumber(total.meters.toDouble(), maxDecimals = 0))
        }
    },
)
