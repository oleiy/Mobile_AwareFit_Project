package pl.hedrzak.awarefit.ui.session

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.calc.ExerciseTotal
import pl.hedrzak.awarefit.domain.calc.exerciseTotal
import pl.hedrzak.awarefit.domain.calc.workoutVolumeKg
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.UserSettings
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.SetFocus

data class SessionExerciseUi(
    val exercise: WorkoutExercise,
    val total: ExerciseTotal,
    val isExpanded: Boolean,
)

/** Wybrana zamiana, która usunie zatwierdzone serie i czeka na zgodę. */
data class PendingSwap(val workoutExerciseId: Long, val newExerciseId: Long)

data class SessionUiState(
    val isLoading: Boolean = true,
    /** Treningu już nie ma (odrzucony albo zapisany), więc ekran się zamyka. */
    val isClosed: Boolean = false,
    /** Puste = pusty trening. */
    val planName: String? = null,
    val systemName: String? = null,
    /** Notatka do całego treningu (F4). */
    val note: String? = null,
    val exercises: List<SessionExerciseUi> = emptyList(),
    val completedCount: Int = 0,
    val volumeKg: Double = 0.0,
    /** Ćwiczenie, na którego karcie widać trwającą przerwę. */
    val restHostId: Long? = null,
    val doneSetCount: Int = 0,
    val pendingSetCount: Int = 0,
    val focus: SetFocus? = null,
    val pendingSwap: PendingSwap? = null,
    val hasSaveError: Boolean = false,
    val isTimerPaused: Boolean = false,
    val records: List<PersonalRecord> = emptyList(),
    /** Właśnie zatwierdzona seria z rekordem, o której trzeba powiedzieć. */
    val newRecordSetId: Long? = null,
) {
    val skippedCount: Int get() = exercises.count { it.exercise.isSkipped }

    /** Cały plan wykonany (F-46); pominięte ćwiczenia już nie czekają. */
    val isPlanCompleted: Boolean
        get() = planName != null && doneSetCount > 0 && exercises.none { it.exercise.isWaiting }
}

private const val ACTIVE = "active"
private const val SWAPPED = "swapped"
private const val PLATES_KEY = "plates"
private const val BAR_KEY = "bar"

