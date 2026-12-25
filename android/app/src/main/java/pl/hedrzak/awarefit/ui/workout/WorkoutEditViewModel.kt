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
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.WorkoutStart
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.domain.validation.isWorkoutTitleValid
import pl.hedrzak.awarefit.ui.component.SetFocus
import pl.hedrzak.awarefit.ui.navigation.SAVED_DURATION
import pl.hedrzak.awarefit.ui.navigation.WorkoutEditRoute

data class WorkoutForm(
    val title: String,
    val date: LocalDate,
    val time: LocalTime,
    val durationSeconds: Long,
    val note: String,
    val exercises: List<WorkoutExercise>,
) : Serializable {
    /** Spacje na końcach nie są zmianą, bo zapis i tak je usuwa. */
    fun isSameAs(other: WorkoutForm) = trimmed() == other.trimmed()

    private fun trimmed() = copy(title = title.trim(), note = note.trim())
}

/** Usunięta notatka ćwiczenia, którą można jeszcze przywrócić. */
data class DeletedNote(val workoutExerciseId: Long, val text: String)

/** Wybrana zamiana, która usunie wpisane serie i czeka na zgodę. */
data class PendingReplacement(val workoutExerciseId: Long, val newExerciseId: Long)

data class WorkoutEditUiState(
    val bodyWeightKg: Double? = null,
    val systemName: String? = null,
    val isTitleError: Boolean = false,
    val shouldFocusTitle: Boolean = false,
    /** Trening zacząłby się w przyszłości. */
    val isStartError: Boolean = false,
    /** Ekran ma przewinąć do godziny, przez którą nie udał się zapis. */
    val shouldShowStart: Boolean = false,
    /** Próba zapisu bez żadnego ćwiczenia. */
    val hasNoExercisesError: Boolean = false,
    /** Ćwiczenie bez serii, przez które nie udał się zapis. */
    val emptyExerciseId: Long? = null,
    /** Pierwsze niewypełnione pole serii po próbie zapisu. */
    val invalid: SetFocus? = null,
    /** Pole serii, do którego ma przejść kursor. */
    val focus: SetFocus? = null,
    /** Ćwiczenie, do którego ma się przewinąć ekran. */
    val scrollToId: Long? = null,
    val deletedSet: DeletedWorkoutSet? = null,
    val deletedNote: DeletedNote? = null,
    val pendingReplacement: PendingReplacement? = null,
    val isSaved: Boolean = false,
    /** Treningu już nie ma. */
    val isMissing: Boolean = false,
    val hasSaveError: Boolean = false,
)

private const val FORM = "form"
private const val INITIAL = "initial"
private const val LAST_TEMP_ID = "lastTempId"
private const val SWAPPED = "swapped"

/**
 * Edycja całego treningu, zapisanego albo trwającego, w jego podsumowaniu (F-75–F-77): dane, ćwiczenia i serie.
 * Do bazy wszystko trafia razem, po „Zapisz”.
 */
