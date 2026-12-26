package pl.hedrzak.awarefit.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.HistoryExercise
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.NoteText
import pl.hedrzak.awarefit.ui.component.RecordCount
import pl.hedrzak.awarefit.ui.component.SavedExerciseHeader
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.Stats
import pl.hedrzak.awarefit.ui.component.SystemNameText
import pl.hedrzak.awarefit.ui.component.WorkoutGroupsText
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatFullDate
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.plan.Tag
import pl.hedrzak.awarefit.ui.workout.WorkoutExerciseMenu
import pl.hedrzak.awarefit.ui.workout.WorkoutMenu

/** Akcje z menu treningu i jego ćwiczeń (H9, L8). */
class WorkoutCardActions(
    val onEdit: () -> Unit,
    val onAddExercise: () -> Unit,
    val onDelete: () -> Unit,
    val onEditSets: (workoutExerciseId: Long) -> Unit,
    val onSwap: (exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
    val onDeleteExercise: (workoutExerciseId: Long) -> Unit,
)

/** Zapisany trening. Dotknięcie karty w dowolnym miejscu pokazuje albo chowa serie. */
@Composable
fun WorkoutCard(
    item: HistoryWorkout,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    date: String = formatFullDate(item.workout.startedAt),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    /** Puste = sam podgląd, bez menu. */
    actions: WorkoutCardActions? = null,
    /** Przycisk pod treningiem, widoczny także na zwiniętej karcie. */
    action: (@Composable () -> Unit)? = null,
) {
    val workout = item.workout
    val currentOnToggle by rememberUpdatedState(onToggle)
    // Sam gest, bez `clickable`: czytnik ekranu ma przycisk w nagłówku, a serie czyta osobno.
    AwareCard(
        Modifier.pointerInput(Unit) { detectTapGestures { currentOnToggle() } },
        containerColor,
        isExpandable = true,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(
                        onClickLabel = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
                        onClick = onToggle,
                    )
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorkoutSummary(item, date, Modifier.weight(1f), hasResult = !isExpanded)
                Icon(
                    painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isExpanded && actions != null) Menu(workout, actions)
        }
        if (isExpanded) {
            WorkoutStats(item)
            workout.note?.let { NoteText(it) }
            item.exercises.forEach { key(it.exercise.id) { ExerciseSets(it, item, actions) } }
        }
        action?.invoke()
    }
}

@Composable
private fun WorkoutSummary(
    item: HistoryWorkout,
    date: String,
    modifier: Modifier,
    /** Czas i objętość; zbędne, gdy te same liczby są w kafelkach. */
    hasResult: Boolean,
) {
    val workout = item.workout
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(date, style = MaterialTheme.typography.bodySmall, color = muted)
        Text(
            workout.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (workout.planName == null) {
            Tag(stringResource(R.string.start_empty_workout))
        } else {
            workout.systemName?.let { SystemNameText(it) }
        }
        WorkoutGroupsText(workout.exercises)
        if (item.records.isNotEmpty()) {
            RecordCount(pluralStringResource(R.plurals.record_count, item.records.size, item.records.size))
        }
        if (!hasResult) return@Column
        val result = if (item.volumeKg > 0) {
            volumeText(item.volumeKg)
        } else {
            pluralStringResource(R.plurals.set_count, workout.setCount, workout.setCount)
        }
        Text(
            "${formatDuration(workout.durationSeconds)} · $result",
            style = MaterialTheme.typography.bodySmall,
            color = muted,
        )
    }
}

@Composable
private fun volumeText(volumeKg: Double) = stringResource(R.string.value_kg, formatNumber(volumeKg, maxDecimals = 0))

@Composable
private fun WorkoutStats(item: HistoryWorkout) {
    val stats = listOfNotNull(
        formatDuration(item.workout.durationSeconds) to stringResource(R.string.history_time),
        // Trening bez kilogramów (np. same deski) nie ma objętości do pokazania.
        if (item.volumeKg > 0) volumeText(item.volumeKg) to stringResource(R.string.session_volume) else null,
        formatNumber(item.workout.setCount) to stringResource(R.string.summary_sets),
    )
    Stats(*stats.toTypedArray())
}

@Composable
private fun ExerciseSets(item: HistoryExercise, workoutItem: HistoryWorkout, actions: WorkoutCardActions?) {
    val exercise = item.exercise
    val workout = workoutItem.workout
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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
    exercise.note?.let { NoteText(it) }
    SetTable(exercise, records = workoutItem.records)
}

@Composable
private fun Menu(workout: Workout, actions: WorkoutCardActions) {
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
