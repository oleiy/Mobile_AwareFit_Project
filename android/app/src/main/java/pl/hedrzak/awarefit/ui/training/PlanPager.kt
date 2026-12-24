package pl.hedrzak.awarefit.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.planDurationMinutes
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.plan.PlanOptionsMenu
import pl.hedrzak.awarefit.ui.plan.Tag
import pl.hedrzak.awarefit.ui.plan.WeekdayTag
import pl.hedrzak.awarefit.ui.plan.shortTargetText

private const val SHOWN_EXERCISES = 3

/** Tyle kropek mieści się w wierszu także na wąskim ekranie. */
private const val MAX_DOTS = 12

/** Plany przewijane w poziomie. Zaczyna od planu na dziś, a po dodaniu nowego przechodzi do niego. */
@Composable
fun PlanPager(
    plans: List<PlanSummary>,
    today: Int,
    /** Plany, które już były na ekranie. */
    knownIds: List<Long>,
    onShown: (ids: List<Long>) -> Unit,
    /** Karta, na której zatrzymało się przewijanie. */
    onPlanShown: (planId: Long) -> Unit,
    onStart: (planId: Long) -> Unit,
    onEdit: (planId: Long) -> Unit,
    onDelete: (planId: Long) -> Unit,
) {
    val pager = rememberPagerState(plans.indexOfFirst { today in it.weekdays }.coerceAtLeast(0)) { plans.size }
    val ids = plans.map { it.id }
    LaunchedEffect(ids) {
        val added = ids.indexOfFirst { it !in knownIds }
        if (added >= 0) pager.scrollToPage(added)
        onShown(ids)
    }
    val shownId = ids.getOrNull(pager.settledPage)
    LaunchedEffect(shownId) { if (shownId != null) onPlanShown(shownId) }
    // Karty mają wspólną wysokość, żeby przyciski nie skakały przy przewijaniu.
    val density = LocalDensity.current
    var contentHeight by remember(plans, density) { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            pager,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = plans.size,
            verticalAlignment = Alignment.Top,
            key = { ids.getOrElse(it) { index -> -index } },
        ) { page ->
            // Podczas usuwania planu strona może jeszcze chwilę istnieć.
            plans.getOrNull(page)?.let { plan ->
                TrainingPlanCard(
                    plan = plan,
                    isToday = today in plan.weekdays,
                    onStart = { onStart(plan.id) },
                    onEdit = { onEdit(plan.id) },
                    onDelete = { onDelete(plan.id) },
                    contentModifier = Modifier
                        .heightIn(min = with(density) { contentHeight.toDp() })
                        .onSizeChanged { contentHeight = maxOf(contentHeight, it.height) },
                )
            }
        }
        if (plans.size > 1) PageIndicator(pager, plans.size)
    }
}

@Composable
private fun PageIndicator(pager: PagerState, count: Int) {
    val colors = MaterialTheme.colorScheme
    val text = stringResource(R.string.training_page, pager.currentPage + 1, count)
    if (count > MAX_DOTS) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        return
    }
    Row(
        Modifier.clearAndSetSemantics { contentDescription = text },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(count) { page ->
            val isCurrent = page == pager.currentPage
            Box(
                Modifier
                    .size(width = if (isCurrent) 24.dp else 8.dp, height = 8.dp)
                    .background(if (isCurrent) colors.primary else colors.outline, CircleShape),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingPlanCard(
    plan: PlanSummary,
    isToday: Boolean,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    contentModifier: Modifier,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    AwareCard {
        Column(contentModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (plan.weekdays.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            WeekdayTag(plan.weekdays)
                            if (isToday) Tag(stringResource(R.string.training_today))
                        }
                    }
                    Column {
                        Text(
                            plan.name,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (plan.groupNames.isNotEmpty()) {
                            Text(
                                plan.groupNames.joinToString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                PlanOptionsMenu(plan, onEdit, onDelete, Modifier.offset(x = 12.dp, y = (-12).dp))
            }
            Exercises(plan)
            if (plan.exercises.isEmpty()) {
                Text(
                    stringResource(R.string.training_plan_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            } else {
                Text(summaryText(plan), style = MaterialTheme.typography.bodySmall, color = muted)
            }
        }
        // Plan bez ćwiczeń nie ma czego zaczynać, więc przycisk prowadzi do ich dodania.
        if (plan.exercises.isEmpty()) {
            AwareButton(onEdit, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.training_add_exercises))
            }
        } else {
            AwareButton(onStart, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_play, stringResource(R.string.training_start))
            }
        }
    }
}

@Composable
private fun Exercises(plan: PlanSummary) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    plan.exercises.take(SHOWN_EXERCISES).forEach { exercise ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    shortTargetText(exercise.sets, exercise.logType),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    val hiddenCount = plan.exercises.size - SHOWN_EXERCISES
    if (hiddenCount > 0) {
        Text(
            stringResource(R.string.training_more, hiddenCount),
            style = MaterialTheme.typography.bodySmall,
            color = muted,
        )
    }
}

/** „6 ćwiczeń · 20 serii · ok. 60 min”. */
@Composable
private fun summaryText(plan: PlanSummary): String {
    val minutes = planDurationMinutes(plan.exercises)
    return listOfNotNull(
        pluralStringResource(R.plurals.exercises_count, plan.exerciseCount, plan.exerciseCount),
        pluralStringResource(R.plurals.set_count, plan.setCount, plan.setCount),
        if (minutes == 0) null else stringResource(R.string.training_minutes, minutes),
    ).joinToString(" · ")
}
