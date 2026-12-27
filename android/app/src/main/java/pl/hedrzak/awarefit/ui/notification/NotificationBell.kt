package pl.hedrzak.awarefit.ui.notification

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.appContainer
import pl.hedrzak.awarefit.data.repository.NotificationRepository

/** Większej liczby plakietka nie zmieści. */
private const val BADGE_MAX = 99

class NotificationBellViewModel(notifications: NotificationRepository) : ViewModel() {
    val unreadCount: StateFlow<Int> =
        notifications.observeUnreadCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    companion object {
        val Factory = viewModelFactory { initializer { NotificationBellViewModel(appContainer.notificationRepository) } }
    }
}

/** Dzwonek z liczbą nieprzeczytanych (F-17). */
@Composable
fun NotificationBell(onClick: () -> Unit, viewModel: NotificationBellViewModel = viewModel(factory = NotificationBellViewModel.Factory)) {
    val count by viewModel.unreadCount.collectAsStateWithLifecycle()
    IconButton(onClick) {
        BadgedBox(
            badge = {
                if (count > 0) {
                    // Liczbę mówi już opis ikony.
                    // Przycisk przycina treść do koła, więc plakietka rośnie z tekstem tylko do pewnej wielkości.
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f))) {
                        Badge(Modifier.clearAndSetSemantics {}) {
                            Text(if (count > BADGE_MAX) stringResource(R.string.notifications_badge_max, BADGE_MAX) else count.toString())
                        }
                    }
                }
            },
        ) {
            Icon(
                painterResource(R.drawable.ic_notifications),
                if (count == 0) {
                    stringResource(R.string.notifications_title)
                } else {
                    stringResource(R.string.notifications_unread, count)
                },
                // Trochę większa niż zwykłe 24 dp, bo stoi naprzeciw avatara.
                Modifier.size(28.dp),
            )
        }
    }
}
