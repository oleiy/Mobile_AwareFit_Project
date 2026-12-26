package pl.hedrzak.awarefit.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.CalendarDay
import pl.hedrzak.awarefit.domain.calc.DayState
import pl.hedrzak.awarefit.domain.calc.LatestWeight
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.MuscleMap
import pl.hedrzak.awarefit.ui.component.ScrolledEffect
import pl.hedrzak.awarefit.ui.component.TabContentTop
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.measurement.metricChangeText
import pl.hedrzak.awarefit.ui.measurement.metricText
import pl.hedrzak.awarefit.ui.session.WorkoutStartViewModel
import pl.hedrzak.awarefit.ui.session.WorkoutStarter
import pl.hedrzak.awarefit.ui.theme.AwareColors

private const val DAYS_VISIBLE = 7

/** Tyle partii bez serii wymieniamy z nazwy. */
private const val NAMED_GROUPS = 3

/** Margines treści w [AwareCard]. */
private val CARD_PADDING = 16.dp

/** Zakładka Start (B1, B4): plan na dziś albo trwający trening, passa, waga i mapa mięśni. */
@Composable
fun StartScreen(
    onAddMeasurementClick: () -> Unit,
    onMeasurementsClick: () -> Unit,
    onPlanClick: (planId: Long) -> Unit,
    onWorkoutClick: (workoutId: Long) -> Unit,
    onOpenSession: () -> Unit,
    onBalanceClick: () -> Unit,
    /** Kalendarz w zakładce Progres. */
    onCalendarClick: () -> Unit,
    onScrolledChange: (Boolean) -> Unit,
    snackbar: SnackbarHostState,
    /** Wspólny z [StartTopBar]. */
    viewModel: StartViewModel,
    starter: WorkoutStartViewModel = viewModel(factory = WorkoutStartViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutStarter(starter, onOpenSession, snackbar)
    val scrollState = rememberScrollState()
    ScrolledEffect(onScrolledChange) { scrollState.value > 0 }
    if (state.isLoading) return
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(start = 16.dp, end = 16.dp, top = TabContentTop, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WeekStrip(state, onCalendarClick)
        val plan = state.shownPlan
        val ongoing = state.ongoing
        when {
            ongoing != null -> OngoingCard(ongoing, onOpenSession)
            plan == null -> NoPlanCard(starter::onEmptyWorkoutClick)
            state.doneWorkoutId != null -> DonePlanCard(plan, state, onWorkoutClick, starter::onEmptyWorkoutClick)
            else -> PlanCard(
                plan = plan,
                state = state,
                onStart = { starter.onPlanClick(plan.id) },
                onAddExercises = { onPlanClick(plan.id) },
                onEmptyWorkoutClick = starter::onEmptyWorkoutClick,
            )
        }
        WeightCard(state.weight, onAddMeasurementClick, onMeasurementsClick)
        MuscleMapCard(state, onBalanceClick)
    }
}

/** Tygodnie z rzędu i pod nimi ostatnie dni, z odstępami jak w karcie, ale bez niej, prosto na tle. Stan dnia widać po kształcie i ikonie, nie samym kolorze. */
@Composable
private fun WeekStrip(state: StartUiState, onCalendarClick: () -> Unit) = Column(Modifier.padding(bottom = 12.dp)) {
    val streak = pluralStringResource(R.plurals.streak_weeks, state.streakWeeks, state.streakWeeks)
    val week = if (state.thisWeek < state.weeklyGoal) {
        stringResource(R.string.start_week_progress, state.thisWeek, state.weeklyGoal)
    } else {
        stringResource(R.string.start_week_goal_reached)
    }
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = stringResource(R.string.start_open_calendar), role = Role.Button, onClick = onCalendarClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_fire), contentDescription = null, Modifier.size(20.dp), tint = colors.primary)
        // Na wąskim telefonie i przy dużym tekście cel przechodzi w całości do drugiej linii.
        FlowRow(
            Modifier.weight(1f).semantics { heading() },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(streak, style = MaterialTheme.typography.titleSmall)
            Text(week, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
    }
    DayStrip(state.days)
}

/** Siedem dni z dzisiejszym na środku; przewija się w obie strony i zatrzymuje na całych dniach. */
@Composable
private fun DayStrip(days: List<CalendarDay>) {
    val names = stringArrayResource(R.array.weekdays_short)
    val fullNames = stringArrayResource(R.array.weekdays)
    val today = days.first { it.isToday }.date
    // Celowo bez zapamiętywania: po powrocie na Start na środku znowu jest dzisiejszy dzień.
    val listState = remember(today) { LazyListState(days.indexOfFirst { it.isToday } - DAYS_VISIBLE / 2) }
    BoxWithConstraints {
        // W górę do całego piksela, bo inaczej zostaje skrawek ósmego dnia.
        val dayWidth = with(LocalDensity.current) { ceil(maxWidth.toPx() / DAYS_VISIBLE).toDp() }
        // Tylko całe dni: brzeg sąsiedniego kółka wyglądał jak błąd (decyzja autora).
        LazyRow(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Start),
        ) {
            items(days, key = { it.date.toEpochDay() }) { day ->
                val weekday = day.date.dayOfWeek.value - 1
                DayDot(day, names[weekday], fullNames[weekday], Modifier.width(dayWidth))
            }
        }
    }
}

