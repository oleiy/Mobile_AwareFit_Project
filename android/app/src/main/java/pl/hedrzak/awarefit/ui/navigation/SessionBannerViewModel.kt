package pl.hedrzak.awarefit.ui.navigation

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.ui.session.RestUi
import pl.hedrzak.awarefit.ui.session.elapsedTicks
import pl.hedrzak.awarefit.ui.session.restTicks

data class SessionBannerUi(
    /** Puste = trening jeszcze bez nazwy. */
    val title: String?,
    val isPaused: Boolean,
    val exerciseNumber: Int,
    val exerciseCount: Int,
    /** Następna seria ćwiczenia, po którym trwa przerwa; puste = w nim nie ma już czego robić. */
    val nextSetNumber: Int?,
    val restSetCount: Int,
)

data class SessionBannerUiState(
    /** Puste = żaden trening nie trwa. */
    val session: SessionBannerUi? = null,
    val hasSaveError: Boolean = false,
)

class SessionBannerViewModel(
    private val sessions: SessionRepository,
    private val writeScope: CoroutineScope,
) : ViewModel() {
    private val hasSaveError = MutableStateFlow(false)
    private var lastIsRunning = false

    private val session = sessions.observeSession().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1)

    val uiState: StateFlow<SessionBannerUiState> =
        combine(session.map { it?.toBanner() }, hasSaveError, ::SessionBannerUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionBannerUiState())

    val elapsed: StateFlow<Long> = session.elapsedTicks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val rest: StateFlow<RestUi?> = session.restTicks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun ActiveSession.toBanner(): SessionBannerUi {
        val restSets = exercises.find { it.id == rest?.workoutExerciseId && !it.isSkipped }?.sets.orEmpty()
        return SessionBannerUi(
            title = title,
            isPaused = runningSince == null,
            exerciseNumber = currentExerciseNumber,
            exerciseCount = exercises.size,
            nextSetNumber = restSets.indexOfFirst { !it.isDone }.takeIf { it >= 0 }?.plus(1),
            restSetCount = restSets.size,
        )
    }

    fun onTimerToggle(isRunning: Boolean) {
        lastIsRunning = isRunning
        hasSaveError.value = false
        writeScope.launch {
            try {
                sessions.setRunning(isRunning)
            } catch (_: SQLException) {
                hasSaveError.value = true
            }
        }
    }

    fun onSaveRetry() = onTimerToggle(lastIsRunning)

    fun onSaveErrorDismiss() {
        hasSaveError.value = false
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SessionBannerViewModel(appContainer.sessionRepository, appContainer.writeScope) }
        }
    }
}
