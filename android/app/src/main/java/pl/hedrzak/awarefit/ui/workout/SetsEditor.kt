package pl.hedrzak.awarefit.ui.workout

import androidx.compose.runtime.Composable
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.domain.validation.firstMissingField
import pl.hedrzak.awarefit.ui.component.AddSetButton
import pl.hedrzak.awarefit.ui.component.ErrorText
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
    AddSetButton(onAddSet)
}