@Composable
private fun DayDot(day: CalendarDay, name: String, fullName: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val state = stringResource(
        when (day.state) {
            DayState.TRAINED -> R.string.day_trained
            DayState.MISSED -> R.string.day_missed
            DayState.TODAY -> R.string.day_today
            DayState.UPCOMING -> R.string.day_upcoming
        },
    )
    val description = listOfNotNull(
        fullName,
        // Pasek sięga sąsiedniego miesiąca, więc sam numer dnia nie wystarcza.
        formatLongDate(day.date),
        if (day.isToday && day.state == DayState.TRAINED) stringResource(R.string.day_today) else null,
        state,
    ).joinToString()
    Column(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1)
        val isTrained = day.state == DayState.TRAINED
        val outline = if (day.isToday) colors.primary else if (day.state == DayState.MISSED) colors.outline else null
        Box(
            Modifier
                .sizeIn(minWidth = 32.dp, minHeight = 32.dp)
                .clip(CircleShape)
                .background(if (isTrained) colors.primaryContainer else Color.Transparent)
                .then(if (outline == null) Modifier else Modifier.border(if (day.isToday) 2.dp else 1.dp, outline, CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            if (isTrained) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(20.dp), tint = colors.onPrimaryContainer)
            } else {
                Text(
                    day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (day.state == DayState.UPCOMING) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(4.dp),
                )
            }
        }
    }
}

/** Co było ćwiczone w ostatnich 7 dniach; strzałka prowadzi do pełnego balansu partii. */
@Composable
private fun MuscleMapCard(state: StartUiState, onBalanceClick: () -> Unit) {
    AwareCard(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(top = 8.dp, bottom = 12.dp)) {
                    Text(
                        stringResource(R.string.muscle_map_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    SecondaryText(stringResource(R.string.progress_last_week))
                }
                CardArrow(stringResource(R.string.muscle_map_open), onBalanceClick)
            }
        },
    ) {
        MuscleMap(state.balance)
        val waiting = state.balance.skipped.map { it.group.name }
        SecondaryText(
            when {
                !state.hasWorkouts -> stringResource(R.string.muscle_map_empty)
                waiting.isEmpty() -> stringResource(R.string.muscle_map_all)
                waiting.size <= NAMED_GROUPS -> stringResource(R.string.muscle_map_waiting, waiting.joinToString())
                else -> stringResource(
                    R.string.muscle_map_waiting_more,
                    waiting.take(NAMED_GROUPS).joinToString(),
                    waiting.size - NAMED_GROUPS,
                )
            },
        )
    }
}

/** Strzałka w nagłówku karty. Ikona stoi 16 dp od krawędzi, a cel dotyku wchodzi na margines. */
@Composable
private fun CardArrow(description: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.offset(x = 12.dp)) { Icon(painterResource(R.drawable.ic_chevron_right), description) }
}

/** Ostatnia waga ze zmianą. Dotknięcie karty prowadzi do historii pomiarów, a plus do nowego pomiaru. */
@Composable
private fun WeightCard(weight: LatestWeight?, onAddClick: () -> Unit, onHistoryClick: () -> Unit) {
    val openLabel = stringResource(if (weight == null) R.string.measurement_add else R.string.measurements_history)
    AwareCard(
        Modifier
            .clip(CardDefaults.outlinedShape)
            .clickable(onClickLabel = openLabel, role = Role.Button, onClick = if (weight == null) onAddClick else onHistoryClick),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_ruler), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(
                    if (weight == null) {
                        stringResource(R.string.start_weight_empty)
                    } else {
                        stringResource(R.string.start_weight, metricText(BodyMetric.WEIGHT, weight.weightKg))
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                SecondaryText(if (weight == null) stringResource(R.string.start_weight_empty_body) else weightDetails(weight))
            }
            FilledTonalIconButton(onAddClick) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.measurement_add))
            }
        }
    }
}

/** „12 gru 2026 · −0,6 kg od 28 lis 2026”. */
@Composable
private fun weightDetails(weight: LatestWeight): String {
    val date = formatDate(weight.measuredAt)
    val change = weight.change ?: return date
    val previousAt = weight.previousAt ?: return date
    val changeText = if (change == 0.0) {
        stringResource(R.string.measurement_no_change)
    } else {
        metricChangeText(BodyMetric.WEIGHT, change)
    }
    return stringResource(
        R.string.plan_joined,
        date,
        stringResource(R.string.start_weight_change, changeText, formatDate(previousAt)),
    )
}

