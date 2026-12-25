package pl.hedrzak.awarefit.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
    /** Przycisk po lewej porzuca zmiany. */
    isDismissDestructive: Boolean = false,
    @DrawableRes icon: Int? = null,
    /** Dodatkowy wybór pod treścią. */
    extra: (@Composable () -> Unit)? = null,
) {
    val errorColor = MaterialTheme.colorScheme.error
    val destructive = ButtonDefaults.textButtonColors(contentColor = errorColor)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = icon?.let { { Icon(painterResource(it), contentDescription = null) } },
        iconContentColor = if (isDestructive) errorColor else MaterialTheme.colorScheme.secondary,
        title = { Text(title) },
        text = {
            if (extra == null) {
                Text(body)
            } else {
                // Przy dużym tekście treść z wyborem jest wyższa niż okno.
                Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    Text(body)
                    extra()
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (isDestructive) destructive else ButtonDefaults.textButtonColors(),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissClick,
                colors = if (isDismissDestructive) destructive else ButtonDefaults.textButtonColors(),
            ) { Text(dismissLabel) }
        },
    )
}
