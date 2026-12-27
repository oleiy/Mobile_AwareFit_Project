package pl.hedrzak.awarefit.ui.account

import android.database.SQLException
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.photo.CameraFile
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.GuestDataRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.TrainingTotals
import pl.hedrzak.awarefit.domain.calc.trainingTotals
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.ui.component.PhotoActions

data class AccountUiState(
    /** Puste = jeszcze się wczytuje. */
    val user: User? = null,
    val hasActiveSession: Boolean = false,
    val isDeleting: Boolean = false,
    val isPasswordWrong: Boolean = false,
    val hasSaveError: Boolean = false,
    val hasPhotoError: Boolean = false,
    /** Konto przestało być zalogowane, więc wszystkie jego ekrany trzeba zamknąć. */
    val hasLeft: Boolean = false,
)

/** Kto korzysta z aplikacji, wylogowanie i usunięcie konta; dla panelu „Konto” i profilu. */
class AccountViewModel(
    private val users: UserRepository,
    sessions: SessionRepository,
    workouts: WorkoutRepository,
    guestData: GuestDataRepository,
    private val photos: ProfilePhotos,
    private val camera: CameraFile,
    private val writeScope: CoroutineScope,
) : ViewModel(), PhotoActions {
    private val state = MutableStateFlow(AccountUiState())

    /** Przy wylogowaniu i usunięciu ekran do końca pokazuje konto, a nie na chwilę puste miejsce. */
    private var leavingUser: User? = null

    val uiState: StateFlow<AccountUiState> = combine(
        state,
        users.observeCurrentUserWithPhoto(),
        sessions.observeSession().map { it != null }.distinctUntilChanged(),
    ) { state, user, hasActiveSession ->
        state.copy(user = leavingUser ?: user, hasActiveSession = hasActiveSession)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountUiState())

    /** Osobno od [uiState], bo liczy się tylko wtedy, gdy panel „Konto” jest otwarty. */
    val totals: StateFlow<TrainingTotals?> = workouts.observeHistory().map { trainingTotals(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Czy są dane do przeniesienia na konto; jak [totals], liczone przy otwartym panelu. */
    val hasGuestData: StateFlow<Boolean> = guestData.observeGuestData().map { !it.isEmpty }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Potwierdzenie usunięcia konta; tylko w pamięci. */
    var password by mutableStateOf("")
        private set

    fun onLogOut() {
        if (leavingUser != null) return
        leavingUser = uiState.value.user
        state.update { it.copy(hasSaveError = false) }
        viewModelScope.launch {
            try {
                users.logOut()
                state.update { it.copy(hasLeft = true) }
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
                    hasLeft = isDeleted == true,
                )
            }
        }
    }

    override fun cameraUri(): Uri = camera.uri()

    override fun onCameraResult(hasPhoto: Boolean) {
        if (hasPhoto) onPhotoPicked(camera.uri()) else writeScope.launch { camera.clear() }
    }

    /** Aplikację aparatu system może przeczekać bez naszej, więc konto czytamy z bazy, a nie ze stanu ekranu. */
    override fun onPhotoPicked(uri: Uri) {
        writeScope.launch {
            val account = users.observeCurrentUser().filterNotNull().first()
            try {
                if (!account.isGuest) photos.save(account.id, uri)
            } catch (_: IOException) {
                onPhotoError()
            }
            camera.clear()
        }
    }

    override fun onPhotoDelete() {
        val id = uiState.value.user?.id ?: return
        writeScope.launch { photos.delete(id) }
    }

    override fun onPhotoError() = state.update { it.copy(hasPhotoError = true) }

    fun onPhotoErrorDismiss() = state.update { it.copy(hasPhotoError = false) }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                AccountViewModel(
                    appContainer.userRepository,
                    appContainer.sessionRepository,
                    appContainer.workoutRepository,
                    appContainer.guestDataRepository,
                    appContainer.profilePhotos,
                    appContainer.cameraFile,
                    appContainer.writeScope,
                )
            }
        }
    }
}
