package pl.hedrzak.awarefit.ui.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/** Potwierdza zapis zrobiony na ekranie, który już się zamknął. */
@Composable
fun SavedMessageEffect(isSaved: Boolean, message: String, snackbar: SnackbarHostState, onShown: () -> Unit) {
    LaunchedEffect(isSaved) {
        if (isSaved) {
            snackbar.showSnackbar(message)
            onShown()
        }
    }
}