class WorkoutEditViewModel(
    private val workouts: WorkoutRepository,
    private val plans: PlanRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val route = savedState.toRoute<WorkoutEditRoute>()
    private val state = MutableStateFlow(WorkoutEditUiState())
    val uiState: StateFlow<WorkoutEditUiState> = state.asStateFlow()
    private var isSaving = false
    private var startedAt = 0L

    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. Puste = trening się wczytuje. */
    var form by mutableStateOf<WorkoutForm?>(null)
        private set
    private var initial by mutableStateOf<WorkoutForm?>(savedState[INITIAL])

    val hasChanges: Boolean get() = initial?.let { form?.isSameAs(it) } == false

    private val loading = viewModelScope.launch {
        val workout = workouts.getWorkout(route.workoutId)
        if (workout == null) {
            state.update { it.copy(isMissing = true) }
            return@launch
        }
        startedAt = workout.startedAt
        val start = WorkoutStart.of(startedAt)
        val loaded = initial ?: WorkoutForm(
            title = workout.title,
            date = start.date,
            time = start.time,
            durationSeconds = route.durationSeconds.takeIf { it != SAVED_DURATION } ?: workout.durationSeconds,
            note = workout.note.orEmpty(),
            exercises = workout.exercises,
        )
        initial = loaded
        savedState[INITIAL] = loaded
        state.update { it.copy(systemName = workout.systemName, bodyWeightKg = workout.bodyWeightKg) }
        change(savedState[FORM] ?: loaded)
    }

    private fun change(value: WorkoutForm) {
        form = value
        savedState[FORM] = value
    }

    private fun change(block: (WorkoutForm) -> WorkoutForm) {
        form?.let { change(block(it)) }
    }

    private fun WorkoutForm.startMillis() = WorkoutStart(date, time).toMillis(startedAt)

    fun onTitleChange(value: String) {
        change { it.copy(title = value) }
        if (value.isNotBlank()) state.update { it.copy(isTitleError = false) }
    }

    fun onTitleLeft() {
        val title = form?.title ?: return
        state.update { it.copy(isTitleError = !isWorkoutTitleValid(title)) }
    }

    fun onTitleFocusHandled() = state.update { it.copy(shouldFocusTitle = false) }

    fun onStartShown() = state.update { it.copy(shouldShowStart = false) }

    fun onNoteChange(value: String) = change { it.copy(note = value) }

    fun onDurationChange(seconds: Long) = change { it.copy(durationSeconds = seconds) }

    fun onDateChange(date: LocalDate) {
        change { it.copy(date = date) }
        checkStart()
    }

    fun onTimeChange(time: LocalTime) {
        change { it.copy(time = time) }
        checkStart()
    }

    private fun checkStart(): Boolean {
        val isError = (form ?: return false).startMillis() > System.currentTimeMillis()
        state.update { it.copy(isStartError = isError) }
        return !isError
    }

    /** Nowe ćwiczenia i serie mają ujemne numery, więc zapis wie, że trzeba je dodać. */
    private fun nextTempId(): Long {
        val id = (savedState[LAST_TEMP_ID] ?: 0L) - 1
        savedState[LAST_TEMP_ID] = id
        return id
    }

    private fun changeExercise(exerciseId: Long, block: (WorkoutExercise) -> WorkoutExercise) = change { form ->
        form.copy(exercises = form.exercises.map { if (it.id == exerciseId) block(it) else it })
    }

    private fun changeSets(exerciseId: Long, block: (List<WorkoutSet>) -> List<WorkoutSet>) =
        changeExercise(exerciseId) { it.copy(sets = block(it.sets)) }

    fun onValuesChange(exerciseId: Long, setId: Long, block: (SetValues) -> SetValues) {
        changeSets(exerciseId) { it.withValues(setId, block) }
        state.update { if (it.invalid?.setId == setId) it.copy(invalid = null) else it }
    }

    fun onAddSet(exerciseId: Long) {
        changeSets(exerciseId) { it.withAdded(nextTempId()) }
        clearEmptyError(exerciseId)
    }

    fun onSetDelete(exerciseId: Long, setId: Long) {
        val sets = form?.exercises?.find { it.id == exerciseId }?.sets ?: return
        val index = sets.indexOfFirst { it.id == setId }
        if (index < 0) return
        changeSets(exerciseId) { it - sets[index] }
        state.update { it.copy(deletedSet = DeletedWorkoutSet(exerciseId, index, sets[index])) }
    }

    fun onSetRestore(deleted: DeletedWorkoutSet) {
        changeSets(deleted.workoutExerciseId) { it.withRestored(deleted) }
        clearEmptyError(deleted.workoutExerciseId)
        onDeletedSetShown(deleted)
    }

    private fun clearEmptyError(exerciseId: Long) =
        state.update { if (it.emptyExerciseId == exerciseId) it.copy(emptyExerciseId = null) else it }

    fun onDeletedSetShown(deleted: DeletedWorkoutSet) =
        state.update { if (it.deletedSet === deleted) it.copy(deletedSet = null) else it }

    fun onExerciseDelete(exerciseId: Long) {
        change { form -> form.copy(exercises = form.exercises.filter { it.id != exerciseId }) }
        forgetDeleted(exerciseId)
    }

    /** Po usunięciu albo zamianie ćwiczenia nie ma już dokąd przywrócić serii ani notatki. */
    private fun forgetDeleted(exerciseId: Long) = state.update {
        it.copy(
            deletedSet = it.deletedSet?.takeIf { deleted -> deleted.workoutExerciseId != exerciseId },
            deletedNote = it.deletedNote?.takeIf { deleted -> deleted.workoutExerciseId != exerciseId },
        )
    }

    fun onExerciseNoteChange(exerciseId: Long, note: String) {
        changeExercise(exerciseId) { it.copy(note = note.trim().ifEmpty { null }) }
        // „Cofnij” nadpisałoby nową notatkę dawną.
        state.update { it.copy(deletedNote = it.deletedNote?.takeIf { deleted -> deleted.workoutExerciseId != exerciseId }) }
    }

    fun onNoteDelete(exerciseId: Long) {
        val note = form?.exercises?.find { it.id == exerciseId }?.note ?: return
        onExerciseNoteChange(exerciseId, "")
        state.update { it.copy(deletedNote = DeletedNote(exerciseId, note)) }
    }

    fun onNoteRestore(deleted: DeletedNote) = onExerciseNoteChange(deleted.workoutExerciseId, deleted.text)

    fun onDeletedNoteShown(deleted: DeletedNote) =
        state.update { if (it.deletedNote === deleted) it.copy(deletedNote = null) else it }

    /** Zapamiętuje zamieniane ćwiczenie na czas wyboru na innym ekranie. */
    fun onSwapStarted(exerciseId: Long) {
        savedState[SWAPPED] = exerciseId
        onPickerOpened()
    }

    /** Po powrocie z wyboru ćwiczeń „Cofnij” dotyczyłoby dawnej czynności. */
    fun onPickerOpened() = state.update { it.copy(deletedSet = null, deletedNote = null) }

    fun onReplacementPicked(newExerciseId: Long) {
        val exerciseId = savedState.remove<Long>(SWAPPED) ?: return
        viewModelScope.launch {
            // Po odtworzeniu ekranu trening mógł się jeszcze nie wczytać.
            loading.join()
            val exercise = form?.exercises?.find { it.id == exerciseId } ?: return@launch
            val replacement = PendingReplacement(exerciseId, newExerciseId)
            // Świeżo dodane ćwiczenie bez wpisanych wartości nie ma czego stracić.
            if (exercise.note == null && exercise.sets.all { it.values == SetValues() }) {
                replace(replacement)
            } else {
                state.update { it.copy(pendingReplacement = replacement) }
            }
        }
    }

    fun onReplacementDismissed() = state.update { it.copy(pendingReplacement = null) }

    fun onReplacementConfirmed(replacement: PendingReplacement) {
        onReplacementDismissed()
        viewModelScope.launch { replace(replacement) }
    }

    /** Zamiennik stoi w tym samym miejscu i zaczyna od tylu samo pustych serii. */
    private suspend fun replace(replacement: PendingReplacement) {
        val new = plans.getNewExercises(listOf(replacement.newExerciseId)).firstOrNull() ?: return
        val id = replacement.workoutExerciseId
        changeExercise(id) { new.toWorkoutExercise(id, maxOf(it.sets.size, 1), ::nextTempId) }
        forgetDeleted(id)
        clearEmptyError(id)
        state.update { it.copy(scrollToId = id) }
    }

    /** Dodane ćwiczenie zaczyna od jednej pustej serii. */
    fun onExercisesPicked(exerciseIds: List<Long>) {
        viewModelScope.launch {
            // Po odtworzeniu ekranu trening mógł się jeszcze nie wczytać.
            loading.join()
            val added = plans.getNewExercises(exerciseIds)
                .map { it.toWorkoutExercise(nextTempId(), nextTempId = ::nextTempId) }
            change { it.copy(exercises = it.exercises + added) }
            state.update { it.copy(hasNoExercisesError = false, scrollToId = added.firstOrNull()?.id) }
        }
    }

    fun onFocusHandled() = state.update { it.copy(focus = null) }

    fun onScrolled() = state.update { it.copy(scrollToId = null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    /** Przy błędzie nic nie zapisuje i prowadzi do pierwszego. */
    fun onSave() {
        val form = form
        if (form == null || isSaving || state.value.isSaved) return
        val isTitleValid = isWorkoutTitleValid(form.title)
        if (!isTitleValid) state.update { it.copy(isTitleError = true, shouldFocusTitle = true) }
        val isStartValid = checkStart()
        if (!isStartValid && isTitleValid) state.update { it.copy(shouldShowStart = true) }
        if (!isStartValid || !isTitleValid || !checkExercises(form.exercises)) return
        isSaving = true
        state.update { it.copy(hasSaveError = false) }
        writeScope.launch {
            try {
                val isSaved = workouts.updateWorkout(
                    id = route.workoutId,
                    title = form.title,
                    note = form.note,
                    startedAt = form.startMillis(),
                    // Bez zmiany stoper trwającego treningu liczy dalej.
                    durationSeconds = form.durationSeconds.takeIf { it != initial?.durationSeconds },
                    exercises = form.exercises,
                )
                state.update { it.copy(isSaved = isSaved, isMissing = !isSaved) }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                isSaving = false
            }
        }
    }

    private fun checkExercises(exercises: List<WorkoutExercise>): Boolean {
        val wrong = exercises.find { it.sets.isEmpty() || it.sets.firstInvalid(it.logType) != null }
        val invalid = wrong?.sets?.firstInvalid(wrong.logType)
        state.update {
            it.copy(
                hasNoExercisesError = exercises.isEmpty(),
                emptyExerciseId = wrong?.id?.takeIf { wrong.sets.isEmpty() },
                invalid = invalid,
                focus = invalid,
                scrollToId = wrong?.id,
            )
        }
        return exercises.isNotEmpty() && wrong == null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                WorkoutEditViewModel(
                    appContainer.workoutRepository,
                    appContainer.planRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
