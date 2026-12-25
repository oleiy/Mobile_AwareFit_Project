package pl.hedrzak.awarefit.ui.plan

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.domain.calc.hasRepsError
import pl.hedrzak.awarefit.domain.calc.reordered
import pl.hedrzak.awarefit.domain.model.MuscleProfile
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.navigation.NEW_ID
import pl.hedrzak.awarefit.ui.navigation.PlanEditRoute

/** Usunięta seria, którą można jeszcze przywrócić. */
data class DeletedSet(val exerciseId: Long, val index: Int, val set: PlanSet)

data class PlanEditUiState(
    val isLoading: Boolean = true,
    /** Nazwa zapisanego planu; pusta = nowy plan. */
    val savedName: String = "",
    val systems: List<TrainingSystem> = emptyList(),
    val muscles: MuscleProfile = MuscleProfile(),
    /** Rozwinięte jest najwyżej jedno ćwiczenie. */
    val expandedId: Long? = null,
    val isNameError: Boolean = false,
    val shouldFocusName: Boolean = false,
    /** Ćwiczenie z błędem, do którego lista ma się przewinąć. */
    val scrollToId: Long? = null,
    /** Seria, przez którą plan się nie zapisał; lista dosuwa się do jej komunikatu. */
    val invalidSetId: Long? = null,
    val shouldRevealSet: Boolean = false,
    val deletedSet: DeletedSet? = null,
    /** Plan zapisany albo już go nie ma. */
    val isClosed: Boolean = false,
    val hasSaveError: Boolean = false,
)

private const val PLAN = "plan"
private const val INITIAL = "initial"
private const val EXPANDED = "expanded"
private const val LAST_TEMP_ID = "lastTempId"

