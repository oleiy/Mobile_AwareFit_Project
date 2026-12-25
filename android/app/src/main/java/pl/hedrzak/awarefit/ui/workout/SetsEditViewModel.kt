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
    /** Dotychczasowe ćwiczenie, gdy wpisywane serie należą do jego zamiennika. */
    val replaced: WorkoutExercise? = null,
    /** Zapis usunie dotychczasowe serie i czeka na zgodę. */
    val isSwapPending: Boolean = false,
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
    private val isSwap = route.workoutExerciseId != NEW_ID && route.exerciseId != NEW_ID

    /** Stan Compose, nie przepływ: pola tekstowe muszą dostać wpisany znak od razu. */
    var sets by mutableStateOf<List<WorkoutSet>>(savedState.get<ArrayList<WorkoutSet>>(SETS).orEmpty())
        private set
    private var initial by mutableStateOf<List<WorkoutSet>>(savedState.get<ArrayList<WorkoutSet>>(INITIAL).orEmpty())

    val hasChanges: Boolean get() = sets != initial

    init {
        viewModelScope.launch {
            val workout = workouts.getWorkout(route.workoutId)
            val saved = workout?.exercises?.find { it.id == route.workoutExerciseId }
            val exercise = when {
                state.value.isNew -> getNewExercise(setCount = 1)
                // Zamiennik zaczyna od tylu pustych serii, ile miało zamieniane ćwiczenie.
                isSwap -> saved?.let { getNewExercise(it.sets.size) }
                else -> saved
            }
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
                    replaced = saved.takeIf { isSwap },
                    workoutTitle = workout.title,
                    startedAt = workout.startedAt,
                )
            }
        }
    }

    private suspend fun getNewExercise(setCount: Int): WorkoutExercise? =
        plans.getNewExercises(listOf(route.exerciseId)).firstOrNull()
            ?.toWorkoutExercise(route.workoutExerciseId, setCount, ::nextTempId)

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
        if (isSwap) state.update { it.copy(isSwapPending = true) } else save()
    }

    fun onSwapDismissed() = state.update { it.copy(isSwapPending = false) }

    fun onSwapConfirmed() {
        onSwapDismissed()
        save()
    }

    private fun save() {
        if (isSaving) return
        isSaving = true
        state.update { it.copy(hasSaveError = false) }
        writeScope.launch {
            try {
                when {
                    state.value.isNew -> workouts.addExercise(route.workoutId, route.exerciseId, sets)
                    isSwap -> workouts.replaceExercise(route.workoutExerciseId, route.exerciseId, sets)
                    else -> workouts.saveSets(route.workoutExerciseId, sets)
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
