package pl.hedrzak.awarefit.ui.account

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.PasswordRule
import pl.hedrzak.awarefit.domain.validation.USERNAME_MAX
import pl.hedrzak.awarefit.domain.validation.UsernameError
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.FooterScreen
import pl.hedrzak.awarefit.ui.component.PasswordField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect

/** Nowe konto na tym urządzeniu (A4, A5). Resztę danych uzupełnia się w edycji profilu. */
@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onSignedIn: (SignedIn) -> Unit,
    onLoginClick: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = RegisterViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.signedIn) { state.signedIn?.let(onSignedIn) }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSubmit, viewModel::onSaveErrorDismiss)
    BackHandler(state.isLocked) {}

    AwareScaffold(
        topBar = { AwareTopBar(stringResource(R.string.register_title), navigationIcon = { BackButton(onBack, isEnabled = !state.isLocked) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        FooterScreen(
            padding,
            footer = {
                AccountLink(
                    stringResource(R.string.register_has_account),
                    stringResource(R.string.login_title),
                    !state.isLocked,
                    onLoginClick,
                )
            },
        ) {
            FormIntro(stringResource(R.string.register_intro))
            CountedTextField(
                value = viewModel.username,
                onValueChange = viewModel::onUsernameChange,
                label = stringResource(R.string.account_username_label),
                maxLength = USERNAME_MAX,
                hint = stringResource(R.string.username_format),
                error = usernameErrorText(state.usernameError),
                imeAction = ImeAction.Next,
                keyboard = UsernameKeyboard,
                shouldFocus = state.focus == RegisterField.USERNAME,
                onFocusHandled = viewModel::onFocusHandled,
                onLeft = viewModel::onUsernameLeft,
            )
            PasswordField(
                value = viewModel.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.account_password),
                hint = stringResource(R.string.password_hint),
                error = passwordErrorText(state.missingRules),
                shouldFocus = state.focus == RegisterField.PASSWORD,
                onFocusHandled = viewModel::onFocusHandled,
                onLeft = viewModel::onPasswordLeft,
            )
            PasswordField(
                value = viewModel.repeated,
                onValueChange = viewModel::onRepeatedChange,
                label = stringResource(R.string.register_repeat),
                error = if (state.isRepeatedWrong) stringResource(R.string.register_repeat_wrong) else null,
                onDone = viewModel::onSubmit,
                shouldFocus = state.focus == RegisterField.REPEATED,
                onFocusHandled = viewModel::onFocusHandled,
                onLeft = viewModel::onRepeatedLeft,
            )
            SubmitButton(stringResource(R.string.register_title), state.isBusy, viewModel::onSubmit)
        }
    }
}

@Composable
internal fun usernameErrorText(error: UsernameError?): String? = when (error) {
    UsernameError.FORMAT -> stringResource(R.string.username_format)
    UsernameError.TAKEN -> stringResource(R.string.username_taken)
    null -> null
}

/** Wymienia tylko to, czego jeszcze brakuje. */
@Composable
private fun passwordErrorText(missing: List<PasswordRule>): String? =
    if (missing.isEmpty()) null else stringResource(R.string.password_missing, missing.map { stringResource(it.label) }.joinToString())

@get:StringRes
private val PasswordRule.label: Int
    get() = when (this) {
        PasswordRule.LENGTH -> R.string.password_rule_length
        PasswordRule.LOWERCASE -> R.string.password_rule_lowercase
        PasswordRule.UPPERCASE -> R.string.password_rule_uppercase
        PasswordRule.DIGIT -> R.string.password_rule_digit
        PasswordRule.SPECIAL -> R.string.password_rule_special
    }
