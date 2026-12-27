package pl.hedrzak.awarefit.ui.history

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.HistoryExercise
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.MuscleFigures
import pl.hedrzak.awarefit.ui.component.NoteText
import pl.hedrzak.awarefit.ui.component.PlanHeader
import pl.hedrzak.awarefit.ui.component.PlanSurface
import pl.hedrzak.awarefit.ui.component.PlanText
import pl.hedrzak.awarefit.ui.component.RecordCount
import pl.hedrzak.awarefit.ui.component.SavedExerciseHeader
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.StatItem
import pl.hedrzak.awarefit.ui.component.Stats
import pl.hedrzak.awarefit.ui.component.animateHeight
import pl.hedrzak.awarefit.ui.component.named
import pl.hedrzak.awarefit.ui.component.workoutGroupNames
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.format.formatShortDate
import pl.hedrzak.awarefit.ui.format.formatTime
import pl.hedrzak.awarefit.ui.theme.AwareColors
import pl.hedrzak.awarefit.ui.workout.WorkoutExerciseMenu
import pl.hedrzak.awarefit.ui.workout.WorkoutMenu

/** Akcje z menu treningu i jego ćwiczeń (H9, L8). */
class WorkoutActions(
    val onEdit: () -> Unit,
    val onAddExercise: () -> Unit,
    val onDelete: () -> Unit,
    val onEditSets: (workoutExerciseId: Long) -> Unit,
    val onSwap: (exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
    val onDeleteExercise: (workoutExerciseId: Long) -> Unit,
)

/**
 * Trening w Historii: dzień, nazwa i wynik, a z prawej partie na sylwetce. Rozwinięty zaczyna się od karty w kolorze planu,
 * a pod nią, prosto na tle, stoją serie. Dotknięcie w dowolnym miejscu rozwija albo zwija.
 */
@Composable
fun WorkoutRow(
    item: HistoryWorkout,
    /** Wszystkie partie, do zaznaczania na sylwetce. */
    groups: List<MuscleGroup>,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    actions: WorkoutActions,
) {
    val trained = groups.named(item.workout.exercises.flatMap { it.groupNames })
    val currentOnToggle by rememberUpdatedState(onToggle)
    Column(
        // Sam gest, bez `clickable`: czytnik ekranu ma przycisk w nagłówku, a serie czyta osobno.
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures { currentOnToggle() } }
            .animateHeight()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isExpanded) {
            WorkoutCard(item, trained, onToggle) { Menu(item.workout, actions) }
            WorkoutExercises(item, actions)
        } else {
            Row(
                Modifier.fillMaxWidth().clickable(onClickLabel = expandLabel(false), onClick = onToggle),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DayLeaf(item.workout.startedAt)
                WorkoutSummary(item, Modifier.weight(1f))
                // Przy dużym tekście nazwy partii pod tytułem wystarczą, a sylwetka zabrałaby im miejsce.
                if (trained.isNotEmpty() && LocalDensity.current.fontScale < 1.3f) {
                    MuscleFigures(
                        trained,
                        height = 88.dp,
                        body = AwareColors.figure,
                        background = AwareColors.backgroundBase,
                        // Te same nazwy czyta już wiersz pod tytułem.
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
            }
        }
    }
}

/** „24” i „Cz” jak na kartce z kalendarza; miesiąc i rok stoją w nagłówku. */
@Composable
private fun DayLeaf(startedAt: Long) {
    val date = Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault())
    val description = formatLongDate(startedAt)
    Surface(
        Modifier.clearAndSetSemantics { contentDescription = description },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.widthIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge)
            SmallText(stringArrayResource(R.array.weekdays_short)[date.dayOfWeek.value - 1])
        }
    }
}

