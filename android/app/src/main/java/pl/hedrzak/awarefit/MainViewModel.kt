package pl.hedrzak.awarefit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.data.repository.UserRepository

/** [isSignedIn] puste = jeszcze nie wiadomo, od którego ekranu zacząć. */
data class MainUiState(val isSignedIn: Boolean? = null)

private const val WAS_LAUNCHED = "wasLaunched"

class MainViewModel(userRepository: UserRepository, savedState: SavedStateHandle) : ViewModel() {
    private val state = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = state.asStateFlow()

    init {
        // Zapisany stan zostaje, gdy system zamknął aplikację w tle; po zamknięciu przez użytkownika znika.
        val isNewLaunch = !savedState.contains(WAS_LAUNCHED)
        savedState[WAS_LAUNCHED] = true
        viewModelScope.launch { state.value = MainUiState(userRepository.restoreLogin(isNewLaunch)) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(appContainer.userRepository, createSavedStateHandle()) }
        }
    }
}
