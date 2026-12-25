package pl.hedrzak.awarefit.ui.notification

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.AppNotification
import pl.hedrzak.awarefit.domain.model.NotificationType
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.format.formatDateTime

/** Lista pod dzwonkiem (F-17): ukończone treningi i gratulacje. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onWorkoutClick: (workoutId: Long) -> Unit,
    onCalendarClick: () -> Unit,
    viewModel: NotificationsViewModel = viewModel(factory = NotificationsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AwareScaffold(
        topBar = { AwareTopBar(stringResource(R.string.notifications_title), navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        if (state.isLoading) return@AwareScaffold
        if (state.notifications.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_notifications,
                title = stringResource(R.string.notifications_empty_title),
                body = stringResource(R.string.notifications_empty_body),
                modifier = Modifier.padding(padding),
            )
            return@AwareScaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            itemsIndexed(state.notifications, key = { _, it -> it.id }) { index, notification ->
                Surface(
                    onClick = { notification.workoutId?.let(onWorkoutClick) ?: onCalendarClick() },
                    shape = ListItemDefaults.segmentedShapes(index, state.notifications.size).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) { NotificationRow(notification, isNew = notification.id in state.newIds) }
            }
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification, isNew: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(notification.type.icon), contentDescription = null, tint = colors.primary)
        Column(Modifier.weight(1f)) {
            Text(notification.text(), style = MaterialTheme.typography.bodyLarge)
            if (notification.recordCount > 0) {
                Text(
                    pluralStringResource(R.plurals.notification_records, notification.recordCount, notification.recordCount),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                formatDateTime(notification.createdAt),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (isNew) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_notifications), contentDescription = null, Modifier.size(16.dp), tint = colors.primary)
                    Text(stringResource(R.string.notification_new), style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
            }
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun AppNotification.text(): String = when (type) {
    NotificationType.WORKOUT -> stringResource(R.string.notification_workout, subject)
    NotificationType.WORKOUT_COUNT -> stringResource(R.string.notification_workout_count, subject)
    NotificationType.STREAK -> (subject.toIntOrNull() ?: 0).let { pluralStringResource(R.plurals.notification_streak, it, it) }
    NotificationType.WEEKLY_GOAL -> stringResource(R.string.notification_weekly_goal, subject)
}

@get:DrawableRes
private val NotificationType.icon: Int
    get() = when (this) {
        NotificationType.WORKOUT -> R.drawable.ic_check
        NotificationType.WORKOUT_COUNT -> R.drawable.ic_nav_training
        NotificationType.STREAK -> R.drawable.ic_fire
        NotificationType.WEEKLY_GOAL -> R.drawable.ic_calendar
    }
