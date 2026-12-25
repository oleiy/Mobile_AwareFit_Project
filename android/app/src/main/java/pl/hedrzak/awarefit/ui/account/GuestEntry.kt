package pl.hedrzak.awarefit.ui.account

import android.database.SQLException
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect

data class GuestEntryUiState(val isEntered: Boolean = false, val hasSaveError: Boolean = false)

class GuestEntryViewModel(private val users: UserRepository) : ViewModel() {
    private val state = MutableStateFlow(GuestEntryUiState())
    val uiState: StateFlow<GuestEntryUiState> = state.asStateFlow()

    fun onGuestClick() {
        state.update { it.copy(hasSaveError = false) }
        viewModelScope.launch {
            try {
                users.enterAsGuest()
                state.update { it.copy(isEntered = true) }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            }
        }
    }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    companion object {
        val Factory = viewModelFactory {
            initializer { GuestEntryViewModel(appContainer.userRepository) }
        }
    }
}

/** „Kontynuuj jako gość” na ekranie powitalnym i przy logowaniu. [onEntered] dopiero po zapisie. */
@Composable
fun rememberGuestEntry(snackbar: SnackbarHostState, onEntered: () -> Unit): () -> Unit {
    val viewModel: GuestEntryViewModel = viewModel(factory = GuestEntryViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isEntered) { if (state.isEntered) onEntered() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onGuestClick, viewModel::onSaveErrorDismiss)
    return viewModel::onGuestClick
}