/** Nagłówek rozwiniętego treningu: kiedy, nazwa i partie, potem wynik, a na końcu notatka jako komentarz. */
@Composable
private fun WorkoutCard(item: HistoryWorkout, trained: List<MuscleGroup>, onCollapse: () -> Unit, menu: @Composable () -> Unit) {
    val workout = item.workout
    PlanSurface(
        Modifier.clip(MaterialTheme.shapes.extraLarge).clickable(onClickLabel = expandLabel(true), onClick = onCollapse),
    ) {
        PlanHeader(
            name = workout.title,
            groups = trained,
            details = listOfNotNull(
                pluralStringResource(R.plurals.set_count, workout.setCount, workout.setCount),
                if (workout.planName == null) {
                    stringResource(R.string.start_empty_workout)
                } else {
                    workout.systemName?.let { stringResource(R.string.session_system, it) }
                },
            ),
            // Sama ikona stoi równo z treścią, a cel dotyku wchodzi na margines karty.
            action = { Box(Modifier.offset(x = 12.dp, y = (-12).dp)) { menu() } },
            isMerged = false,
        ) { PlanText("${formatShortDate(workout.startedAt)}, ${startTime(workout)}") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.weight(1f)) { Stats(results(item)) }
            Icon(painterResource(R.drawable.ic_chevron_up), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        workout.note?.let {
            HorizontalDivider(color = AwareColors.planFigure)
            NoteText(it)
        }
    }
}

/** Czas, kilogramy i rekordy; trening bez kilogramów (np. same deski) nie ma objętości do pokazania. */
@Composable
private fun results(item: HistoryWorkout): List<StatItem> = listOfNotNull(
    StatItem(durationText(item.workout.durationSeconds), stringResource(R.string.history_time)),
    if (item.volumeKg > 0) {
        StatItem(
            stringResource(R.string.value_kg, formatNumber(item.volumeKg, maxDecimals = 0)),
            stringResource(R.string.session_volume),
        )
    } else {
        null
    },
    if (item.records.isEmpty()) {
        null
    } else {
        StatItem(formatNumber(item.records.size), stringResource(R.string.account_records), color = AwareColors.record)
    },
)

/** Nazwa, partie i wynik w jednej kolumnie; [hasTime] dodaje godzinę, serie i system, a [hasNote] notatkę. */
@Composable
internal fun WorkoutSummary(
    item: HistoryWorkout,
    modifier: Modifier = Modifier,
    hasTime: Boolean = false,
    hasNote: Boolean = false,
) {
    val workout = item.workout
    Column(modifier) {
        Text(
            workout.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (hasTime) SmallText(timeText(workout))
        val names = workoutGroupNames(workout.exercises)
        if (names.isNotEmpty()) SmallText(names.joinToString())
        FlowRow(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Result(R.drawable.ic_schedule, durationText(workout.durationSeconds))
            if (item.volumeKg > 0) {
                Result(R.drawable.ic_nav_training, stringResource(R.string.value_kg, formatNumber(item.volumeKg, maxDecimals = 0)))
            } else if (!hasTime) {
                Result(R.drawable.ic_repeat, pluralStringResource(R.plurals.set_count, workout.setCount, workout.setCount))
            }
            if (item.records.isNotEmpty()) {
                val description = pluralStringResource(R.plurals.record_count, item.records.size, item.records.size)
                RecordCount(item.records.size.toString(), Modifier.clearAndSetSemantics { contentDescription = description })
            }
        }
        if (hasNote) workout.note?.let { NoteText(it, Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun Result(@DrawableRes icon: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun startTime(workout: Workout): String =
    formatTime(Instant.ofEpochMilli(workout.startedAt).atZone(ZoneId.systemDefault()).toLocalTime())

/** „17:12, 13 serii, System: Upper Lower”: to, czego nie ma w wierszu Historii. */
@Composable
private fun timeText(workout: Workout): String = listOfNotNull(
    startTime(workout),
    pluralStringResource(R.plurals.set_count, workout.setCount, workout.setCount),
    if (workout.planName == null) {
        stringResource(R.string.start_empty_workout)
    } else {
        workout.systemName?.let { stringResource(R.string.session_system, it) }
    },
).joinToString()

@Composable
internal fun expandLabel(isExpanded: Boolean) =
    stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand)

/** Ćwiczenia z zapisanymi seriami, oddzielone samym odstępem; [actions] puste = sam podgląd, bez menu. */
@Composable
internal fun WorkoutExercises(item: HistoryWorkout, actions: WorkoutActions?) {
    item.exercises.forEachIndexed { index, it ->
        key(it.exercise.id) {
            // Odstęp większy niż w środku ćwiczenia; pierwsze od reszty oddziela już karta albo opis treningu.
            Spacer(Modifier.height(if (index > 0) 8.dp else 0.dp))
            ExerciseSets(it, item, actions)
        }
    }
}

@Composable
private fun ExerciseSets(item: HistoryExercise, workoutItem: HistoryWorkout, actions: WorkoutActions?) {
    val exercise = item.exercise
    val workout = workoutItem.workout
    Row(verticalAlignment = Alignment.CenterVertically) {
        SavedExerciseHeader(exercise, item.total, Modifier.weight(1f))
        if (actions != null) {
            val isOnly = workout.exercises.size == 1
            WorkoutExerciseMenu(
                exercise = exercise,
                onEditSets = { actions.onEditSets(exercise.id) },
                onSwap = { actions.onSwap(exercise, it) },
                onDelete = { actions.onDeleteExercise(exercise.id) },
                deleteTitle = stringResource(if (isOnly) R.string.history_delete_title else R.string.session_delete_title),
                deleteBody = { name, sets ->
                    val body = if (isOnly) R.string.workout_delete_only_exercise else R.string.workout_delete_exercise_body
                    stringResource(body, name, sets, workout.title)
                },
            )
        }
    }
    // Równo z nazwą ćwiczenia, bo to ciąg dalszy jej opisu.
    exercise.note?.let { NoteText(it, Modifier.padding(start = 60.dp)) }
    SetTable(exercise, records = workoutItem.records)
}

/** „1 h 39 min”, a poniżej minuty „0:45”. */
@Composable
private fun durationText(seconds: Long): String {
    val hours = (seconds / 3600).toInt()
    val minutes = (seconds / 60 % 60).toInt()
    return when {
        hours > 0 -> stringResource(R.string.duration_hours, hours, minutes)
        minutes > 0 -> stringResource(R.string.duration_minutes, minutes)
        else -> formatDuration(seconds)
    }
}

@Composable
private fun SmallText(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Menu(workout: Workout, actions: WorkoutActions) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    WorkoutMenu(
        description = stringResource(R.string.history_options, workout.title),
        onEdit = actions.onEdit,
        onAddExercise = actions.onAddExercise,
        delete = MenuOption(R.drawable.ic_delete, stringResource(R.string.history_delete)) { isDeleting = true },
    )
    if (isDeleting) {
        ConfirmDialog(
            title = stringResource(R.string.history_delete_title),
            body = stringResource(R.string.history_delete_body, workout.title, formatLongDate(workout.startedAt)),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                isDeleting = false
                actions.onDelete()
            },
            onDismiss = { isDeleting = false },
        )
    }
}
