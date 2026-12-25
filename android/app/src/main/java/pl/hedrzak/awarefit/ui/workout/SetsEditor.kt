package pl.hedrzak.awarefit.ui.workout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.domain.validation.firstMissingField
import pl.hedrzak.awarefit.ui.component.ErrorText
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SetFocus
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.SetTableActions

/** Usunięta seria, którą można jeszcze przywrócić. */
data class DeletedWorkoutSet(val workoutExerciseId: Long, val index: Int, val set: WorkoutSet)

internal fun List<WorkoutSet>.withValues(setId: Long, change: (SetValues) -> SetValues) =
    map { if (it.id == setId) it.copy(values = change(it.values)) else it }

/** Nowa seria powtarza poprzednią, bo zwykle są podobne; wartości widać od razu w polach. */
internal fun List<WorkoutSet>.withAdded(id: Long) = this + WorkoutSet(id, isDone = true, lastOrNull()?.values ?: SetValues())

internal fun List<WorkoutSet>.withRestored(deleted: DeletedWorkoutSet) =
    toMutableList().apply { add(minOf(deleted.index, size), deleted.set) }.toList()

internal fun List<WorkoutSet>.firstInvalid(logType: LogType): SetFocus? =
    firstNotNullOfOrNull { set -> firstMissingField(logType, set.values)?.let { SetFocus(set.id, it) } }

/** Ćwiczenie ze słownika z podaną liczbą pustych serii. */
internal fun PlanExercise.toWorkoutExercise(id: Long, setCount: Int = 1, nextTempId: () -> Long) = WorkoutExercise(
    id = id,
    exerciseId = exerciseId,
    name = name,
    logType = logType,
    sets = List(setCount) { WorkoutSet(nextTempId(), isDone = true, SetValues()) },
    isCardio = isCardio,
    groupNames = groupNames,
    imagePath = imagePath,
)

/** Tabela serii z polami i „Dodaj serię”. */
@Composable
fun SetsEditor(
    exercise: WorkoutExercise,
    actions: SetTableActions,
    onAddSet: () -> Unit,
    focus: SetFocus?,
    invalid: SetFocus?,
    /** Próba zapisu bez żadnej serii. */
    emptyError: String?,
) {
    // Bez serii same nagłówki nic by nie mówiły.
    if (exercise.sets.isNotEmpty()) SetTable(exercise, actions = actions, focus = focus, invalid = invalid)
    if (emptyError != null) ErrorText(emptyError)
    OutlinedButton(
        onClick = onAddSet,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_set))
    }
}

/** „Usunięto serię” z przyciskiem „Cofnij”. */
@Composable
fun DeletedSetEffect(
    deleted: DeletedWorkoutSet?,
    snackbar: SnackbarHostState,
    onRestore: (DeletedWorkoutSet) -> Unit,
    onShown: (DeletedWorkoutSet) -> Unit,
) {
    val message = stringResource(R.string.plan_set_deleted)
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(deleted) {
        if (deleted != null) {
            when (snackbar.showSnackbar(message, undo, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> onRestore(deleted)
                SnackbarResult.Dismissed -> onShown(deleted)
            }
        }
    }
}
