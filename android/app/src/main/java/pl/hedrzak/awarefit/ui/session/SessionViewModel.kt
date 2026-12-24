package pl.hedrzak.awarefit.ui.session

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.domain.calc.ExerciseTotal
import pl.hedrzak.awarefit.domain.calc.elapsedSeconds
import pl.hedrzak.awarefit.domain.calc.exerciseTotal
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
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
    val exercises: List<SessionExerciseUi> = emptyList(),
    val doneSetCount: Int = 0,
    val pendingSetCount: Int = 0,
    val focus: SetFocus? = null,
    val pendingSwap: PendingSwap? = null,
    val hasSaveError: Boolean = false,
)

private const val ACTIVE = "active"
private const val SWAPPED = "swapped"

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SessionViewModel(
    private val sessions: SessionRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private data class Extras(
        val focus: SetFocus? = null,
        val pendingSwap: PendingSwap? = null,
        val hasSaveError: Boolean = false,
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

    /** Osobno od [uiState], żeby co sekundę odświeżał się tylko licznik. */
    val elapsed: StateFlow<Long> = session.filterNotNull()
        .map { it.session }
        .filterNotNull()
        .map { it.durationSeconds to it.runningSince }
        .distinctUntilChanged()
        .transformLatest { (counted, runningSince) ->
            while (true) {
                val now = System.currentTimeMillis()
                emit(elapsedSeconds(counted, runningSince, now))
                if (runningSince == null) break
                delay(1000 - Math.floorMod(now - runningSince, 1000L))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private fun ActiveSession.toUiState(activeId: Long, extras: Extras): SessionUiState {
        // Bez wyboru aktywne jest pierwsze nieukończone ćwiczenie, a gdy takiego nie ma, ostatnie.
        val active = if (activeId == NOT_CHOSEN) {
            (exercises.find { !it.isCompleted } ?: exercises.lastOrNull())?.id
        } else {
            activeId
        }
        return SessionUiState(
            isLoading = false,
            exercises = exercises.map {
                SessionExerciseUi(
                    exercise = it,
                    total = exerciseTotal(it, bodyWeightKg),
                    isExpanded = !it.isCompleted || it.id == active,
                )
            },
            doneSetCount = doneSetCount,
            pendingSetCount = pendingSetCount,
            focus = extras.focus,
            pendingSwap = extras.pendingSwap,
            hasSaveError = extras.hasSaveError,
        )
    }

    fun onExercisesPicked(exerciseIds: List<Long>) = write {
        sessions.addExercises(exerciseIds)?.let { savedState[ACTIVE] = it }
    }

    /** Ukończone ćwiczenie rozwija się i zwija; nieukończone jest zawsze rozwinięte. */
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
            if (missing != null) extras.update { it.copy(focus = SetFocus(setId, missing)) }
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

    fun onFocusHandled() = extras.update { it.copy(focus = null) }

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
                SessionViewModel(appContainer.sessionRepository, appContainer.writeScope, createSavedStateHandle())
            }
        }
    }
}
