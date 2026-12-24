package pl.hedrzak.awarefit.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.NameError
import pl.hedrzak.awarefit.domain.validation.SYSTEM_DESCRIPTION_MAX
import pl.hedrzak.awarefit.domain.validation.SYSTEM_NAME_MAX
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.rememberGuardedBack

/** Nowy system (I1, I2) albo zmiana jego nazwy i opisu. */
@Composable
fun SystemEditScreen(
    onBack: () -> Unit,
    onSaved: (systemId: Long, isNew: Boolean) -> Unit,
    viewModel: SystemEditViewModel = viewModel(factory = SystemEditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val onGuardedBack = rememberGuardedBack(viewModel.hasChanges && state.savedId == null, onBack)

    LaunchedEffect(state.savedId) { state.savedId?.let { onSaved(it, viewModel.isNew) } }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)

    Scaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(if (viewModel.isNew) R.string.system_new else R.string.system_edit),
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
        if (state.isLoading) return@Scaffold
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
            CountedTextField(
                value = viewModel.name,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.system_name),
                maxLength = SYSTEM_NAME_MAX,
                hint = stringResource(R.string.system_name_hint),
                error = when (state.nameError) {
                    NameError.BLANK -> stringResource(R.string.system_name_blank)
                    NameError.TAKEN -> stringResource(R.string.system_name_taken)
                    null -> null
                },
                imeAction = ImeAction.Next,
                shouldFocus = state.shouldFocusName,
                onFocusHandled = viewModel::onNameFocusHandled,
                onLeft = viewModel::onNameLeft,
            )
            CountedTextField(
                value = viewModel.description,
                onValueChange = viewModel::onDescriptionChange,
                label = stringResource(R.string.system_description),
                maxLength = SYSTEM_DESCRIPTION_MAX,
                hint = stringResource(R.string.system_description_hint),
                isSingleLine = false,
            )
            if (viewModel.isNew) {
                AwareCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_folder),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(stringResource(R.string.system_info), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
