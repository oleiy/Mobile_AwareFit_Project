package pl.hedrzak.awarefit.ui.account

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.GuestData
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.FooterScreen
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.UserAvatar
import pl.hedrzak.awarefit.ui.component.userName
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Pytanie o dane gościa po zalogowaniu albo z panelu „Konto”, przenoszenie i potwierdzenie (A6–A9). */
@Composable
fun GuestDataScreen(
    onDone: () -> Unit,
    /** Fałsz, gdy użytkownik sam otworzył ekran: wie już, że może tu wrócić. */
    asksBeforeLeaving: Boolean,
    viewModel: GuestDataViewModel = viewModel(factory = GuestDataViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var isLaterOpen by rememberSaveable { mutableStateOf(false) }
    val onLater = { if (asksBeforeLeaving) isLaterOpen = true else onDone() }
    LaunchedEffect(state.shouldLeave) { if (state.shouldLeave) onDone() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onMoveClick, viewModel::onSaveErrorDismiss)
    // Bez paska ze strzałką „wstecz” robi to samo, co przycisk na dole; w trakcie przenoszenia nic.
    BackHandler {
        when (state.step) {
            GuestDataStep.QUESTION -> onLater()
            GuestDataStep.MOVING -> Unit
            GuestDataStep.DONE -> onDone()
        }
    }

    AwareScaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        val user = state.user
        if (user == null || state.shouldLeave) return@AwareScaffold
        when (state.step) {
            GuestDataStep.QUESTION -> FooterScreen(
                padding,
                footer = {
                    AwareButton(viewModel::onMoveClick, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.guest_data_move), textAlign = TextAlign.Center)
                    }
                    FilledTonalButton(onLater, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.guest_data_later))
                    }
                },
            ) { Question(user, state.data) }

            GuestDataStep.MOVING -> FooterScreen(padding, footer = {}) { Progress(state.doneCount) }

            GuestDataStep.DONE -> FooterScreen(
                padding,
                footer = {
                    AwareButton(onDone, Modifier.fillMaxWidth()) { Text(stringResource(R.string.guest_data_enter)) }
                },
                isCentered = true,
            ) { Done(state.data) }
        }
    }

    if (isLaterOpen) {
        ConfirmDialog(
            title = stringResource(R.string.guest_data_later_title),
            body = stringResource(R.string.guest_data_later_body),
            confirmLabel = stringResource(R.string.guest_data_later_confirm),
            dismissLabel = stringResource(R.string.action_back),
            onConfirm = {
                isLaterOpen = false
                onDone()
            },
            onDismiss = { isLaterOpen = false },
        )
    }
    if (state.hasConflict) {
        // Jedno wyjście: przenieść się teraz nie da, a potem można wrócić z panelu „Konto”.
        AlertDialog(
            onDismissRequest = onDone,
            title = { Text(stringResource(R.string.guest_data_conflict_title)) },
            text = { Text(stringResource(R.string.guest_data_conflict_body)) },
            confirmButton = { TextButton(onDone) { Text(stringResource(R.string.guest_data_enter)) } },
        )
    }
}

@Composable
private fun Title(title: String, body: String) {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        FormIntro(body)
    }
}

@Composable
private fun Question(user: User, data: GuestData) {
    Title(stringResource(R.string.guest_data_title), stringResource(R.string.guest_data_body))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        // Do góry, bo przy dużym tekście nazwa ma dwa wiersze, a awatary mają zostać na jednej wysokości.
        verticalAlignment = Alignment.Top,
    ) {
        Person(stringResource(R.string.account_guest)) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_person), contentDescription = null)
                }
            }
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            Modifier.padding(top = 16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Person(userName(user)) { UserAvatar(user, 56.dp) }
    }
    Kinds { kind ->
        Text(
            formatNumber(data.count(kind)),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
    FormIntro(stringResource(R.string.guest_data_note))
}

@Composable
private fun Person(name: String, avatar: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        avatar()
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Progress(doneCount: Int) {
    Title(stringResource(R.string.guest_data_moving), stringResource(R.string.guest_data_moving_body))
    val progress by animateFloatAsState(doneCount / GuestDataKind.entries.size.toFloat())
    LinearProgressIndicator({ progress }, Modifier.fillMaxWidth())
    Kinds { kind ->
        val isDone = kind.ordinal < doneCount
        val color = if (isDone) AwareColors.success else MaterialTheme.colorScheme.onSurfaceVariant
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(if (isDone) R.drawable.ic_check else R.drawable.ic_timer),
                contentDescription = null,
                Modifier.size(16.dp),
                tint = color,
            )
            Text(
                stringResource(if (isDone) R.string.guest_data_kind_done else R.string.guest_data_kind_waiting),
                style = MaterialTheme.typography.bodyMedium,
                color = color,
            )
        }
    }
}

@Composable
private fun Kinds(value: @Composable (GuestDataKind) -> Unit) {
    AwareSection {
        GuestDataKind.entries.forEach { kind ->
            if (kind.ordinal > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(kind.icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(kind.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                value(kind)
            }
        }
    }
}

@Composable
private fun Done(data: GuestData) {
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Ten sam znak co przy dniu z treningiem na Starcie.
        Surface(Modifier.padding(bottom = 12.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.padding(20.dp).size(48.dp))
        }
        Text(
            stringResource(R.string.guest_data_done_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.guest_data_done_body, movedText(data)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** „14 treningów, 3 plany i 6 pomiarów”; tego, czego gość nie miał, nie wymienia. */
@Composable
private fun movedText(data: GuestData): String {
    val parts = GuestDataKind.entries.map { it to data.count(it) }.filter { it.second > 0 }
        .map { (kind, count) -> pluralStringResource(kind.plural, count, count) }
    return if (parts.size < 2) {
        parts.joinToString()
    } else {
        stringResource(R.string.list_and, parts.dropLast(1).joinToString(), parts.last())
    }
}

private fun GuestData.count(kind: GuestDataKind): Int = when (kind) {
    GuestDataKind.WORKOUTS -> workoutCount
    GuestDataKind.SYSTEMS -> systemCount
    GuestDataKind.PLANS -> planCount
    GuestDataKind.EXERCISES -> exerciseCount
    GuestDataKind.MEASUREMENTS -> measurementCount
}

@get:DrawableRes
private val GuestDataKind.icon: Int
    get() = when (this) {
        GuestDataKind.WORKOUTS -> R.drawable.ic_nav_training
        GuestDataKind.SYSTEMS -> R.drawable.ic_folder
        GuestDataKind.PLANS -> R.drawable.ic_calendar
        GuestDataKind.EXERCISES -> R.drawable.ic_book
        GuestDataKind.MEASUREMENTS -> R.drawable.ic_ruler
    }

@get:StringRes
private val GuestDataKind.label: Int
    get() = when (this) {
        GuestDataKind.WORKOUTS -> R.string.guest_data_workouts
        GuestDataKind.SYSTEMS -> R.string.guest_data_systems
        GuestDataKind.PLANS -> R.string.guest_data_plans
        GuestDataKind.EXERCISES -> R.string.guest_data_exercises
        GuestDataKind.MEASUREMENTS -> R.string.guest_data_measurements
    }

@get:PluralsRes
private val GuestDataKind.plural: Int
    get() = when (this) {
        GuestDataKind.WORKOUTS -> R.plurals.workout_count
        GuestDataKind.SYSTEMS -> R.plurals.system_count
        GuestDataKind.PLANS -> R.plurals.plan_count
        GuestDataKind.EXERCISES -> R.plurals.own_exercise_count
        GuestDataKind.MEASUREMENTS -> R.plurals.measurement_count
    }
