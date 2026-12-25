package pl.hedrzak.awarefit.ui.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R

/** „Usunięto serię” z przyciskiem „Cofnij”; [deleted] puste = nie ma czego przywracać. */
@Composable
fun <T : Any> UndoEffect(
    deleted: T?,
    message: String,
    snackbar: SnackbarHostState,
    onUndo: (T) -> Unit,
    onShown: (T) -> Unit,
) {
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(deleted) {
        if (deleted != null) {
            when (snackbar.showSnackbar(message, undo, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> onUndo(deleted)
                SnackbarResult.Dismissed -> onShown(deleted)
            }
        }
    }
}
