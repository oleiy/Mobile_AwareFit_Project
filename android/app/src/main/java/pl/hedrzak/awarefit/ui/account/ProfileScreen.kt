package pl.hedrzak.awarefit.ui.account

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.Gender
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.InfoNote
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.PasswordField
import pl.hedrzak.awarefit.ui.component.PhotoErrorEffect
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SavedMessageEffect
import pl.hedrzak.awarefit.ui.component.UserAvatar
import pl.hedrzak.awarefit.ui.component.userDescription
import pl.hedrzak.awarefit.ui.component.userName
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.measurement.MeasurementsSection
import pl.hedrzak.awarefit.ui.measurement.MeasurementsViewModel

/** Profil konta (K1) albo gościa (K4), oba z ostatnimi pomiarami ciała. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onLoginClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onAccountLeft: () -> Unit,
    onAddMeasurementClick: () -> Unit,
    onMeasurementsClick: () -> Unit,
    isMeasurementSaved: Boolean,
    onMeasurementSavedShown: () -> Unit,
    viewModel: AccountViewModel = viewModel(factory = AccountViewModel.Factory),
    measurements: MeasurementsViewModel = viewModel(factory = MeasurementsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var isLogOutOpen by rememberSaveable { mutableStateOf(false) }
    var isDeleteOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.hasLeft) { if (state.hasLeft) onAccountLeft() }
    // Bez „Ponów”: usunięcie konta ponawia się tylko świadomie, tym samym przyciskiem co wcześniej.
    SaveErrorEffect(state.hasSaveError, snackbar, onRetry = null, viewModel::onSaveErrorDismiss)
    PhotoErrorEffect(state.hasPhotoError, snackbar, viewModel::onPhotoErrorDismiss)
    val history by measurements.history.collectAsStateWithLifecycle()
    SavedMessageEffect(isMeasurementSaved, stringResource(R.string.measurement_saved), snackbar, onMeasurementSavedShown)
    val user = state.user

    AwareScaffold(
        topBar = {
            AwareTopBar(
                stringResource(R.string.profile_title),
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (user?.isGuest == false) {
                        IconButton(onEditClick) {
                            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.profile_edit))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (user == null) return@AwareScaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (user.isGuest) {
                GuestDetails(user, onLoginClick, onRegisterClick)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                history?.let { MeasurementsSection(it, onAddMeasurementClick, onMeasurementsClick) }
                InfoNote(R.drawable.ic_info, stringResource(R.string.profile_guest_info))
            } else {
                AccountDetails(user, viewModel)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                history?.let { MeasurementsSection(it, onAddMeasurementClick, onMeasurementsClick) }
                FilledTonalButton({ isLogOutOpen = true }, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_logout, stringResource(R.string.logout))
                }
                TextButton(
                    { isDeleteOpen = true },
                    Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { IconLabel(R.drawable.ic_delete, stringResource(R.string.account_delete)) }
            }
        }
    }

    if (isLogOutOpen) {
        LogOutDialog(
            state.hasActiveSession,
            onConfirm = {
                isLogOutOpen = false
                viewModel.onLogOut()
            },
            onDismiss = { isLogOutOpen = false },
        )
    }
    // Po usunięciu konta okno znika od razu, a nie dopiero razem z ekranem.
    if (isDeleteOpen && user != null && !state.hasLeft) {
        DeleteAccountDialog(user, state, viewModel) {
            isDeleteOpen = false
            viewModel.onDeleteDismiss()
        }
    }
}

@Composable
private fun AccountDetails(user: User, viewModel: AccountViewModel) {
    AwareSection {
        UserHeader(user) { ProfilePhotoButton(user, AVATAR_SIZE, viewModel) }
        ProfileRow(R.string.profile_email, user.email)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ProfileRow(R.string.profile_gender, user.gender?.let { stringResource(it.label) })
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ProfileRow(R.string.profile_birth_date, user.birthDate?.let(::formatLongDate))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ProfileRow(R.string.profile_account, stringResource(R.string.profile_account_local))
    }
}

@Composable
private fun GuestDetails(user: User, onLoginClick: () -> Unit, onRegisterClick: () -> Unit) {
    AwareSection {
        UserHeader(user) { UserAvatar(user, AVATAR_SIZE, MaterialTheme.typography.headlineMedium) }
        ProfileRow(R.string.profile_account, stringResource(R.string.profile_account_none))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AwareButton(onLoginClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.login_title)) }
            FilledTonalButton(onRegisterClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.register_title)) }
        }
    }
}

@Composable
private fun UserHeader(user: User, avatar: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Column(Modifier.weight(1f)) {
            Text(
                userName(user),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                userDescription(user),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val AVATAR_SIZE = 72.dp

@Composable
private fun ProfileRow(@StringRes label: Int, value: String?) {
    Box(Modifier.padding(vertical = 4.dp).semantics(mergeDescendants = true) {}) {
        NameValueRow(
            name = {
                Text(
                    stringResource(label),
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(value ?: stringResource(R.string.profile_not_given), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@get:StringRes
internal val Gender.label: Int
    get() = when (this) {
        Gender.MALE -> R.string.profile_gender_male
        Gender.FEMALE -> R.string.profile_gender_female
    }

/** Usunięcia nie da się cofnąć, dlatego trzeba podać hasło (K10). */
@Composable
private fun DeleteAccountDialog(user: User, state: AccountUiState, viewModel: AccountViewModel, onDismiss: () -> Unit) {
    AlertDialog(
        // Zaczętego usuwania nie da się przerwać, więc okno nie może udawać, że „Anuluj” jeszcze działa.
        onDismissRequest = { if (!state.isDeleting) onDismiss() },
        icon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
        iconContentColor = MaterialTheme.colorScheme.error,
        title = { Text(stringResource(R.string.account_delete_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(stringResource(R.string.account_delete_body, user.username.orEmpty()))
                PasswordField(
                    value = viewModel.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = stringResource(R.string.account_password),
                    error = if (state.isPasswordWrong) stringResource(R.string.account_delete_wrong) else null,
                    // Klawiatura tylko się chowa: konta nie usuwa się przypadkowym „Gotowe”.
                    onDone = {},
                )
            }
        },
        confirmButton = {
            TextButton(
                viewModel::onDelete,
                enabled = viewModel.password.isNotEmpty() && !state.isDeleting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { BusyLabel(stringResource(R.string.account_delete), state.isDeleting) }
        },
        dismissButton = { TextButton(onDismiss, enabled = !state.isDeleting) { Text(stringResource(R.string.action_cancel)) } },
    )
}
