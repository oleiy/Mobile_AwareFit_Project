package pl.hedrzak.awarefit.ui.training

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.PageIndicator
import pl.hedrzak.awarefit.ui.component.PlanHeader
import pl.hedrzak.awarefit.ui.component.PlanSurface
import pl.hedrzak.awarefit.ui.component.PlanText
import pl.hedrzak.awarefit.ui.component.animateHeight
import pl.hedrzak.awarefit.ui.component.named
import pl.hedrzak.awarefit.ui.component.overlap
import pl.hedrzak.awarefit.ui.plan.PlanOptionsMenu
import pl.hedrzak.awarefit.ui.plan.planDetails
import pl.hedrzak.awarefit.ui.plan.shortTargetText

private val WIDE_MIN_WIDTH = 600.dp

private const val SHOWN_EXERCISES = 4

/** Tyle kropek mieści się w wierszu także na wąskim ekranie. */
private const val MAX_DOTS = 12

/** Plany przewijane w poziomie. Zaczyna od planu na dziś, a po dodaniu nowego przechodzi do niego. */
@Composable
fun PlanPager(
    plans: List<PlanSummary>,
    /** Wszystkie partie, do zaznaczania na sylwetce. */
    groups: List<MuscleGroup>,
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
    var expandedId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(shownId) {
        if (shownId != null) onPlanShown(shownId)
        // Rozwinięta karta wystawałaby zza krawędzi ekranu daleko poniżej krótszej sąsiedniej.
        if (expandedId != shownId) expandedId = null
    }
    // Na telefonie zza krawędzi wystaje następna karta. Na tablecie treść kończy się przed krawędzią, więc wyglądałoby to na błąd.
    val isWide = LocalWindowInfo.current.containerDpSize.width >= WIDE_MIN_WIDTH
    val heights = remember { mutableStateMapOf<Long, Int>() }
    // W trakcie przewijania wyższa karta sięga jeszcze poniżej swojego miejsca, więc leży nad resztą zakładki.
    // Potem już nie: niewidoczny dół przewijanego obszaru zasłaniałby przyciski pod krótszą kartą.
    Column(
        Modifier.zIndex(if (pager.isScrollInProgress) 1f else 0f),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            pager,
            Modifier.pageHeight(pager) { page -> ids.getOrNull(page)?.let(heights::get) },
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = if (isWide) 16.dp else 12.dp,
            beyondViewportPageCount = plans.size,
            verticalAlignment = Alignment.Top,
            key = { ids.getOrElse(it) { index -> -index } },
        ) { page ->
            // Podczas usuwania planu strona może jeszcze chwilę istnieć.
            plans.getOrNull(page)?.let { plan ->
                val isExpanded = plan.id == expandedId
                TrainingPlanCard(
                    plan = plan,
                    groups = groups.named(plan.groupNames),
                    isToday = today in plan.weekdays,
                    onStart = { onStart(plan.id) },
                    onEdit = { onEdit(plan.id) },
                    onDelete = { onDelete(plan.id) },
                    isExpanded = isExpanded,
                    onExpandToggle = { expandedId = if (isExpanded) null else plan.id },
                    modifier = Modifier.onSizeChanged { heights[plan.id] = it.height },
                )
            }
        }
        if (plans.size > 1) PlanIndicator(pager, plans.size)
    }
}

/**
 * Miejsce na jedną kartę: tak wysokie jak ona, a podczas przewijania płynnie przechodzi do wysokości następnej.
 * Bez tego pod krótkim planem zostawałaby pustka na najdłuższy.
 */
private fun Modifier.pageHeight(pager: PagerState, heightOf: (page: Int) -> Int?): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val position = (pager.currentPage + pager.currentPageOffsetFraction).coerceAtLeast(0f)
    val page = position.toInt()
    val height = heightOf(page) ?: placeable.height
    layout(placeable.width, lerp(height, heightOf(page + 1) ?: height, position - page)) { placeable.place(0, 0) }
}

@Composable
private fun PlanIndicator(pager: PagerState, count: Int) {
    val text = stringResource(R.string.training_page, pager.currentPage + 1, count)
    if (count > MAX_DOTS) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        PageIndicator(pager.currentPage, count, text)
    }
}

@Composable
private fun TrainingPlanCard(
    plan: PlanSummary,
    groups: List<MuscleGroup>,
    isToday: Boolean,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    modifier: Modifier,
) {
    PlanSurface(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PlanHeader(
                name = plan.name,
                groups = groups,
                details = planDetails(plan),
                action = { PlanOptionsMenu(plan, onEdit, onDelete, Modifier.offset(x = 12.dp, y = (-12).dp)) },
            ) { if (isToday || plan.weekdays.isNotEmpty()) PlanDays(plan.weekdays, isToday) }
            if (plan.exercises.isEmpty()) {
                PlanText(stringResource(R.string.training_plan_empty))
            } else {
                Exercises(plan, isExpanded, onExpandToggle)
            }
        }
        // Plan bez ćwiczeń nie ma czego zaczynać, więc przycisk prowadzi do ich dodania.
        if (plan.exercises.isEmpty()) {
            AwareButton(onEdit, Modifier.overlap().fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.training_add_exercises))
            }
        } else {
            AwareButton(onStart, Modifier.overlap().fillMaxWidth()) {
                IconLabel(R.drawable.ic_play, stringResource(R.string.training_start))
            }
        }
    }
}

/** „Dziś, poniedziałek”, a przy kilku dniach skróty; czytnik zawsze dostaje pełne nazwy. */
@Composable
private fun PlanDays(weekdays: List<Int>, isToday: Boolean) {
    val names = stringArrayResource(R.array.weekdays)
    val shortNames = stringArrayResource(R.array.weekdays_short)
    val today = stringResource(R.string.training_today)
    val fullText = weekdays.joinToString { names[it - 1] }
    val text = if (weekdays.size == 1) fullText else weekdays.joinToString { shortNames[it - 1] }
    PlanText(
        when {
            !isToday -> text
            weekdays.size == 1 -> "$today, ${text.lowercase()}"
            else -> "$today ($text)"
        },
        Modifier.clearAndSetSemantics { contentDescription = if (isToday) "$today, $fullText" else fullText },
    )
}

/** Pierwsze ćwiczenia planu, a po dotknięciu „+ 4 więcej” wszystkie. */
@Composable
private fun Exercises(plan: PlanSummary, isExpanded: Boolean, onExpandToggle: () -> Unit) {
    val hiddenCount = plan.exercises.size - SHOWN_EXERCISES
    val shown = if (isExpanded) plan.exercises else plan.exercises.take(SHOWN_EXERCISES)
    Column {
        Column(Modifier.animateHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            shown.forEach { exercise ->
                Row(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (LocalDensity.current.fontScale >= 1.3f) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        shortTargetText(exercise.sets, exercise.logType),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (hiddenCount > 0) {
            ExpandRow(
                if (isExpanded) stringResource(R.string.action_collapse) else stringResource(R.string.training_more, hiddenCount),
                isExpanded,
                onExpandToggle,
            )
        }
    }
}

@Composable
private fun ExpandRow(text: String, isExpanded: Boolean, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            // Sam tekst: 12 dp od ćwiczeń i 16 dp do przycisku.
            .overlap(top = 2.dp, bottom = 14.dp)
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
        Icon(
            painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = color,
        )
    }
}
