package pl.hedrzak.awarefit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.data.repository.UserRepository

/** [isReady] = wiadomo, czyje dane pokazać. */
data class MainUiState(val isReady: Boolean = false)

class MainViewModel(userRepository: UserRepository) : ViewModel() {
    val uiState: StateFlow<MainUiState> = userRepository.observeCurrentUser()
        .map { MainUiState(isReady = it != null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    init {
        viewModelScope.launch { userRepository.ensureSignedIn() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(appContainer.userRepository) }
        }
    }
}
