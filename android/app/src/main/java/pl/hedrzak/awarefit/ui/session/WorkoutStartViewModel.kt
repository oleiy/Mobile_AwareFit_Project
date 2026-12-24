package pl.hedrzak.awarefit.ui.session

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.StartResult

data class WorkoutStartUiState(
    /** Inny trening już trwa: trzeba wybrać, czy do niego wrócić. */
    val isConflictOpen: Boolean = false,
    val shouldOpenSession: Boolean = false,
    val hasSaveError: Boolean = false,
)

/** Start pustego treningu albo treningu z planu, wspólny dla zakładek. */
class WorkoutStartViewModel(private val sessions: SessionRepository) : ViewModel() {
    private val state = MutableStateFlow(WorkoutStartUiState())
    val uiState: StateFlow<WorkoutStartUiState> = state.asStateFlow()
    private var isStarting = false

    /** Puste = pusty trening. */
    private var planId: Long? = null
    private var lastReplaceActive = false

    fun onEmptyWorkoutClick() = start(planId = null, replaceActive = false)

    fun onPlanClick(planId: Long) = start(planId, replaceActive = false)

    fun onReplaceClick() = start(planId, replaceActive = true)

    fun onReturnClick() = state.update { WorkoutStartUiState(shouldOpenSession = true) }

    fun onConflictDismiss() = state.update { it.copy(isConflictOpen = false) }

    fun onSessionOpened() = state.update { it.copy(shouldOpenSession = false) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSaveRetry() = start(planId, lastReplaceActive)

    private fun start(planId: Long?, replaceActive: Boolean) {
        // Drugie szybkie dotknięcie zgłosiłoby konflikt z treningiem, który właśnie powstaje.
        if (isStarting || state.value.shouldOpenSession) return
        isStarting = true
        this.planId = planId
        lastReplaceActive = replaceActive
        // Bez tego drugi błąd z rzędu nie zmieniłby stanu, więc nie byłoby komunikatu.
        onSaveErrorDismiss()
        viewModelScope.launch {
            try {
                val result = if (planId == null) {
                    sessions.startEmpty(replaceActive)
                } else {
                    sessions.startPlan(planId, replaceActive)
                }
                // Usunięty plan zaraz zniknie też z ekranu, więc nie ma czego tłumaczyć.
                state.value = WorkoutStartUiState(
                    isConflictOpen = result == StartResult.CONFLICT,
                    shouldOpenSession = result == StartResult.STARTED,
                )
            } catch (_: SQLException) {
                state.value = WorkoutStartUiState(hasSaveError = true)
            } finally {
                isStarting = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { WorkoutStartViewModel(appContainer.sessionRepository) }
        }
    }
}