/** Edytor pracuje na kopii planu; do bazy trafia dopiero po „Zapisz”. */
class PlanEditViewModel(
    private val plans: PlanRepository,
    private val exercises: ExerciseRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val route = savedState.toRoute<PlanEditRoute>()
    private val state = MutableStateFlow(PlanEditUiState(expandedId = savedState[EXPANDED]))
    val uiState: StateFlow<PlanEditUiState> = state.asStateFlow()
    private var isSaving = false

    /** Stan Compose, nie przepływ: pola tekstowe muszą dostać wpisany znak od razu. */
    var plan by mutableStateOf(savedState[PLAN] ?: Plan())
        private set
    private var initial by mutableStateOf(savedState[INITIAL] ?: Plan())

    val hasChanges: Boolean get() = plan != initial

    init {
        viewModelScope.launch {
            if (!savedState.contains(INITIAL)) {
                val loaded = if (route.planId == NEW_ID) {
                    Plan(systemId = route.systemId.takeIf { it != NEW_ID })
                } else {
                    plans.getPlan(route.planId)
                }
                if (loaded == null) {
                    state.update { it.copy(isClosed = true) }
                    return@launch
                }
                initial = loaded
                savedState[INITIAL] = loaded
                // Ćwiczenia mogły zostać wybrane, zanim plan się wczytał.
                change { loaded.copy(exercises = loaded.exercises + it.exercises) }
            }
            val systems = plans.observeOverview().first().systems
            val muscles = exercises.observeMuscleProfile().first()
            state.update { it.copy(isLoading = false, savedName = initial.name, systems = systems, muscles = muscles) }
        }
    }

    private fun change(block: (Plan) -> Plan) {
        plan = block(plan)
        savedState[PLAN] = plan
    }

    private fun changeExercise(id: Long, block: (PlanExercise) -> PlanExercise) =
        change { it.copy(exercises = it.exercises.map { exercise -> if (exercise.id == id) block(exercise) else exercise }) }

    private fun expand(id: Long?) {
        savedState[EXPANDED] = id
        state.update { it.copy(expandedId = id) }
    }

    /** Ujemny numer nowego wiersza. Nigdy się nie powtarza, więc nie trafi na inny, usunięty wiersz. */
    private fun nextTempId(): Long {
        val id = (savedState[LAST_TEMP_ID] ?: 0L) - 1
        savedState[LAST_TEMP_ID] = id
        return id
    }

    fun onNameChange(value: String) {
        change { it.copy(name = value) }
        if (value.isNotBlank()) state.update { it.copy(isNameError = false) }
    }

    fun onNameLeft() = state.update { it.copy(isNameError = plan.name.isBlank()) }

    fun onNameFocusHandled() = state.update { it.copy(shouldFocusName = false) }

    fun onSystemSelected(systemId: Long?) = change { it.copy(systemId = systemId) }

    fun onWeekdayToggle(weekday: Int) =
        change { it.copy(weekdays = if (weekday in it.weekdays) it.weekdays - weekday else it.weekdays + weekday) }

    /** Dodaje ćwiczenia na koniec, każde z jedną pustą serią, i rozwija pierwsze z nich. */
    fun onExercisesPicked(exerciseIds: List<Long>) {
        viewModelScope.launch {
            val added = plans.getNewExercises(exerciseIds)
                .map { it.copy(id = nextTempId(), sets = listOf(PlanSet(id = nextTempId()))) }
            change { it.copy(exercises = it.exercises + added) }
            added.firstOrNull()?.let { first ->
                expand(first.id)
                state.update { it.copy(scrollToId = first.id) }
            }
        }
    }

    fun onExerciseToggle(id: Long) = expand(if (state.value.expandedId == id) null else id)

    fun onExerciseDelete(id: Long) {
        change { it.copy(exercises = it.exercises.filter { exercise -> exercise.id != id }) }
        // Nie ma już dokąd przywrócić serii.
        state.update { if (it.deletedSet?.exerciseId == id) it.copy(deletedSet = null) else it }
    }

    fun onReorder(exerciseIds: List<Long>) = change { plan ->
        val byId = plan.exercises.associateBy { it.id }
        plan.copy(exercises = reordered(plan.exercises.map { it.id }, exerciseIds).mapNotNull { byId[it] })
    }

    fun onRestSecondsChange(id: Long, seconds: Int) = changeExercise(id) { it.copy(restSeconds = seconds) }

    fun onNoteChange(id: Long, note: String) = changeExercise(id) { it.copy(note = note.trim().ifEmpty { null }) }

    /** Nowa seria powtarza cele poprzedniej, bo zwykle są takie same. */
    fun onAddSet(id: Long) = changeExercise(id) { exercise ->
        exercise.copy(sets = exercise.sets + (exercise.sets.lastOrNull() ?: PlanSet()).copy(id = nextTempId()))
    }

    fun onSetChange(id: Long, setId: Long, block: (PlanSet) -> PlanSet) {
        changeExercise(id) { exercise ->
            exercise.copy(sets = exercise.sets.map { if (it.id == setId) block(it) else it })
        }
        state.update { if (it.invalidSetId == setId) it.copy(invalidSetId = null) else it }
    }

    fun onSetRevealed() = state.update { it.copy(shouldRevealSet = false) }

    fun onSetDelete(id: Long, setId: Long) {
        val sets = plan.exercises.find { it.id == id }?.sets ?: return
        val index = sets.indexOfFirst { it.id == setId }
        if (index < 0) return
        changeExercise(id) { it.copy(sets = sets.filter { set -> set.id != setId }) }
        state.update { it.copy(deletedSet = DeletedSet(id, index, sets[index])) }
    }

    fun onSetRestore(deleted: DeletedSet) {
        changeExercise(deleted.exerciseId) { exercise ->
            val sets = exercise.sets.toMutableList()
            sets.add(minOf(deleted.index, sets.size), deleted.set)
            exercise.copy(sets = sets)
        }
        onDeletedSetShown(deleted)
    }

    fun onDeletedSetShown(deleted: DeletedSet) =
        state.update { if (it.deletedSet === deleted) it.copy(deletedSet = null) else it }

    /** Najpierw ćwiczenie, potem jego seria, bo karta może być wyższa niż ekran. */
    fun onScrolled() = state.update { it.copy(scrollToId = null, shouldRevealSet = it.invalidSetId != null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    /** Przy błędzie nic nie zapisuje i prowadzi do pierwszego z nich. */
    fun onSave() {
        if (isSaving || state.value.isClosed) return
        if (plan.name.isBlank()) {
            state.update { it.copy(isNameError = true, shouldFocusName = true) }
            return
        }
        val invalid = plan.exercises.find { exercise -> exercise.sets.any { it.hasRepsError } }
        if (invalid != null) {
            expand(invalid.id)
            val setId = invalid.sets.first { it.hasRepsError }.id
            state.update { it.copy(scrollToId = invalid.id, invalidSetId = setId) }
            return
        }
        isSaving = true
        state.update { it.copy(hasSaveError = false) }
        writeScope.launch {
            try {
                plans.savePlan(plan)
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
                PlanEditViewModel(
                    appContainer.planRepository,
                    appContainer.exerciseRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