/** „jutro”, „w środę”, a dla tego samego dnia tygodnia „za tydzień”. */
@Composable
private fun dayText(date: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, date)) {
    1L -> stringResource(R.string.start_tomorrow)
    7L -> stringResource(R.string.start_in_a_week)
    else -> stringArrayResource(R.array.start_on_weekday)[date.dayOfWeek.value - 1]
}

/** Plan na dziś, a w dzień wolny najbliższy następny. */
@Composable
private fun PlanCard(
    plan: PlanSummary,
    state: StartUiState,
    onStart: () -> Unit,
    onAddExercises: () -> Unit,
    onEmptyWorkoutClick: () -> Unit,
) {
    val next = state.next?.takeIf { state.plan == null }
    AwareCard(background = AwareColors.planGradient) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SecondaryText(
                if (next == null) {
                    stringResource(R.string.start_today_plan)
                } else {
                    stringResource(R.string.start_no_plan_next, dayText(next.date, state.today))
                },
            )
            Text(plan.name, style = MaterialTheme.typography.titleLarge)
            SecondaryText(
                listOfNotNull(
                    plan.systemId?.let { state.systemNames[it] },
                    if (plan.exerciseCount == 0) {
                        stringResource(R.string.plan_no_exercises)
                    } else {
                        pluralStringResource(R.plurals.exercises_count, plan.exerciseCount, plan.exerciseCount)
                    },
                ).joinToString(" · "),
            )
        }
        CardButtons {
            // Plan bez ćwiczeń nie ma czego zaczynać, tak samo jak w zakładce Trening.
            if (plan.exerciseCount == 0) {
                AwareButton(onAddExercises, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_add, stringResource(R.string.training_add_exercises))
                }
            } else {
                AwareButton(onStart, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_play, stringResource(if (next == null) R.string.training_start else R.string.start_next_today))
                }
            }
            EmptyWorkoutButton(onEmptyWorkoutClick)
        }
    }
}

/** Dopóki trening trwa, nic nie zachęca do zaczęcia następnego. */
@Composable
private fun OngoingCard(workout: OngoingWorkout, onOpenSession: () -> Unit) {
    AwareCard(background = AwareColors.planGradient) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SecondaryText(stringResource(if (workout.isPaused) R.string.start_session_paused else R.string.start_session))
            Text(
                workout.title?.ifBlank { null } ?: stringResource(R.string.start_empty_workout),
                style = MaterialTheme.typography.titleLarge,
            )
            SecondaryText(
                if (workout.exerciseCount == 0) {
                    stringResource(R.string.plan_no_exercises)
                } else {
                    stringResource(
                        R.string.plan_joined,
                        pluralStringResource(
                            R.plurals.session_progress,
                            workout.exerciseCount,
                            workout.completedCount,
                            workout.exerciseCount,
                        ),
                        pluralStringResource(R.plurals.set_count, workout.doneSetCount, workout.doneSetCount),
                    )
                },
            )
        }
        AwareButton(onOpenSession, Modifier.fillMaxWidth()) {
            IconLabel(R.drawable.ic_play, stringResource(R.string.session_return))
        }
    }
}

/** Trening z tego planu jest już dziś zapisany, więc nic tu nie zachęca do drugiego. */
@Composable
private fun DonePlanCard(
    plan: PlanSummary,
    state: StartUiState,
    onWorkoutClick: (Long) -> Unit,
    onEmptyWorkoutClick: () -> Unit,
) {
    AwareCard(background = AwareColors.planGradient) {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(20.dp), tint = AwareColors.success)
                SecondaryText(stringResource(R.string.start_plan_done))
            }
            Text(plan.name, style = MaterialTheme.typography.titleLarge)
            state.next?.let {
                SecondaryText(stringResource(R.string.start_next_plan, it.plan.name, dayText(it.date, state.today)))
            }
        }
        CardButtons {
            state.doneWorkoutId?.let { id ->
                FilledTonalButton({ onWorkoutClick(id) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.start_open_workout))
                }
            }
            EmptyWorkoutButton(onEmptyWorkoutClick)
        }
    }
}

@Composable
private fun CardButtons(content: @Composable ColumnScope.() -> Unit) {
    // Zwykły przycisk ma po 4 dp pola dotyku nad i pod sobą; przy dużym tekście już nie, więc odstęp dajemy cały.
    val gap = if (LocalDensity.current.fontScale >= 1.3f) 12.dp else 4.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap), content = content)
}

@Composable
private fun EmptyWorkoutButton(onClick: () -> Unit) = FilledTonalButton(onClick, Modifier.fillMaxWidth()) {
    Text(stringResource(R.string.start_empty_workout))
}

@Composable
private fun NoPlanCard(onEmptyWorkoutClick: () -> Unit) {
    AwareCard(background = AwareColors.planGradient) {
        Text(
            stringResource(R.string.start_no_plan_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.start_no_plan_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AwareButton(onEmptyWorkoutClick, Modifier.fillMaxWidth()) {
            IconLabel(R.drawable.ic_play, stringResource(R.string.start_empty_workout))
        }
    }
}

@Composable
private fun SecondaryText(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
