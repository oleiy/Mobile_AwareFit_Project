package pl.hedrzak.awarefit.ui.account

import android.database.SQLException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.User

enum class AccountExit { LOGGED_OUT, DELETED }

data class AccountUiState(
    /** Puste = jeszcze się wczytuje. */
    val user: User? = null,
    val hasActiveSession: Boolean = false,
    val isDeleting: Boolean = false,
    val isPasswordWrong: Boolean = false,
    val hasSaveError: Boolean = false,
    /** Konto przestało być zalogowane, więc wszystkie jego ekrany trzeba zamknąć. */
    val exit: AccountExit? = null,
)

/** Kto korzysta z aplikacji, wylogowanie i usunięcie konta; dla panelu „Konto” i profilu. */
class AccountViewModel(private val users: UserRepository, sessions: SessionRepository) : ViewModel() {
    private val state = MutableStateFlow(AccountUiState())

    /** Przy wylogowaniu ekran do końca pokazuje konto, a nie na chwilę gościa. */
    private var leavingUser: User? = null

    val uiState: StateFlow<AccountUiState> = combine(
        state,
        users.observeCurrentUser(),
        sessions.observeSession().map { it != null }.distinctUntilChanged(),
    ) { state, user, hasActiveSession ->
        state.copy(user = leavingUser ?: user, hasActiveSession = hasActiveSession)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountUiState())

    /** Potwierdzenie usunięcia konta; tylko w pamięci. */
    var password by mutableStateOf("")
        private set

    fun onLogOut() {
        if (leavingUser != null) return
        leavingUser = uiState.value.user
        state.update { it.copy(hasSaveError = false) }
        viewModelScope.launch {
            try {
                users.enterAsGuest()
                state.update { it.copy(exit = AccountExit.LOGGED_OUT) }
            } catch (_: SQLException) {
                leavingUser = null
                state.update { it.copy(hasSaveError = true) }
            }
        }
    }

    fun onPasswordChange(value: String) {
        password = value
        state.update { it.copy(isPasswordWrong = false) }
    }

    fun onDeleteDismiss() {
        password = ""
        state.update { it.copy(isPasswordWrong = false) }
    }

    fun onDelete() {
        if (state.value.isDeleting || leavingUser != null) return
        leavingUser = uiState.value.user
        state.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val isDeleted = try {
                users.deleteAccount(password)
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
                null
            }
            if (isDeleted != true) leavingUser = null
            state.update {
                it.copy(
                    isDeleting = false,
                    isPasswordWrong = isDeleted == false,
                    exit = if (isDeleted == true) AccountExit.DELETED else null,
                )
            }
        }
    }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    companion object {
        val Factory = viewModelFactory {
            initializer { AccountViewModel(appContainer.userRepository, appContainer.sessionRepository) }
        }
    }
}
