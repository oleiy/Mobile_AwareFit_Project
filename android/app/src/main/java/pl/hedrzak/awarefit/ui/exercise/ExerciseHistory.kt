package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseHistoryMonth
import pl.hedrzak.awarefit.domain.calc.ExercisePerformance
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.MonthHeader
import pl.hedrzak.awarefit.ui.component.NoteText
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.previousText
import pl.hedrzak.awarefit.ui.component.setsAndTotalText
import pl.hedrzak.awarefit.ui.format.daysSince
import pl.hedrzak.awarefit.ui.format.formatShortDate
import pl.hedrzak.awarefit.ui.plan.Tag

/** Od tylu dni odstęp podajemy w tygodniach. */
private const val WEEKS_FROM_DAYS = 14

/** Poprzednie wykonania ćwiczenia, od najnowszego (D13). */
@Composable
fun ExerciseHistory(months: List<ExerciseHistoryMonth>, modifier: Modifier = Modifier) {
    if (months.isEmpty()) {
        // Od góry: w słowniku arkusz otwiera się do połowy, więc środek jego wysokości jest poza ekranem.
        Box(modifier) {
            EmptyState(
                icon = R.drawable.ic_nav_history,
                title = stringResource(R.string.details_history_empty_title),
                body = stringResource(R.string.details_history_empty_body),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                isScrollable = false,
            )
        }
        return
    }
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        months.forEach { month ->
            item(key = month.month.toString()) {
                val count = month.workoutCount
                MonthHeader(month.month, pluralStringResource(R.plurals.workout_count, count, count))
            }
            items(month.performances, key = { it.exercise.id }) { Performance(it) }
        }
    }
}

@Composable
private fun Performance(item: ExercisePerformance) {
    val exercise = item.exercise
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(Modifier.padding(bottom = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatShortDate(item.startedAt),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(agoText(item.startedAt), style = MaterialTheme.typography.bodySmall, color = muted)
            Tag(item.workoutTitle)
        }
        exercise.note?.let { NoteText(it) }
        SetTable(exercise, records = item.records)
        Column {
            Text(
                setsAndTotalText(exercise.sets.size, item.total, exercise.logType),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
            if (exercise.sets.size > 1) {
                Text(
                    stringResource(R.string.details_best_set, previousText(exercise.logType, item.bestSet)),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                )
            }
        }
    }
}

/** „dziś”, „wczoraj”, „5 dni temu”, „3 tyg. temu”. */
@Composable
private fun agoText(time: Long): String {
    val days = daysSince(time, LocalDate.now())
    return when {
        days <= 0 -> stringResource(R.string.ago_today)
        days == 1 -> stringResource(R.string.ago_yesterday)
        days < WEEKS_FROM_DAYS -> stringResource(R.string.ago_days, days)
        else -> stringResource(R.string.ago_weeks, days / 7)
    }
}
