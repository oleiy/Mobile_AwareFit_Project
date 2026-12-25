package pl.hedrzak.awarefit.ui.account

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.GuestDataRepository
import pl.hedrzak.awarefit.data.repository.UserRepository

/** Wynik logowania i rejestracji: [hasGuestData] decyduje, czy zapytać o przeniesienie danych. */
data class SignedIn(val hasGuestData: Boolean)

data class LoginUiState(
    val isUsernameMissing: Boolean = false,
    val isPasswordMissing: Boolean = false,
    val isWrong: Boolean = false,
    /** Sprawdzanie hasła celowo trwa ułamek sekundy. */
    val isBusy: Boolean = false,
    val hasSaveError: Boolean = false,
    /** Puste = jeszcze niezalogowany. */
    val signedIn: SignedIn? = null,
) {
    /** Od sprawdzania hasła do przejścia dalej nie da się wyjść: konto zalogowałoby się już na innym ekranie. */
    val isLocked: Boolean get() = isBusy || signedIn != null
}

private const val USERNAME = "username"
private const val IS_REMEMBERED = "isRemembered"

class LoginViewModel(
    private val users: UserRepository,
    private val guestData: GuestDataRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val state = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = state.asStateFlow()

    var username by mutableStateOf(savedState[USERNAME] ?: "")
        private set

    /** Tylko w pamięci: zapisany stan ekranu trafia na dysk otwartym tekstem. */
    var password by mutableStateOf("")
        private set
    val isRemembered: StateFlow<Boolean> = savedState.getStateFlow(IS_REMEMBERED, true)

    fun onUsernameChange(value: String) {
        username = value
        savedState[USERNAME] = value
        state.update { it.copy(isUsernameMissing = false, isWrong = false) }
    }

    fun onPasswordChange(value: String) {
        password = value
        state.update { it.copy(isPasswordMissing = false, isWrong = false) }
    }

    fun onRememberedChange(value: Boolean) {
        savedState[IS_REMEMBERED] = value
    }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSubmit() {
        if (state.value.isLocked) return
        if (username.isBlank() || password.isEmpty()) {
            state.update { it.copy(isUsernameMissing = username.isBlank(), isPasswordMissing = password.isEmpty()) }
            return
        }
        state.update { it.copy(isBusy = true, isWrong = false, hasSaveError = false) }
        viewModelScope.launch {
            try {
                val isLoggedIn = users.logIn(username, password, isRemembered.value)
                val result = if (isLoggedIn) SignedIn(!guestData.getGuestData().isEmpty) else null
                state.update { it.copy(isWrong = !isLoggedIn, signedIn = result) }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                state.update { it.copy(isBusy = false) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                LoginViewModel(appContainer.userRepository, appContainer.guestDataRepository, createSavedStateHandle())
            }
        }
    }
}
