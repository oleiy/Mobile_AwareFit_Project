package pl.hedrzak.awarefit.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R

/** Pytanie z dwiema odpowiedziami. Akcja niszcząca ma kolor błędu i ikonę. */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = stringResource(R.string.action_cancel),
    /** Gdy przycisk po lewej robi coś innego niż samo zamknięcie okna. */
    onDismissClick: () -> Unit = onDismiss,
    isDestructive: Boolean = false,
    @DrawableRes icon: Int? = null,
) {
    val errorColor = MaterialTheme.colorScheme.error
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = icon?.let { { Icon(painterResource(it), contentDescription = null) } },
        iconContentColor = if (isDestructive) errorColor else MaterialTheme.colorScheme.secondary,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.textButtonColors(contentColor = errorColor)
                } else {
                    ButtonDefaults.textButtonColors()
                },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismissClick) { Text(dismissLabel) } },
    )
}
