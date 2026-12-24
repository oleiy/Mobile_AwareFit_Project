package pl.hedrzak.awarefit.ui.start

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

data class StartUiState(
    /** Inny trening już trwa: trzeba wybrać, czy do niego wrócić. */
    val isConflictOpen: Boolean = false,
    val shouldOpenSession: Boolean = false,
    val hasSaveError: Boolean = false,
)

class StartViewModel(private val sessions: SessionRepository) : ViewModel() {
    private val state = MutableStateFlow(StartUiState())
    val uiState: StateFlow<StartUiState> = state.asStateFlow()
    private var isStarting = false
    private var lastReplaceActive = false

    fun onEmptyWorkoutClick() = start(replaceActive = false)

    fun onReplaceClick() = start(replaceActive = true)

    fun onReturnClick() = state.update { StartUiState(shouldOpenSession = true) }

    fun onConflictDismiss() = state.update { it.copy(isConflictOpen = false) }

    fun onSessionOpened() = state.update { it.copy(shouldOpenSession = false) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSaveRetry() = start(lastReplaceActive)

    private fun start(replaceActive: Boolean) {
        // Drugie szybkie dotknięcie zgłosiłoby konflikt z treningiem, który właśnie powstaje.
        if (isStarting || state.value.shouldOpenSession) return
        isStarting = true
        lastReplaceActive = replaceActive
        viewModelScope.launch {
            try {
                val isStarted = sessions.startEmpty(replaceActive)
                state.value = StartUiState(isConflictOpen = !isStarted, shouldOpenSession = isStarted)
            } catch (_: SQLException) {
                state.value = StartUiState(hasSaveError = true)
            } finally {
                isStarting = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { StartViewModel(appContainer.sessionRepository) }
        }
    }
}
