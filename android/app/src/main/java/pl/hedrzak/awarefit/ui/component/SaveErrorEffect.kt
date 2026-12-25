package pl.hedrzak.awarefit.ui.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R

/** Komunikat o nieudanym zapisie, zwykle z ponowieniem; wpisane dane zostają na ekranie. */
@Composable
fun SaveErrorEffect(hasError: Boolean, snackbar: SnackbarHostState, onRetry: (() -> Unit)?, onDismiss: () -> Unit) {
    val message = stringResource(R.string.save_error)
    val retry = stringResource(R.string.action_retry)
    LaunchedEffect(hasError) {
        if (hasError) {
            when (snackbar.showSnackbar(message, if (onRetry == null) null else retry)) {
                SnackbarResult.ActionPerformed -> onRetry?.invoke()
                SnackbarResult.Dismissed -> onDismiss()
            }
        }
    }
}
