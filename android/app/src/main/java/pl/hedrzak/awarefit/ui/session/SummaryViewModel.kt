package pl.hedrzak.awarefit.ui.session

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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.NotificationRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.domain.calc.ExerciseTotal
import pl.hedrzak.awarefit.domain.calc.elapsedSeconds
import pl.hedrzak.awarefit.domain.calc.exerciseTotal
import pl.hedrzak.awarefit.domain.calc.workoutVolumeKg
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.validation.WORKOUT_TITLE_MAX
import pl.hedrzak.awarefit.domain.validation.isWorkoutTitleValid
import pl.hedrzak.awarefit.ui.navigation.SummaryRoute

/** Ćwiczenie z samymi zatwierdzonymi seriami. */
data class SummaryExerciseUi(val exercise: WorkoutExercise, val total: ExerciseTotal)

data class SummaryUiState(
    val isLoading: Boolean = true,
    /** Treningu już nie ma, a nie został zapisany tutaj, albo po usunięciu ćwiczenia nie ma czego zapisać. */
    val isClosed: Boolean = false,
    val isSaved: Boolean = false,
    val workoutId: Long = 0,
    /** Trening z planu ma już nazwę. */
    val planName: String? = null,
    val systemName: String? = null,
    val note: String? = null,
    val startedAt: Long = 0,
    val durationSeconds: Long = 0,
    val volumeKg: Double = 0.0,
    val setCount: Int = 0,
    val exercises: List<SummaryExerciseUi> = emptyList(),
    val records: List<PersonalRecord> = emptyList(),
    val isTitleError: Boolean = false,
    /** Po nieudanej próbie zapisu kursor wraca do nazwy. */
    val shouldFocusTitle: Boolean = false,
    val hasSaveError: Boolean = false,
)

private const val FINISHED_AT = "finishedAt"
private const val TITLE = "title"

