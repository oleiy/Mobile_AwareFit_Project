package pl.hedrzak.awarefit.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.AppTheme
import pl.hedrzak.awarefit.domain.model.WEEKLY_GOAL_MAX
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.ChoiceRow
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SheetOption
import pl.hedrzak.awarefit.ui.component.TimeOfDayDialog
import pl.hedrzak.awarefit.ui.format.formatTime

/** Cel tygodniowy, koniec przerwy, przypomnienie o treningu, motyw i informacje o aplikacji. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAboutClick: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SaveErrorEffect(state.hasSaveError, snackbar, onRetry = null, viewModel::onSaveErrorDismiss)
    val permission = rememberNotificationPermission()
    var isTimeOpen by rememberSaveable { mutableStateOf(false) }

    AwareScaffold(
        topBar = { AwareTopBar(stringResource(R.string.settings_title), navigationIcon = { BackButton(onBack) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val settings = state.settings ?: return@AwareScaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WeeklyGoalCard(settings.weeklyGoal, viewModel::onWeeklyGoalChange)
            OptionsCard {
                SwitchRow(
                    R.string.settings_rest_signal,
                    R.string.settings_rest_signal_body,
                    settings.isRestSignalEnabled,
                    viewModel::onRestSignalChange,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwitchRow(
                    R.string.settings_notifications,
                    R.string.settings_notifications_body,
                    settings.isNotificationsEnabled,
                ) { isEnabled ->
                    viewModel.onNotificationsChange(isEnabled)
                    if (isEnabled && !permission.isGranted) permission.request()
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SwitchRow(R.string.settings_reminder, R.string.settings_reminder_body, settings.isReminderEnabled) { isEnabled ->
                    viewModel.onReminderChange(isEnabled)
                    if (isEnabled && !permission.isGranted) permission.request()
                }
                if (settings.isReminderEnabled) {
                    SheetOption(
                        R.drawable.ic_schedule,
                        stringResource(R.string.settings_reminder_time),
                        onClick = { isTimeOpen = true },
                        value = formatTime(settings.reminderTime),
                    )
                }
                if ((settings.isNotificationsEnabled || settings.isReminderEnabled) && !permission.isGranted) {
                    SheetOption(
                        R.drawable.ic_error,
                        stringResource(R.string.settings_notifications_allow),
                        permission.request,
                        supportingText = stringResource(R.string.settings_notifications_blocked),
                    )
                }
            }
            ThemeCard(state.theme, viewModel::onThemeChange)
            OptionsCard { SheetOption(R.drawable.ic_info, stringResource(R.string.about_title), onAboutClick) }
        }
        if (isTimeOpen) {
            TimeOfDayDialog(
                settings.reminderTime,
                onSave = {
                    viewModel.onReminderTimeChange(it)
                    isTimeOpen = false
                },
                onDismiss = { isTimeOpen = false },
            )
        }
    }
}

@Composable
private fun WeeklyGoalCard(goal: Int, onChange: (Int) -> Unit) {
    // W trakcie przesuwania liczy się położenie suwaka, a zapis dopiero po puszczeniu.
    var position by remember(goal) { mutableFloatStateOf(goal.toFloat()) }
    val shown = position.roundToInt()
    val title = stringResource(R.string.settings_weekly_goal)
    val value = pluralStringResource(R.plurals.settings_goal_value, shown, shown)
    AwareCard {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = { onChange(position.roundToInt()) },
            valueRange = 1f..WEEKLY_GOAL_MAX.toFloat(),
            steps = WEEKLY_GOAL_MAX - 2,
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = value
            },
        )
        Text(
            stringResource(R.string.settings_weekly_goal_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Wybór od razu widać na całym ekranie. */
@Composable
private fun ThemeCard(theme: AppTheme, onChange: (AppTheme) -> Unit) = OptionsCard {
    Text(
        stringResource(R.string.settings_theme),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).semantics { heading() },
    )
    Column(Modifier.selectableGroup().padding(vertical = 8.dp)) {
        AppTheme.entries.forEach { option ->
            ChoiceRow(
                stringResource(
                    when (option) {
                        AppTheme.DARK -> R.string.settings_theme_dark
                        AppTheme.LIGHT -> R.string.settings_theme_light
                        AppTheme.SYSTEM -> R.string.settings_theme_system
                    },
                ),
                isSelected = option == theme,
                horizontalPadding = 16.dp,
            ) { onChange(option) }
        }
    }
}

@Composable
private fun OptionsCard(content: @Composable ColumnScope.() -> Unit) = OutlinedCard(
    Modifier.fillMaxWidth(),
    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content = content,
)

@Composable
private fun SwitchRow(@StringRes title: Int, @StringRes body: Int, isChecked: Boolean, onChange: (Boolean) -> Unit) {
    // Obok przełącznika duży tekst łamałby się w środku słów.
    val isLarge = LocalDensity.current.fontScale >= 1.3f
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isChecked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isLarge) Switch(isChecked, onCheckedChange = null, Modifier.padding(top = 8.dp).align(Alignment.End))
        }
        if (!isLarge) Switch(isChecked, onCheckedChange = null)
    }
}

/** Zgoda systemu na powiadomienia; [request] pyta o nią albo, gdy system już nie pyta, otwiera ustawienia telefonu. */
private class NotificationPermission(val isGranted: Boolean, val request: () -> Unit)

@Composable
private fun rememberNotificationPermission(): NotificationPermission {
    val activity = LocalActivity.current
    fun isAllowed() = activity != null && NotificationManagerCompat.from(activity).areNotificationsEnabled()
    var isGranted by remember { mutableStateOf(isAllowed()) }
    // Zgodę można zmienić w ustawieniach telefonu i wrócić.
    LifecycleResumeEffect(Unit) {
        isGranted = isAllowed()
        onPauseOrDispose {}
    }
    var couldAskAgain by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isAccepted ->
        isGranted = isAllowed()
        // Po dwóch odmowach system odmawia sam, bez pokazania pytania.
        if (activity != null && !isAccepted && !couldAskAgain && !activity.canAskAgain()) activity.openNotificationSettings()
    }
    return NotificationPermission(isGranted) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            couldAskAgain = activity?.canAskAgain() == true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            activity?.openNotificationSettings()
        }
    }
}

private fun Activity.canAskAgain() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

private fun Activity.openNotificationSettings() =
    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
