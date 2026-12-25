package pl.hedrzak.awarefit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.AppTheme

data class MainUiState(
    /** Puste = jeszcze nie wiadomo, od którego ekranu zacząć. */
    val isSignedIn: Boolean? = null,
    /** Puste = jeszcze się wczytuje. */
    val theme: AppTheme? = null,
)

private const val WAS_LAUNCHED = "wasLaunched"

class MainViewModel(userRepository: UserRepository, savedState: SavedStateHandle) : ViewModel() {
    private val isSignedIn = MutableStateFlow<Boolean?>(null)
    val uiState: StateFlow<MainUiState> = combine(isSignedIn, userRepository.observeTheme(), ::MainUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState())

    init {
        // Zapisany stan zostaje, gdy system zamknął aplikację w tle; po zamknięciu przez użytkownika znika.
        val isNewLaunch = !savedState.contains(WAS_LAUNCHED)
        savedState[WAS_LAUNCHED] = true
        viewModelScope.launch { isSignedIn.value = userRepository.restoreLogin(isNewLaunch) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(appContainer.userRepository, createSavedStateHandle()) }
        }
    }
}