class SessionViewModel(
    private val sessions: SessionRepository,
    private val users: UserRepository,
    exercises: ExerciseRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private data class Extras(
        val focus: SetFocus? = null,
        val pendingSwap: PendingSwap? = null,
        val hasSaveError: Boolean = false,
        val newRecordSetId: Long? = null,
    )

    private val extras = MutableStateFlow(Extras())

    /** Nieudane zapisy do ponowienia. Nowszy zapis tej samej rzeczy zastępuje starszy. */
    private val failedWrites = LinkedHashMap<Any, suspend () -> Unit>()

    private val session: StateFlow<Loaded?> = sessions.observeSession()
        .map { Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private data class Loaded(val session: ActiveSession?)

    val uiState: StateFlow<SessionUiState> =
        combine(session.filterNotNull(), savedState.getStateFlow(ACTIVE, NOT_CHOSEN), extras, ::Triple)
            .scan(SessionUiState()) { previous, (loaded, activeId, extras) ->
                // Podczas zamykania ekranu zostaje ostatnia treść, żeby nie mignął pusty trening.
                loaded.session?.toUiState(activeId, extras) ?: previous.copy(isLoading = false, isClosed = true)
            }
            // Bez wartości początkowej: po powrocie z tła ekran zniknąłby na chwilę.
            .drop(1)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionUiState())

    /** Plan, w którym można zapisać zmiany z treningu (E6); puste = nie ma czego albo gdzie zapisać. */
    val changedPlanName: StateFlow<String?> = sessions.observeChangedPlanName()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Przy wyłączonych powiadomieniach nie prosimy o zgodę na nie. */
    val isNotificationsEnabled: StateFlow<Boolean> = users.observeSettings().map { it.isNotificationsEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Kalkulator talerzy ma sens tylko dla ćwiczeń ze sztangą i na maszynie Smitha. */
    val barbellIds: StateFlow<Set<Long>> = flow { emit(exercises.getBarbellIds()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val smithMachineIds: StateFlow<Set<Long>> = flow { emit(exercises.getSmithMachineIds()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Zapamiętane talerze i gryf. */
    val settings: StateFlow<UserSettings> = users.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    /** Osobno od [uiState], żeby co sekundę odświeżał się tylko licznik. */
    val elapsed: StateFlow<Long> = session.filterNotNull()
        .map { it.session }
        .elapsedTicks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val rest: StateFlow<RestUi?> = session.filterNotNull()
        .map { it.session }
        .restTicks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun ActiveSession.toUiState(activeId: Long, extras: Extras): SessionUiState {
        // Bez wyboru aktywne jest pierwsze nieukończone ćwiczenie, a gdy takiego nie ma, w pustym treningu ostatnie.
        // Wybrane ćwiczenie mogło zniknąć w podsumowaniu, a ten ekran cały czas czekał pod spodem.
        val isChosen = activeId == NONE || exercises.any { it.id == activeId }
        val active = if (!isChosen) {
            (exercises.find { it.isWaiting } ?: exercises.lastOrNull().takeIf { !isFromPlan })?.id
        } else {
            activeId
        }
        // Plan prowadzi po jednym ćwiczeniu, więc następne czekają zwinięte.
        // Pominięte zwija się zawsze, bo nic się w nim nie wpisuje.
        val expandedIds = exercises
            .filter { !it.isSkipped && (it.id == active || !isFromPlan && it.isWaiting) }
            .map { it.id }
        val restId = rest?.workoutExerciseId
        return SessionUiState(
            isLoading = false,
            planName = planName,
            systemName = systemName,
            note = note,
            completedCount = completedExerciseCount,
            volumeKg = workoutVolumeKg(exercises.map { it.copy(sets = it.doneSets) }, bodyWeightKg),
            // Przerwa po ostatniej serii ćwiczenia przechodzi na kartę następnego (E3).
            restHostId = if (isFromPlan && restId !in expandedIds) expandedIds.firstOrNull() ?: restId else restId,
            exercises = exercises.map {
                SessionExerciseUi(
                    exercise = it,
                    total = exerciseTotal(it, bodyWeightKg),
                    isExpanded = it.id in expandedIds,
                )
            },
            doneSetCount = doneSetCount,
            pendingSetCount = pendingSetCount,
            focus = extras.focus,
            pendingSwap = extras.pendingSwap,
            hasSaveError = extras.hasSaveError,
            isTimerPaused = runningSince == null,
            records = records,
            newRecordSetId = extras.newRecordSetId,
        )
    }

    fun onExercisesPicked(exerciseIds: List<Long>) = write {
        sessions.addExercises(exerciseIds)?.let { savedState[ACTIVE] = it }
    }

    /** W pustym treningu zwija się tylko ukończone ćwiczenie, w treningu z planu każde poza bieżącym. */
    fun onExerciseToggle(id: Long, isExpanded: Boolean) {
        savedState[ACTIVE] = if (isExpanded) NONE else id
    }

    fun onAddSet(exerciseId: Long) {
        savedState[ACTIVE] = exerciseId
        write { sessions.addSet(exerciseId) }
    }

    fun onValuesChange(exerciseId: Long, setId: Long, field: SetField, change: (SetValues) -> SetValues) {
        savedState[ACTIVE] = exerciseId
        write(key = setId to field) { sessions.updateSet(setId, change) }
    }

    /** Niekompletnej serii nie zatwierdza, tylko przenosi kursor do brakującego pola. */
    fun onSetConfirmed(exerciseId: Long, setId: Long) {
        savedState[ACTIVE] = exerciseId
        write {
            val missing = sessions.confirmSet(setId)
            if (missing != null) {
                extras.update { it.copy(focus = SetFocus(setId, missing)) }
            } else {
                val session = sessions.observeSession().first() ?: return@write
                if (session.records.any { it.setId == setId }) extras.update { it.copy(newRecordSetId = setId) }
                goToNextExercise(session, exerciseId)
            }
        }
    }

    /** Po ostatniej serii ćwiczenia plan prowadzi do następnego (F-45). */
    private fun goToNextExercise(session: ActiveSession, exerciseId: Long) {
        if (!session.isFromPlan) return
        val isCompleted = session.exercises.find { it.id == exerciseId }?.isCompleted == true
        // W międzyczasie użytkownik mógł otworzyć inne ćwiczenie.
        if (isCompleted && savedState.get<Long>(ACTIVE) == exerciseId) {
            savedState[ACTIVE] = session.nextUnfinishedExercise(exerciseId)?.id ?: NONE
        }
    }

    fun onSetReopened(exerciseId: Long, setId: Long) {
        savedState[ACTIVE] = exerciseId
        write { sessions.reopenSet(setId) }
    }

    fun onSetDeleted(exerciseId: Long, setId: Long) {
        // Gdy zostaną same zatwierdzone serie, karta nie zwinie się pod palcem.
        savedState[ACTIVE] = exerciseId
        write { sessions.deleteSet(setId) }
    }

    /** Po pominięciu plan prowadzi do następnego ćwiczenia, a po cofnięciu z powrotem do tego. */
    fun onSkippedChange(exerciseId: Long, isSkipped: Boolean) {
        if (!isSkipped) savedState[ACTIVE] = exerciseId
        write {
            sessions.setSkipped(exerciseId, isSkipped)
            val session = sessions.observeSession().first()
            // W międzyczasie użytkownik mógł otworzyć inne ćwiczenie.
            if (isSkipped && session != null && savedState.get<Long>(ACTIVE) in listOf(null, NOT_CHOSEN, exerciseId)) {
                savedState[ACTIVE] = session.nextUnfinishedExercise(exerciseId)?.id ?: NONE
            }
        }
    }

    fun onReorder(exerciseIds: List<Long>) = write { sessions.reorderExercises(exerciseIds) }

    fun onExerciseNoteChange(exerciseId: Long, note: String) = write { sessions.setExerciseNote(exerciseId, note) }

    fun onNoteChange(note: String) = write { sessions.setNote(note) }

    fun onExerciseDeleted(exerciseId: Long) {
        if (savedState.get<Long>(ACTIVE) == exerciseId) savedState[ACTIVE] = NOT_CHOSEN
        write { sessions.deleteExercise(exerciseId) }
    }

    /** Zapamiętuje zamieniane ćwiczenie na czas wyboru na innym ekranie. */
    fun onSwapStarted(exerciseId: Long) {
        savedState[SWAPPED] = exerciseId
    }

    fun onReplacementPicked(newExerciseId: Long) {
        val exerciseId = savedState.remove<Long>(SWAPPED) ?: return
        savedState[ACTIVE] = exerciseId
        write {
            if (!sessions.replaceExercise(exerciseId, newExerciseId)) {
                extras.update { it.copy(pendingSwap = PendingSwap(exerciseId, newExerciseId)) }
            }
        }
    }

    fun onSwapConfirmed(swap: PendingSwap) {
        onSwapDismissed()
        write { sessions.replaceExercise(swap.workoutExerciseId, swap.newExerciseId, dropDoneSets = true) }
    }

    fun onSwapDismissed() = extras.update { it.copy(pendingSwap = null) }

    fun onNewRecordShown() = extras.update { it.copy(newRecordSetId = null) }

    fun onFocusHandled() = extras.update { it.copy(focus = null) }

    fun onTimerToggle(isRunning: Boolean) = write { sessions.setRunning(isRunning) }

    fun onDurationChange(seconds: Long) = write { sessions.setDuration(seconds) }

    fun onRestToggle(isRunning: Boolean) = write { if (isRunning) sessions.resumeRest() else sessions.pauseRest() }

    fun onRestShift(seconds: Int) = write { sessions.shiftRest(seconds) }

    /** Pominięcie przerwy albo zamknięcie komunikatu o jej końcu. */
    fun onRestEnd() = write { sessions.endRest() }

    fun onRestSecondsChange(exerciseId: Long, seconds: Int) = write { sessions.setRestSeconds(exerciseId, seconds) }

    fun onPlatesChange(plates: Set<Double>) = write(key = PLATES_KEY) { users.setPlates(plates) }

    fun onBarChange(kilograms: Int) = write(key = BAR_KEY) { users.setBarKg(kilograms) }

    fun onDiscard() = write { sessions.discard() }

    fun onSaveErrorDismiss() = extras.update { it.copy(hasSaveError = false) }

    fun onSaveRetry() {
        onSaveErrorDismiss()
        val writes = failedWrites.toMap()
        failedWrites.clear()
        writes.forEach { (key, block) -> write(key, block) }
    }

    private fun write(key: Any = Any(), block: suspend () -> Unit) {
        failedWrites.remove(key)
        writeScope.launch {
            try {
                block()
            } catch (_: SQLException) {
                failedWrites[key] = block
                extras.update { it.copy(hasSaveError = true) }
            }
        }
    }

    companion object {
        private const val NOT_CHOSEN = -1L
        private const val NONE = -2L

        val Factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    appContainer.sessionRepository,
                    appContainer.userRepository,
                    appContainer.exerciseRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
