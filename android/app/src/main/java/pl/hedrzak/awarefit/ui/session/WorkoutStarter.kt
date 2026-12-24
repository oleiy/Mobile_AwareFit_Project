package pl.hedrzak.awarefit.ui.session

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect

/** Otwiera rozpoczęty trening, a gdy inny już trwa, pyta, co z nim zrobić. */
@Composable
fun WorkoutStarter(viewModel: WorkoutStartViewModel, onOpenSession: () -> Unit, snackbar: SnackbarHostState) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.shouldOpenSession) {
        if (state.shouldOpenSession) {
            onOpenSession()
            viewModel.onSessionOpened()
        }
    }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    if (state.isConflictOpen) {
        ConfirmDialog(
            title = stringResource(R.string.start_conflict_title),
            body = stringResource(R.string.start_conflict_body),
            confirmLabel = stringResource(R.string.start_conflict_replace),
            dismissLabel = stringResource(R.string.session_return),
            isDestructive = true,
            onConfirm = viewModel::onReplaceClick,
            onDismissClick = viewModel::onReturnClick,
            onDismiss = viewModel::onConflictDismiss,
        )
    }
}
