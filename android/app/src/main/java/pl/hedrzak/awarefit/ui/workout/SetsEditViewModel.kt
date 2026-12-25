package pl.hedrzak.awarefit.ui.workout

import android.database.SQLException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.ui.component.SetFocus
import pl.hedrzak.awarefit.ui.navigation.NEW_ID
import pl.hedrzak.awarefit.ui.navigation.SetsEditRoute

data class SetsEditUiState(
    /** Dane ćwiczenia bez serii; puste = wczytuje się. */
    val exercise: WorkoutExercise? = null,
    val isNew: Boolean = false,
    val workoutTitle: String = "",
    val startedAt: Long = 0,
    /** Pierwsze niewypełnione pole po próbie zapisu. */
    val invalid: SetFocus? = null,
    /** Pole, do którego ma przejść kursor. */
    val focus: SetFocus? = null,
    /** Próba zapisu bez żadnej serii. */
    val isEmptyError: Boolean = false,
    val deletedSet: DeletedWorkoutSet? = null,
    /** Serie zapisane albo ćwiczenia już nie ma. */
    val isClosed: Boolean = false,
    val hasSaveError: Boolean = false,
)

private const val SETS = "sets"
private const val INITIAL = "initial"
private const val LAST_TEMP_ID = "lastTempId"

/** Serie ćwiczenia z treningu zapisanego albo trwającego, w jego podsumowaniu (F-76). Do bazy trafiają po „Zapisz”. */
class SetsEditViewModel(
    private val workouts: WorkoutRepository,
    private val plans: PlanRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val route = savedState.toRoute<SetsEditRoute>()
    private val state = MutableStateFlow(SetsEditUiState(isNew = route.workoutExerciseId == NEW_ID))
    val uiState: StateFlow<SetsEditUiState> = state.asStateFlow()
    private var isSaving = false

    /** Stan Compose, nie przepływ: pola tekstowe muszą dostać wpisany znak od razu. */
    var sets by mutableStateOf<List<WorkoutSet>>(savedState.get<ArrayList<WorkoutSet>>(SETS).orEmpty())
        private set
    private var initial by mutableStateOf<List<WorkoutSet>>(savedState.get<ArrayList<WorkoutSet>>(INITIAL).orEmpty())

    val hasChanges: Boolean get() = sets != initial

    init {
        viewModelScope.launch {
            val workout = workouts.getWorkout(route.workoutId)
            val exercise = if (state.value.isNew) getNewExercise() else workout?.exercises?.find { it.id == route.workoutExerciseId }
            if (workout == null || exercise == null) {
                state.update { it.copy(isClosed = true) }
                return@launch
            }
            if (!savedState.contains(INITIAL)) {
                initial = exercise.sets
                savedState[INITIAL] = ArrayList(exercise.sets)
                change(exercise.sets)
            }
            state.update {
                it.copy(
                    exercise = exercise.copy(sets = emptyList()),
                    workoutTitle = workout.title,
                    startedAt = workout.startedAt,
                )
            }
        }
    }

    /** Dodawane ćwiczenie zaczyna od jednej pustej serii. */
    private suspend fun getNewExercise(): WorkoutExercise? =
        plans.getNewExercises(listOf(route.exerciseId)).firstOrNull()?.let {
            WorkoutExercise(
                id = NEW_ID,
                exerciseId = it.exerciseId,
                name = it.name,
                logType = it.logType,
                sets = emptyList<WorkoutSet>().withAdded(nextTempId()),
                isCardio = it.isCardio,
                groupNames = it.groupNames,
                imagePath = it.imagePath,
            )
        }

    private fun change(value: List<WorkoutSet>) {
        sets = value
        savedState[SETS] = ArrayList(value)
    }

    /** Nowa seria ma ujemny numer, więc zapis wie, że trzeba ją dodać. */
    private fun nextTempId(): Long {
        val id = (savedState[LAST_TEMP_ID] ?: 0L) - 1
        savedState[LAST_TEMP_ID] = id
        return id
    }

    fun onValuesChange(setId: Long, block: (SetValues) -> SetValues) {
        change(sets.withValues(setId, block))
        state.update { if (it.invalid?.setId == setId) it.copy(invalid = null) else it }
    }

    fun onAddSet() {
        change(sets.withAdded(nextTempId()))
        state.update { it.copy(isEmptyError = false) }
    }

    fun onSetDelete(setId: Long) {
        val index = sets.indexOfFirst { it.id == setId }
        if (index < 0) return
        val deleted = DeletedWorkoutSet(route.workoutExerciseId, index, sets[index])
        change(sets - deleted.set)
        state.update { it.copy(deletedSet = deleted) }
    }

    fun onSetRestore(deleted: DeletedWorkoutSet) {
        change(sets.withRestored(deleted))
        state.update { it.copy(isEmptyError = false) }
        onDeletedSetShown(deleted)
    }

    fun onDeletedSetShown(deleted: DeletedWorkoutSet) =
        state.update { if (it.deletedSet === deleted) it.copy(deletedSet = null) else it }

    fun onFocusHandled() = state.update { it.copy(focus = null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    /** Przy błędzie nic nie zapisuje i prowadzi do pierwszego pustego pola. */
    fun onSave() {
        val exercise = state.value.exercise
        if (exercise == null || isSaving || state.value.isClosed) return
        if (sets.isEmpty()) {
            state.update { it.copy(isEmptyError = true) }
            return
        }
        val invalid = sets.firstInvalid(exercise.logType)
        if (invalid != null) {
            state.update { it.copy(invalid = invalid, focus = invalid) }
            return
        }
        isSaving = true
        state.update { it.copy(hasSaveError = false) }
        writeScope.launch {
            try {
                if (state.value.isNew) {
                    workouts.addExercise(route.workoutId, route.exerciseId, sets)
                } else {
                    workouts.saveSets(route.workoutExerciseId, sets)
                }
                state.update { it.copy(isClosed = true) }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                isSaving = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SetsEditViewModel(
                    appContainer.workoutRepository,
                    appContainer.planRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
