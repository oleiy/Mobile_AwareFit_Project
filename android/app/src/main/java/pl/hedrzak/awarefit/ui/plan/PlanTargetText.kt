package pl.hedrzak.awarefit.ui.plan

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.planTarget
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber

/** „3 serie · 8–10 powt. · RIR 2”; brakujące cele są pomijane. */
@Composable
fun planTargetText(exercise: PlanExercise): String {
    val target = planTarget(exercise.sets)
    val count = exercise.sets.size
    val isInKm = exercise.logType.isDistanceInKm
    return listOfNotNull(
        pluralStringResource(R.plurals.set_count, count, count),
        target.distanceM?.let { range ->
            val text = rangeText(range) { if (isInKm) formatNumber(it / 1000.0, maxDecimals = 3) else formatNumber(it) }
            stringResource(if (isInKm) R.string.value_km else R.string.value_m, text)
        },
        target.durationSeconds?.let { range -> rangeText(range) { formatDuration(it.toLong()) } },
        target.reps?.let { stringResource(R.string.plan_reps_range, rangeText(it)) },
        target.rir?.let { stringResource(R.string.plan_rir, rangeText(it)) },
    ).joinToString(" · ")
}

@Composable
private fun rangeText(range: IntRange, format: (Int) -> String = Int::toString): String =
    if (range.first == range.last) {
        format(range.first)
    } else {
        stringResource(R.string.plan_range, format(range.first), format(range.last))
    }