/** Podsumowanie przed zapisem. Do „Zapisz trening” trening nadal trwa i można do niego wrócić. */
class SummaryViewModel(
    private val sessions: SessionRepository,
    private val notifications: NotificationRepository,
    exercises: ExerciseRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private data class Extras(
        val isSaved: Boolean = false,
        val isTitleError: Boolean = false,
        val shouldFocusTitle: Boolean = false,
        /** Zapis, który się nie udał; „Ponów” próbuje jeszcze raz. */
        val failedWrite: (() -> Unit)? = null,
    )

    // Czas treningu zatrzymuje się na chwili otwarcia podsumowania, także po obrocie ekranu.
    private val finishedAt: Long = savedState[FINISHED_AT]
        ?: System.currentTimeMillis().also { savedState[FINISHED_AT] = it }

    private val extras = MutableStateFlow(Extras())
    private var isSaving = false
    private val updatesPlan = savedState.toRoute<SummaryRoute>().updatesPlan

    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. */
    var title by mutableStateOf(savedState[TITLE] ?: "")
        private set

    private data class Loaded(val session: ActiveSession?)

    val uiState: StateFlow<SummaryUiState> =
        combine(sessions.observeSession().onEach(::restoreTitle), extras) { session, extras -> Loaded(session) to extras }
            .scan(SummaryUiState()) { previous, (loaded, extras) ->
                // Po zapisie zostaje ostatnia treść, dopóki ekran się nie zamknie.
                val content = loaded.session?.toUiState()
                    ?: previous.copy(isLoading = false, isClosed = !isSaving && !extras.isSaved)
                content.copy(
                    isSaved = extras.isSaved,
                    isTitleError = extras.isTitleError,
                    shouldFocusTitle = extras.shouldFocusTitle,
                    hasSaveError = extras.failedWrite != null,
                )
            }
            // Bez wartości początkowej: po powrocie z tła ekran zniknąłby na chwilę.
            .drop(1)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SummaryUiState())

    /** Wszystkie partie, do zaznaczania na sylwetce. */
    val groups: StateFlow<List<MuscleGroup>> =
        exercises.observeMuscleGroups().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun restoreTitle(session: ActiveSession?) {
        if (session != null && savedState.get<String>(TITLE) == null) {
            title = session.title.orEmpty()
            savedState[TITLE] = title
        }
    }

    private fun ActiveSession.toUiState(): SummaryUiState {
        val done = exercises.map { it.copy(sets = it.doneSets) }.filter { it.sets.isNotEmpty() }
        return SummaryUiState(
            isLoading = false,
            isClosed = done.isEmpty(),
            workoutId = workoutId,
            planName = planName,
            systemName = systemName,
            note = note,
            startedAt = startedAt,
            durationSeconds = elapsed(),
            volumeKg = workoutVolumeKg(done, bodyWeightKg),
            setCount = doneSetCount,
            exercises = done.map { SummaryExerciseUi(it, exerciseTotal(it, bodyWeightKg)) },
            records = records,
        )
    }

    private fun ActiveSession.elapsed() = elapsedSeconds(durationSeconds, runningSince, finishedAt)

    fun onTitleChange(value: String) {
        val text = value.replace("\n", " ").take(WORKOUT_TITLE_MAX)
        title = text
        savedState[TITLE] = text
        if (text.isNotBlank()) extras.update { it.copy(isTitleError = false) }
        // Nazwa też nie może zginąć po zamknięciu aplikacji; błąd zapisu wyjdzie przy „Zapisz trening”.
        writeScope.launch {
            try {
                sessions.setTitle(text)
            } catch (_: SQLException) {
            }
        }
    }

    /** Nazwę zapisał już ekran edycji treningu, ale „Zapisz trening” bierze ją stąd. */
    fun onTitleEdited(value: String) {
        title = value
        savedState[TITLE] = value
        extras.update { it.copy(isTitleError = false) }
    }

    /** Usuwa ćwiczenie z trwającego treningu razem z niezatwierdzonymi seriami. */
    fun onDeleteExercise(workoutExerciseId: Long) = write { sessions.deleteExercise(workoutExerciseId) }

    fun onExerciseNoteChange(workoutExerciseId: Long, note: String) =
        write { sessions.setExerciseNote(workoutExerciseId, note) }

    fun onNoteChange(note: String) = write { sessions.setNote(note) }

    private fun write(block: suspend () -> Unit) {
        onSaveErrorDismiss()
        writeScope.launch {
            try {
                block()
            } catch (_: SQLException) {
                extras.update { it.copy(failedWrite = { write(block) }) }
            }
        }
    }

    fun onTitleLeft() = extras.update { it.copy(isTitleError = !isWorkoutTitleValid(title)) }

    fun onTitleFocusHandled() = extras.update { it.copy(shouldFocusTitle = false) }

    fun onSaveErrorDismiss() = extras.update { it.copy(failedWrite = null) }

    fun onSaveRetry() {
        extras.value.failedWrite?.invoke()
    }

    fun onSave() {
        if (isSaving) return
        if (!isWorkoutTitleValid(title)) {
            extras.update { it.copy(isTitleError = true, shouldFocusTitle = true) }
            return
        }
        isSaving = true
        onSaveErrorDismiss()
        writeScope.launch {
            try {
                val session = sessions.observeSession().first()
                val isSaved = session != null && sessions.save(title, session.elapsed(), updatesPlan)
                extras.update { it.copy(isSaved = isSaved) }
                if (!isSaved) isSaving = false else addNotifications(session.workoutId)
            } catch (_: SQLException) {
                isSaving = false
                extras.update { it.copy(failedWrite = ::onSave) }
            }
        }
    }

    /** Trening jest już zapisany, więc brak wpisu pod dzwonkiem nie jest błędem zapisu. */
    private suspend fun addNotifications(workoutId: Long) {
        try {
            notifications.onWorkoutSaved(workoutId)
        } catch (_: SQLException) {
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                SummaryViewModel(
                    appContainer.sessionRepository,
                    appContainer.notificationRepository,
                    appContainer.exerciseRepository,
                    appContainer.writeScope,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
