package pl.hedrzak.awarefit.ui.component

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
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.isTimePartValid
import pl.hedrzak.awarefit.domain.validation.parseWorkoutDuration

/** Czas treningu w polach liczbowych: korekta stopera (M3) i edycja treningu (L7). */
@Composable
fun DurationDialog(title: String, body: String, initialSeconds: Long, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    fun part(value: Long) = value.toString().padStart(2, '0')
    var hours by rememberSaveable { mutableStateOf(part(initialSeconds / 3600)) }
    var minutes by rememberSaveable { mutableStateOf(part(initialSeconds / 60 % 60)) }
    var seconds by rememberSaveable { mutableStateOf(part(initialSeconds % 60)) }
    var isChecked by rememberSaveable { mutableStateOf(false) }
    val result = parseWorkoutDuration(hours, minutes, seconds)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(body)
                FieldRow(
                    fields = listOf(
                        { TimePartField(hours, { hours = it }, stringResource(R.string.time_hours), false, false, it) },
                        {
                            val isError = isChecked && !isTimePartValid(minutes)
                            TimePartField(minutes, { minutes = it }, stringResource(R.string.time_minutes), isError, false, it)
                        },
                        {
                            val isError = isChecked && !isTimePartValid(seconds)
                            TimePartField(seconds, { seconds = it }, stringResource(R.string.time_seconds), isError, true, it)
                        },
                    ),
                )
                if (isChecked && result == null) ErrorText(stringResource(R.string.timer_edit_error))
            }
        },
        confirmButton = {
            TextButton(
                // Przy tej samej wartości zapis cofnąłby stoper do chwili otwarcia okna.
                enabled = result != initialSeconds,
                onClick = { if (result == null) isChecked = true else onSave(result) },
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
