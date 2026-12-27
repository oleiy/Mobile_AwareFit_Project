package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.abs
import kotlin.math.roundToInt
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.MonthComparison
import pl.hedrzak.awarefit.domain.calc.MonthProgress
import pl.hedrzak.awarefit.domain.calc.MonthSummary
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.TrainedGroup
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.GroupNamesText
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.PlanSurface
import pl.hedrzak.awarefit.ui.component.RecordTypeBadge
import pl.hedrzak.awarefit.ui.component.StatItem
import pl.hedrzak.awarefit.ui.component.StatPanel
import pl.hedrzak.awarefit.ui.component.balanceSetsText
import pl.hedrzak.awarefit.ui.component.recordGainText
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.component.shortName
import pl.hedrzak.awarefit.ui.component.tonnesText
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatMonth
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Miesiąc w liczbach, otwierany z kalendarza w Progresie. */
@Composable
fun MonthSummaryScreen(
    onBack: () -> Unit,
    viewModel: MonthSummaryViewModel = viewModel(factory = MonthSummaryViewModel.Factory),
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    AwareScaffold(
        topBar = { AwareTopBar(stringResource(R.string.summary_title), navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        val month = summary ?: return@AwareScaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeaderCard(month)
            // Treningi mogły zniknąć, zanim ekran się odświeżył.
            if (month.workoutCount == 0) return@Column
            val sets = StatItem(formatNumber(month.setCount), stringResource(R.string.summary_sets))
            val time = StatItem(formatDuration(month.durationSeconds), stringResource(R.string.history_time))
            if (month.volumeKg > 0) {
                StatPanel(StatItem(tonnesText(month.volumeKg), stringResource(R.string.session_volume)), listOf(time, sets))
            } else {
                StatPanel(sets, listOf(time))
            }
            month.bestRecord?.let { BestRecord(it, month.recordCount) }
            month.topGroup?.let { TopGroup(it) }
            month.bestProgress?.let { BestProgress(it) }
            Comparison(month)
        }
    }
}

@Composable
private fun HeaderCard(summary: MonthSummary) {
    PlanSurface {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Text(formatMonth(summary.month), style = MaterialTheme.typography.headlineMedium)
            MutedText(
                listOfNotNull(
                    pluralStringResource(R.plurals.workout_count, summary.workoutCount, summary.workoutCount),
                    if (summary.goalWeeks == 0) {
                        null
                    } else {
                        pluralStringResource(R.plurals.month_goal_weeks, summary.goalWeeks, summary.goalWeeks)
                    },
                ).joinToString(),
            )
        }
    }
}

/** Linia, podpis i treść; czytnik czyta całość naraz. */
@Composable
private fun LabeledSection(label: String, content: @Composable () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    AwareSection {
        Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MutedText(label)
            content()
        }
    }
}

@Composable
private fun BestRecord(record: PersonalRecord, count: Int) {
    LabeledSection(stringResource(R.string.month_record)) {
        NameValueRow(name = { Text(record.exerciseName, it, style = MaterialTheme.typography.titleMedium) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_trophy), contentDescription = null, Modifier.size(20.dp), AwareColors.record)
                Text(
                    recordValueText(record.type, record.value, record.logType),
                    style = MaterialTheme.typography.titleMedium,
                    color = AwareColors.record,
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            RecordTypeBadge(record.type)
            MutedText(listOf(recordGainText(record), pluralStringResource(R.plurals.month_records, count, count)).joinToString())
        }
    }
}

@Composable
private fun TopGroup(item: TrainedGroup) {
    LabeledSection(stringResource(R.string.month_group)) {
        NameValueRow(name = { GroupNamesText(listOf(item.group.name), it) }) {
            Text(
                stringResource(R.string.balance_share, (item.share * 100).roundToInt(), balanceSetsText(item.sets)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun BestProgress(item: MonthProgress) {
    LabeledSection(stringResource(R.string.month_progress)) {
        NameValueRow(name = { Text(item.exerciseName, it, style = MaterialTheme.typography.titleMedium) }) {
            ChangeText(R.drawable.ic_arrow_up, stringResource(R.string.month_plus_percent, formatNumber(item.percent, 1)))
        }
        MutedText(
            stringResource(
                R.string.month_from_to,
                stringResource(item.type.shortName),
                recordValueText(item.type, item.before, item.logType),
                recordValueText(item.type, item.now, item.logType),
            ),
        )
    }
}

@Composable
private fun Comparison(summary: MonthSummary) {
    val comparison = summary.comparison
    LabeledSection(stringResource(R.string.month_comparison)) {
        if (comparison == null) {
            Text(stringResource(R.string.month_no_comparison), style = MaterialTheme.typography.bodyMedium)
        } else {
            WorkoutDifference(comparison)
            comparison.volumePercent?.let { VolumeDifference(it) }
            MutedText(
                stringResource(
                    if (summary.isCurrent) R.string.month_compared_days else R.string.month_compared,
                    formatMonth(comparison.month),
                ),
            )
        }
    }
}

@Composable
private fun WorkoutDifference(comparison: MonthComparison) {
    val difference = comparison.workoutDifference
    if (difference == 0) {
        ChangeText(null, stringResource(R.string.month_same_workouts))
    } else {
        val text = if (difference > 0) R.plurals.month_more_workouts else R.plurals.month_fewer_workouts
        ChangeText(arrow(difference > 0), pluralStringResource(text, abs(difference), abs(difference)))
    }
}

@Composable
private fun VolumeDifference(percent: Double) {
    val rounded = percent.roundToInt()
    if (rounded == 0) {
        ChangeText(null, stringResource(R.string.month_same_volume))
    } else {
        val text = if (rounded > 0) R.string.month_more_volume else R.string.month_less_volume
        ChangeText(arrow(rounded > 0), stringResource(text, abs(rounded)))
    }
}

private fun arrow(isUp: Boolean) = if (isUp) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down

/** Strzałka bez zieleni i czerwieni: mniej treningów nie musi być błędem. */
@Composable
private fun ChangeText(icon: Int?, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
