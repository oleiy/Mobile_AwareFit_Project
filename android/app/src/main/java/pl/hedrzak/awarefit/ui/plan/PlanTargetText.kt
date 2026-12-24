package pl.hedrzak.awarefit.ui.plan

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.planTarget
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber

/** „3 serie · 8–10 powt. · RIR 2”; brakujące cele są pomijane. */
@Composable
fun planTargetText(exercise: PlanExercise): String {
    val target = planTarget(exercise.sets)
    val count = exercise.sets.size
    return listOfNotNull(
        pluralStringResource(R.plurals.set_count, count, count),
        target.distanceM?.let { distanceText(it, exercise.logType) },
        target.durationSeconds?.let { range -> rangeText(range) { formatDuration(it.toLong()) } },
        target.reps?.let { stringResource(R.string.plan_reps_range, rangeText(it)) },
        target.rir?.let { stringResource(R.string.plan_rir, rangeText(it)) },
    ).joinToString(" · ")
}

/** „4 × 6–8”; bez powtórzeń czas albo dystans, a bez celu sama liczba serii. */
@Composable
fun shortTargetText(sets: List<PlanSet>, logType: LogType, count: Int = sets.size): String {
    val target = planTarget(sets)
    val value = target.reps?.let { rangeText(it) }
        ?: target.durationSeconds?.let { range -> rangeText(range) { formatDuration(it.toLong()) } }
        ?: target.distanceM?.let { distanceText(it, logType) }
    return when {
        count == 0 -> stringResource(R.string.plan_no_sets)
        value == null -> pluralStringResource(R.plurals.set_count, count, count)
        else -> stringResource(R.string.plan_sets_times, count, value)
    }
}

@Composable
private fun distanceText(range: IntRange, logType: LogType): String {
    val isInKm = logType.isDistanceInKm
    val text = rangeText(range) { if (isInKm) formatNumber(it / 1000.0, maxDecimals = 3) else formatNumber(it) }
    return stringResource(if (isInKm) R.string.value_km else R.string.value_m, text)
}

@Composable
private fun rangeText(range: IntRange, format: (Int) -> String = Int::toString): String =
    if (range.first == range.last) {
        format(range.first)
    } else {
        stringResource(R.string.plan_range, format(range.first), format(range.last))
    }
