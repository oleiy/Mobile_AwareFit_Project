package pl.hedrzak.awarefit.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.NOTE_MAX
import pl.hedrzak.awarefit.ui.component.CountedTextField

/** Notatka do ćwiczenia (I11). Zmienioną zamyka tylko przycisk, żeby tekst nie przepadł. */
@Composable
fun NoteDialog(name: String, initialNote: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var note by rememberSaveable { mutableStateOf(initialNote) }
    val hasChanges = note.trim() != initialNote
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = !hasChanges, dismissOnClickOutside = !hasChanges),
        title = { Text(stringResource(R.string.plan_note)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                Text(name)
                CountedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = stringResource(R.string.plan_note),
                    maxLength = NOTE_MAX,
                    isSingleLine = false,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(note) }, enabled = hasChanges) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
