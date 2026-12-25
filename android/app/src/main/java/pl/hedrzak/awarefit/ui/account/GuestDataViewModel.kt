package pl.hedrzak.awarefit.ui.account

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.GuestDataRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.domain.model.GuestData
import pl.hedrzak.awarefit.domain.model.User

enum class GuestDataStep { QUESTION, MOVING, DONE }

/** Kolejność wierszy na ekranie. */
enum class GuestDataKind { WORKOUTS, SYSTEMS, PLANS, EXERCISES, MEASUREMENTS }

data class GuestDataUiState(
    /** Puste = jeszcze się wczytuje. */
    val user: User? = null,
    val data: GuestData = GuestData(),
    val step: GuestDataStep = GuestDataStep.QUESTION,
    /** Ile wierszy ma już „gotowe”. */
    val doneCount: Int = 0,
    /** Trening trwa i u gościa, i na koncie. */
    val hasConflict: Boolean = false,
    val hasSaveError: Boolean = false,
    /** Nie ma o co pytać, na przykład po odtworzeniu ekranu już przeniesionych danych. */
    val shouldLeave: Boolean = false,
)

/** Zapis trwa chwilę, więc bez tego ekran postępu tylko by mignął. */
private const val STEP_MILLIS = 250L

class GuestDataViewModel(
    private val guestData: GuestDataRepository,
    private val users: UserRepository,
    private val writeScope: CoroutineScope,
) : ViewModel() {
    private val state = MutableStateFlow(GuestDataUiState())
    val uiState: StateFlow<GuestDataUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val user = users.observeCurrentUserWithPhoto().first()
            val data = guestData.getGuestData()
            state.update { it.copy(user = user, data = data, shouldLeave = data.isEmpty || user?.isGuest != false) }
        }
    }

    fun onMoveClick() {
        if (state.value.step != GuestDataStep.QUESTION) return
        state.update { it.copy(step = GuestDataStep.MOVING, doneCount = 0, hasSaveError = false) }
        // Zapis dokończy się także po wyjściu z aplikacji.
        writeScope.launch {
            try {
                if (guestData.moveToAccount()) {
                    showProgress()
                } else {
                    state.update { it.copy(step = GuestDataStep.QUESTION, hasConflict = true) }
                }
            } catch (_: SQLException) {
                state.update { it.copy(step = GuestDataStep.QUESTION, hasSaveError = true) }
            }
        }
    }

    /** Dane są już przeniesione, więc „gotowe” zawsze jest prawdą. */
    private suspend fun showProgress() {
        GuestDataKind.entries.forEach { _ ->
            delay(STEP_MILLIS)
            state.update { it.copy(doneCount = it.doneCount + 1) }
        }
        delay(STEP_MILLIS)
        state.update { it.copy(step = GuestDataStep.DONE) }
    }

    fun onSaveErrorDismiss() = state.update { it.copy(hasSaveError = false) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                GuestDataViewModel(appContainer.guestDataRepository, appContainer.userRepository, appContainer.writeScope)
            }
        }
    }
}
