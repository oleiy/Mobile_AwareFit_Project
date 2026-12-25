package pl.hedrzak.awarefit.ui.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.USERNAME_MAX
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.FooterScreen
import pl.hedrzak.awarefit.ui.component.PasswordField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect

/** Nazwa użytkownika to nie zdanie: bez wielkiej litery na początku i bez poprawek słownika. */
internal val UsernameKeyboard = KeyboardOptions(autoCorrectEnabled = false)

/** Logowanie na konto z tego urządzenia (A2, A3). */
@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onSignedIn: (SignedIn) -> Unit,
    onRegisterClick: () -> Unit,
    onGuestClick: () -> Unit,
    snackbar: SnackbarHostState,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isRemembered by viewModel.isRemembered.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { state.signedIn?.let(onSignedIn) }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSubmit, viewModel::onSaveErrorDismiss)
    BackHandler(state.isLocked) {}

    AwareScaffold(
        topBar = { AwareTopBar(stringResource(R.string.login_title), navigationIcon = { BackButton(onBack, isEnabled = !state.isLocked) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        FooterScreen(
            padding,
            footer = {
                AccountLink(stringResource(R.string.login_no_account), stringResource(R.string.register_title), !state.isLocked, onRegisterClick)
                TextButton(onGuestClick, enabled = !state.isLocked) { Text(stringResource(R.string.account_continue_as_guest)) }
            },
        ) {
            FormIntro(stringResource(R.string.login_intro))
            CountedTextField(
                value = viewModel.username,
                onValueChange = viewModel::onUsernameChange,
                label = stringResource(R.string.account_username_label),
                maxLength = USERNAME_MAX,
                hasCounter = false,
                error = if (state.isUsernameMissing) stringResource(R.string.login_username_missing) else null,
                isError = state.isUsernameMissing || state.isWrong,
                imeAction = ImeAction.Next,
                keyboard = UsernameKeyboard,
            )
            PasswordField(
                value = viewModel.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.account_password),
                error = when {
                    state.isPasswordMissing -> stringResource(R.string.login_password_missing)
                    state.isWrong -> stringResource(R.string.login_wrong)
                    else -> null
                },
                onDone = viewModel::onSubmit,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(isRemembered, role = Role.Checkbox, onValueChange = viewModel::onRememberedChange)
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(isRemembered, onCheckedChange = null)
                Text(stringResource(R.string.login_remember), style = MaterialTheme.typography.bodyLarge)
            }
            SubmitButton(stringResource(R.string.login_title), state.isBusy, viewModel::onSubmit)
        }
    }
}

@Composable
internal fun FormIntro(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** W trakcie sprawdzania hasła zamiast napisu jest wskaźnik, a drugie dotknięcie nic nie robi. */
@Composable
internal fun SubmitButton(text: String, isBusy: Boolean, onClick: () -> Unit) {
    AwareButton(onClick, Modifier.fillMaxWidth(), enabled = !isBusy) {
        BusyLabel(text, isBusy)
    }
}

@Composable
internal fun BusyLabel(text: String, isBusy: Boolean) {
    if (isBusy) {
        CircularProgressIndicator(
            Modifier.size(20.dp).semantics { contentDescription = text },
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
        )
    } else {
        Text(text)
    }
}

/** „Nie masz konta? Utwórz konto”. */
@Composable
internal fun AccountLink(question: String, action: String, isEnabled: Boolean, onClick: () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        Text(question, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick, enabled = isEnabled) { Text(action) }
    }
}
