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
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.Gender
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.domain.validation.EmailError
import pl.hedrzak.awarefit.domain.validation.UsernameError

data class ProfileForm(
    val username: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val gender: Gender? = null,
    val birthDate: LocalDate? = null,
) {
    /** Spacje na końcach nie są zmianą, bo zapis i tak je usuwa. */
    fun isSameAs(other: ProfileForm) = trimmed() == other.trimmed()

    private fun trimmed() = copy(
        username = username.trim(),
        email = email.trim(),
        firstName = firstName.trim(),
        lastName = lastName.trim(),
    )
}

enum class ProfileField { USERNAME, EMAIL }

data class ProfileEditUiState(
    val isLoading: Boolean = true,
    val usernameError: UsernameError? = null,
    val emailError: EmailError? = null,
    /** Pierwsze błędne pole po próbie zapisu. */
    val focus: ProfileField? = null,
    val isSaved: Boolean = false,
    val hasSaveError: Boolean = false,
)

private const val FORM = "form"
private const val INITIAL = "initial"

class ProfileEditViewModel(
    private val users: UserRepository,
    private val writeScope: CoroutineScope,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val state = MutableStateFlow(ProfileEditUiState())
    val uiState: StateFlow<ProfileEditUiState> = state.asStateFlow()
    private var isSaving = false
    private var userId: Long? = null

    /** Stan Compose, nie przepływ: pole tekstowe musi dostać wpisany znak od razu. */
    var form by mutableStateOf(savedState.get<Array<String>>(FORM)?.toForm() ?: ProfileForm())
        private set
    private var initial by mutableStateOf(savedState.get<Array<String>>(INITIAL)?.toForm() ?: ProfileForm())

    val hasChanges: Boolean get() = !form.isSameAs(initial)

    init {
        viewModelScope.launch {
            val user = users.observeCurrentUser().filterNotNull().first()
            userId = user.id
            if (!savedState.contains(INITIAL)) {
                initial = ProfileForm(
                    username = user.username.orEmpty(),
                    email = user.email.orEmpty(),
                    firstName = user.firstName.orEmpty(),
                    lastName = user.lastName.orEmpty(),
                    gender = user.gender,
                    birthDate = user.birthDate,
                )
                savedState[INITIAL] = initial.toArray()
                change(initial)
            }
            state.update { it.copy(isLoading = false) }
        }
    }

    private fun change(value: ProfileForm) {
        form = value
        savedState[FORM] = value.toArray()
    }

    fun onUsernameChange(value: String) {
        change(form.copy(username = value))
        state.update { it.copy(usernameError = null) }
    }

    fun onEmailChange(value: String) {
        change(form.copy(email = value))
        state.update { it.copy(emailError = null) }
    }

    fun onFirstNameChange(value: String) = change(form.copy(firstName = value))

    fun onLastNameChange(value: String) = change(form.copy(lastName = value))

    fun onGenderChange(value: Gender?) = change(form.copy(gender = value))

    fun onBirthDateChange(value: LocalDate?) = change(form.copy(birthDate = value))

    fun onUsernameLeft() {
        viewModelScope.launch {
            val error = users.getUsernameError(form.username, userId)
            state.update { it.copy(usernameError = error) }
        }
    }

    fun onEmailLeft() {
        val id = userId ?: return
        viewModelScope.launch {
            val error = users.getEmailError(form.email, id)
            state.update { it.copy(emailError = error) }
        }
    }

    fun onFocusHandled() = state.update { it.copy(focus = null) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    fun onSave() {
        val id = userId
        if (id == null || isSaving || state.value.isSaved) return
        isSaving = true
        state.update { it.copy(hasSaveError = false) }
        writeScope.launch {
            try {
                val result = users.saveProfile(
                    User(
                        id, isGuest = false, form.username, form.email,
                        form.firstName, form.lastName, form.gender, form.birthDate,
                    ),
                )
                state.update {
                    it.copy(
                        usernameError = result.usernameError,
                        emailError = result.emailError,
                        focus = when {
                            result.usernameError != null -> ProfileField.USERNAME
                            result.emailError != null -> ProfileField.EMAIL
                            else -> null
                        },
                        isSaved = result.isSaved,
                    )
                }
            } catch (_: SQLException) {
                state.update { it.copy(hasSaveError = true) }
            } finally {
                isSaving = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ProfileEditViewModel(appContainer.userRepository, appContainer.writeScope, createSavedStateHandle())
            }
        }
    }
}

private fun ProfileForm.toArray() =
    arrayOf(username, email, firstName, lastName, gender?.name.orEmpty(), birthDate?.toString().orEmpty())

private fun Array<String>.toForm() = ProfileForm(
    username = this[0],
    email = this[1],
    firstName = this[2],
    lastName = this[3],
    gender = Gender.entries.find { it.name == this[4] },
    birthDate = this[5].ifEmpty { null }?.let(LocalDate::parse),
)
