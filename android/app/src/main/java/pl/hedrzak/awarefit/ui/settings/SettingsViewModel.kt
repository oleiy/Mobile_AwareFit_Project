package pl.hedrzak.awarefit.ui.settings

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.AppTheme
import pl.hedrzak.awarefit.domain.model.UserSettings

data class SettingsUiState(
    /** Puste = jeszcze się wczytuje. */
    val settings: UserSettings? = null,
    val theme: AppTheme = AppTheme.DARK,
    val hasSaveError: Boolean = false,
)

/** Każda zmiana zapisuje się od razu, bez przycisku „Zapisz”. */
class SettingsViewModel(private val users: UserRepository, private val writeScope: CoroutineScope) : ViewModel() {
    private val hasSaveError = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> =
        combine(users.observeSettings(), users.observeTheme(), hasSaveError, ::SettingsUiState).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsUiState(),
        )

    fun onWeeklyGoalChange(goal: Int) = save { users.setWeeklyGoal(goal) }

    fun onThemeChange(theme: AppTheme) = save { users.setTheme(theme) }

    fun onRestSignalChange(isEnabled: Boolean) = save { users.setRestSignalEnabled(isEnabled) }

    fun onNotificationsChange(isEnabled: Boolean) = save { users.setNotificationsEnabled(isEnabled) }

    fun onReminderChange(isEnabled: Boolean) = save { users.setReminderEnabled(isEnabled) }

    fun onReminderTimeChange(time: LocalTime) = save { users.setReminderTime(time) }

    fun onSaveErrorDismiss() {
        hasSaveError.value = false
    }

    private fun save(write: suspend () -> Unit) {
        writeScope.launch {
            try {
                write()
            } catch (_: SQLException) {
                hasSaveError.value = true
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(appContainer.userRepository, appContainer.writeScope) }
        }
    }
}
