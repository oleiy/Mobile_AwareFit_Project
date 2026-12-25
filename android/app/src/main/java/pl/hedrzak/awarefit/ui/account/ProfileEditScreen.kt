package pl.hedrzak.awarefit.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.Gender
import pl.hedrzak.awarefit.domain.validation.EMAIL_MAX
import pl.hedrzak.awarefit.domain.validation.EmailError
import pl.hedrzak.awarefit.domain.validation.PERSON_NAME_MAX
import pl.hedrzak.awarefit.domain.validation.USERNAME_MAX
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.PastDateDialog
import pl.hedrzak.awarefit.ui.component.PhotoErrorEffect
import pl.hedrzak.awarefit.ui.component.PickerField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.ViewToggle
import pl.hedrzak.awarefit.ui.component.rememberGuardedBack
import pl.hedrzak.awarefit.ui.format.formatLongDate

private val AVATAR_SIZE = 96.dp
private const val FIRST_BIRTH_YEAR = 1900
private val DEFAULT_BIRTH_MONTH = LocalDate.of(2000, 1, 1)

private val NameKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, autoCorrectEnabled = false)

/** Dane konta (K6–K8). Wymagana jest tylko nazwa użytkownika. */
@Composable
fun ProfileEditScreen(
    onBack: () -> Unit,
    viewModel: ProfileEditViewModel = viewModel(factory = ProfileEditViewModel.Factory),
    /** Tylko zdjęcie: zapisuje się poza formularzem. */
    account: AccountViewModel = viewModel(factory = AccountViewModel.Factory),
) {
    val accountState by account.uiState.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val onGuardedBack = rememberGuardedBack(viewModel.hasChanges && !state.isSaved, onBack)
    val focusManager = LocalFocusManager.current
    var isDateOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)
    PhotoErrorEffect(accountState.hasPhotoError, snackbar, account::onPhotoErrorDismiss)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.profile_edit),
                navigationIcon = {
                    IconButton(onClick = onGuardedBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                    }
                },
                actions = {
                    Button(viewModel::onSave, Modifier.padding(horizontal = 8.dp), enabled = viewModel.hasChanges) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) return@AwareScaffold
        val form = viewModel.form
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            accountState.user?.let { user ->
                Box(Modifier.align(Alignment.CenterHorizontally)) { ProfilePhotoButton(user, AVATAR_SIZE, account) }
            }
            CountedTextField(
                value = form.username,
                onValueChange = viewModel::onUsernameChange,
                label = stringResource(R.string.profile_username_required),
                maxLength = USERNAME_MAX,
                hint = stringResource(R.string.username_format),
                error = usernameErrorText(state.usernameError),
                imeAction = ImeAction.Next,
                keyboard = UsernameKeyboard,
                shouldFocus = state.focus == ProfileField.USERNAME,
                onFocusHandled = viewModel::onFocusHandled,
                onLeft = viewModel::onUsernameLeft,
            )
            CountedTextField(
                value = form.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.profile_email),
                maxLength = EMAIL_MAX,
                error = when (state.emailError) {
                    EmailError.FORMAT -> stringResource(R.string.email_format)
                    EmailError.TAKEN -> stringResource(R.string.email_taken)
                    null -> null
                },
                imeAction = ImeAction.Next,
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
                shouldFocus = state.focus == ProfileField.EMAIL,
                onFocusHandled = viewModel::onFocusHandled,
                onLeft = viewModel::onEmailLeft,
            )
            CountedTextField(
                value = form.firstName,
                onValueChange = viewModel::onFirstNameChange,
                label = stringResource(R.string.profile_first_name),
                maxLength = PERSON_NAME_MAX,
                imeAction = ImeAction.Next,
                keyboard = NameKeyboard,
            )
            CountedTextField(
                value = form.lastName,
                onValueChange = viewModel::onLastNameChange,
                label = stringResource(R.string.profile_last_name),
                maxLength = PERSON_NAME_MAX,
                keyboard = NameKeyboard,
            )
            PickerField(
                value = form.birthDate?.let(::formatLongDate) ?: stringResource(R.string.profile_not_given),
                label = stringResource(R.string.profile_birth_date),
                icon = R.drawable.ic_calendar,
                onClick = {
                    focusManager.clearFocus()
                    isDateOpen = true
                },
            )
            Column {
                Text(
                    stringResource(R.string.profile_gender),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
                ViewToggle(
                    options = Gender.entries.map { it to stringResource(it.label) } +
                        (null to stringResource(R.string.profile_not_given)),
                    selected = form.gender,
                    onSelect = viewModel::onGenderChange,
                )
            }
        }
    }

    if (isDateOpen) {
        val birthDate = viewModel.form.birthDate
        fun select(value: LocalDate?) {
            viewModel.onBirthDateChange(value)
            isDateOpen = false
        }
        PastDateDialog(
            initial = birthDate,
            onSave = ::select,
            onDismiss = { isDateOpen = false },
            firstYear = FIRST_BIRTH_YEAR,
            startMonth = birthDate ?: DEFAULT_BIRTH_MONTH,
            onClear = birthDate?.let { { select(null) } },
        )
    }
}
