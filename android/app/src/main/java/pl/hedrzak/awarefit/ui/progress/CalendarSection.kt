package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.CalendarMonth
import pl.hedrzak.awarefit.domain.calc.leadingBlanks
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.alignTextToEnd
import pl.hedrzak.awarefit.ui.component.overlap
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.format.formatMonth
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Kalendarz miesiąca i passa tygodni (J3). Dotknąć można tylko dni z treningiem. */
@Composable
fun CalendarSection(
    data: CalendarMonth,
    weeklyGoal: Int,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onSummaryClick: (YearMonth) -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AwareSection(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatMonth(data.month),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                IconButton(onClick = { onMonthChange(data.month.minusMonths(1)) }) {
                    Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.calendar_previous))
                }
                // Ikona stoi równo z tekstem, a cel dotyku wchodzi na margines.
                IconButton({ onMonthChange(data.month.plusMonths(1)) }, Modifier.offset(x = 12.dp), enabled = data.hasNext) {
                    Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.calendar_next))
                }
            }
        },
    ) {
        MutedText(
            listOfNotNull(
                pluralStringResource(R.plurals.workout_count, data.workoutCount, data.workoutCount),
                if (data.streakWeeks > 0) pluralStringResource(R.plurals.streak_weeks, data.streakWeeks, data.streakWeeks) else null,
                if (data.thisWeek < weeklyGoal) {
                    stringResource(R.string.start_week_progress, data.thisWeek, weeklyGoal)
                } else {
                    stringResource(R.string.start_week_goal_reached)
                },
            ).joinToString(),
        )
        Column {
            val names = stringArrayResource(R.array.weekdays_short)
            Row(Modifier.clearAndSetSemantics {}) {
                names.forEach {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = muted, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
                }
            }
            val first = data.month.atDay(1)
            val cells: List<LocalDate?> =
                List(leadingBlanks(first)) { null } + (1..data.month.lengthOfMonth()).map { data.month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row {
                    week.forEach { date ->
                        if (date == null) Spacer(Modifier.weight(1f)) else Day(date, data, onDayClick, Modifier.weight(1f))
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Legend(MaterialTheme.colorScheme.primaryContainer, 12, stringResource(R.string.calendar_legend_workout))
            Legend(AwareColors.record, 6, stringResource(R.string.calendar_legend_record))
        }
        if (data.workoutCount > 0) {
            TextButton(
                { onSummaryClick(data.month) },
                Modifier.align(Alignment.End).alignTextToEnd().overlap(top = 6.dp, bottom = 14.dp),
            ) {
                Text(stringResource(R.string.month_title))
            }
        }
    }
}

@Composable
private fun Day(date: LocalDate, data: CalendarMonth, onClick: (LocalDate) -> Unit, modifier: Modifier) {
    val isTrained = date in data.trained
    val isRecord = date in data.records
    val colors = MaterialTheme.colorScheme
    val description = listOfNotNull(
        formatLongDate(date),
        if (date == data.today) stringResource(R.string.calendar_today) else null,
        if (isTrained) stringResource(R.string.calendar_day_trained) else null,
        if (isRecord) stringResource(R.string.calendar_day_record) else null,
    ).joinToString()
    val openLabel = stringResource(R.string.calendar_day_open)
    Column(
        modifier
            .heightIn(min = 48.dp)
            // Dzień bez treningu nie jest przyciskiem „wyłączonym”, tylko zwykłą datą.
            .then(if (isTrained) Modifier.clickable(onClickLabel = openLabel, role = Role.Button) { onClick(date) } else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .sizeIn(minWidth = 32.dp, minHeight = 32.dp)
                .clip(CircleShape)
                .background(if (isTrained) colors.primaryContainer else Color.Transparent)
                .then(if (date == data.today) Modifier.border(BorderStroke(2.dp, colors.primary), CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isTrained -> colors.onPrimaryContainer
                    date.isAfter(data.today) -> colors.onSurfaceVariant
                    else -> colors.onSurface
                },
                maxLines = 1,
                modifier = Modifier.padding(4.dp).clearAndSetSemantics {},
            )
        }
        Box(Modifier.padding(top = 2.dp).size(6.dp).background(if (isRecord) AwareColors.record else Color.Transparent, CircleShape))
    }
}

@Composable
private fun Legend(color: Color, size: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(size.dp).background(color, CircleShape))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
