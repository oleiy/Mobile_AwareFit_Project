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
import pl.hedrzak.awarefit.domain.validation.PasswordRule
import pl.hedrzak.awarefit.domain.validation.UsernameError
import pl.hedrzak.awarefit.domain.validation.missingPasswordRules

enum class RegisterField { USERNAME, PASSWORD, REPEATED }

data class RegisterUiState(
    val usernameError: UsernameError? = null,
    /** Niespełnione warunki; pusta lista = bez błędu. */
    val missingRules: List<PasswordRule> = emptyList(),
    val isRepeatedWrong: Boolean = false,
    /** Pierwsze błędne pole po próbie zapisu. */
    val focus: RegisterField? = null,
    val isBusy: Boolean = false,
    val hasSaveError: Boolean = false,
    val signedIn: SignedIn? = null,
) {
    /** Od sprawdzania hasła do przejścia dalej nie da się wyjść: konto zalogowałoby się już na innym ekranie. */
    val isLocked: Boolean get() = isBusy || signedIn != null

    val firstError: RegisterField?
        get() = when {
            usernameError != null -> RegisterField.USERNAME
            missingRules.isNotEmpty() -> RegisterField.PASSWORD
            isRepeatedWrong -> RegisterField.REPEATED
            else -> null
        }
}

private const val USERNAME = "username"

class RegisterViewModel(
    private val users: UserRepository,
    private val guestData: GuestDataRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val state = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = state.asStateFlow()

    var username by mutableStateOf(savedState[USERNAME] ?: "")
        private set

    /** Hasła tylko w pamięci: zapisany stan ekranu trafia na dysk otwartym tekstem. */
    var password by mutableStateOf("")
        private set
    var repeated by mutableStateOf("")
        private set

    fun onUsernameChange(value: String) {
        username = value
        savedState[USERNAME] = value
        state.update { it.copy(usernameError = null) }
    }

    fun onPasswordChange(value: String) {
        password = value
        state.update { it.copy(missingRules = emptyList(), isRepeatedWrong = false) }
    }

    fun onRepeatedChange(value: String) {
        repeated = value
        state.update { it.copy(isRepeatedWrong = false) }
    }

    /** Puste pole zostaje bez błędu aż do próby zapisu. */
    fun onUsernameLeft() {
        if (username.isBlank()) return
        viewModelScope.launch {
            val error = users.getUsernameError(username, id = null)
            // Po założeniu konta własna nazwa jest już w bazie i wyglądałaby na zajętą.
            if (!state.value.isLocked) state.update { it.copy(usernameError = error) }
        }
    }

    fun onPasswordLeft() {
        if (password.isEmpty()) return
        state.update {
            it.copy(
                missingRules = missingPasswordRules(password),
                isRepeatedWrong = repeated.isNotEmpty() && repeated != password,
            )
        }
    }

    fun onRepeatedLeft() {
        if (repeated.isNotEmpty()) state.update { it.copy(isRepeatedWrong = repeated != password) }
    }

    fun onFocusHandled() = state.update { it.copy(focus = null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSubmit() {
        if (state.value.isLocked) return
        state.update { it.copy(isBusy = true, hasSaveError = false) }
        viewModelScope.launch {
            try {
                val checked = RegisterUiState(
                    usernameError = users.getUsernameError(username, id = null),
                    missingRules = missingPasswordRules(password),
                    isRepeatedWrong = repeated != password,
                )
                val error = if (checked.firstError == null) users.register(username, password) else checked.usernameError
                val result = checked.copy(usernameError = error)
                state.value = result.copy(
                    focus = result.firstError,
                    isBusy = true,
                    signedIn = if (result.firstError == null) SignedIn(!guestData.getGuestData().isEmpty) else null,
                )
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
                RegisterViewModel(appContainer.userRepository, appContainer.guestDataRepository, createSavedStateHandle())
            }
        }
    }
}
