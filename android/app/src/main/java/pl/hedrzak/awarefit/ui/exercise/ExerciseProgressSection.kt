package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import kotlin.math.abs
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseProgress
import pl.hedrzak.awarefit.domain.calc.axisValues
import pl.hedrzak.awarefit.domain.calc.axisValuesBetween
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.ui.component.ProgressChart
import pl.hedrzak.awarefit.ui.component.ViewToggle
import pl.hedrzak.awarefit.ui.component.recordName
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.component.shortName
import pl.hedrzak.awarefit.ui.format.formatChartDate
import pl.hedrzak.awarefit.ui.format.formatDayMonth
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber

/** Postęp w ćwiczeniu (J14, D11): ostatni wynik, zmiana i wykres z przełącznikiem 1RM / ciężar / objętość. */
@Composable
fun ExerciseProgressSection(progress: List<ExerciseProgress>, logType: LogType) {
    SheetSection(stringResource(R.string.details_progress)) {
        ExerciseProgressContent(progress, logType, MaterialTheme.colorScheme.surfaceContainerLow)
    }
}

/** Wynik, zmiana i wykres, wspólny dla informacji o ćwiczeniu i zakładki Progres. */
@Composable
fun ExerciseProgressContent(
    progress: List<ExerciseProgress>,
    logType: LogType,
    /** Tło, na którym leży wykres. */
    background: Color,
) {
    var chosen by rememberSaveable { mutableStateOf(progress.first().type) }
    val shown = progress.find { it.type == chosen } ?: progress.first()
    if (progress.size > 1) {
        ViewToggle(progress.map { it.type to stringResource(it.type.shortName) }, shown.type, { chosen = it })
    }
    Summary(shown, logType)
    if (shown.hasTrend) Chart(shown, logType, background)
}

@Composable
private fun Summary(progress: ExerciseProgress, logType: LogType) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(recordName(progress.type, logType), style = MaterialTheme.typography.labelMedium, color = muted)
        Text(recordValueText(progress.type, progress.last.value, logType), style = MaterialTheme.typography.titleLarge)
        val text = if (progress.hasTrend) {
            stringResource(
                R.string.details_progress_change,
                signed(progress.change, recordValueText(progress.type, abs(progress.change), logType)),
                signed(progress.changePercent, formatNumber(abs(progress.changePercent), maxDecimals = 1)),
                formatDayMonth(progress.points.first().startedAt),
            )
        } else {
            stringResource(R.string.details_progress_one)
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = muted)
    }
}

@Composable
private fun Chart(progress: ExerciseProgress, logType: LogType, background: Color) {
    val values = progress.points.map { it.value }
    ProgressChart(
        values = values,
        labels = progress.points.map { formatChartDate(it.startedAt) },
        // Objętość liczy się od zera; pozostałe wyniki zmieniają się za mało, żeby było to na niej widać.
        axis = if (progress.type == RecordType.VOLUME) axisValues(values.max()) else axisValuesBetween(values.min(), values.max()),
        format = { chartValue(progress.type, it, logType) },
        description = pluralStringResource(
            R.plurals.chart_exercise_description,
            values.size,
            recordName(progress.type, logType),
            values.size,
            recordValueText(progress.type, progress.last.value, logType),
            recordValueText(progress.type, values.max(), logType),
        ),
        background = background,
    )
}

/** Sama liczba, bo jednostka jest w wyniku nad wykresem. */
private fun chartValue(type: RecordType, value: Double, logType: LogType): String = when {
    type == RecordType.TIME -> formatDuration(value.toLong())
    type == RecordType.DISTANCE && logType.isDistanceInKm -> formatNumber(value / 1000)
    else -> formatNumber(value, maxDecimals = 1)
}

private fun signed(change: Double, text: String) = when {
    change > 0 -> "+$text"
    change < 0 -> "−$text"
    else -> text
}
