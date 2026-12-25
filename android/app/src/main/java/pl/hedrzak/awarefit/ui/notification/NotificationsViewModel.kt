package pl.hedrzak.awarefit.ui.notification

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.NotificationRepository
import pl.hedrzak.awarefit.domain.model.AppNotification

data class NotificationsUiState(
    val isLoading: Boolean = true,
    /** Od najnowszego. */
    val notifications: List<AppNotification> = emptyList(),
    /** Nieprzeczytane w chwili otwarcia listy. */
    val newIds: Set<Long> = emptySet(),
)

/** Otwarcie listy zeruje licznik, ale nowe pozycje zostają oznaczone aż do wyjścia. */
class NotificationsViewModel(private val repository: NotificationRepository) : ViewModel() {
    private val newIds = MutableStateFlow(emptySet<Long>())

    val uiState: StateFlow<NotificationsUiState> = combine(repository.observeAll(), newIds) { all, newIds ->
        NotificationsUiState(isLoading = false, all, newIds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())

    init {
        viewModelScope.launch {
            newIds.value = repository.observeAll().first().filter { !it.isRead }.mapTo(HashSet()) { it.id }
            try {
                repository.markAllRead()
            } catch (_: SQLException) {
                // Zostanie tylko licznik; następne otwarcie spróbuje znowu.
            }
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { NotificationsViewModel(appContainer.notificationRepository) } }
    }
}
