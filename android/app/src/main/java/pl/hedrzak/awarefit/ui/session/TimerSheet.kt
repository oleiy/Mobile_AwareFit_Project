package pl.hedrzak.awarefit.ui.session

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.isTimePartValid
import pl.hedrzak.awarefit.domain.validation.parseWorkoutDuration
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.TimePartField
import pl.hedrzak.awarefit.ui.component.TimePartRow
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.format.formatStopwatch
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Stoper treningu (M1, M2). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerSheet(viewModel: SessionViewModel, isPaused: Boolean, onEditClick: (elapsed: Long) -> Unit, onDismiss: () -> Unit) {
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.timer_title), onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = colors.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = if (isPaused) colors.onSecondaryContainer else AwareColors.success
                    Icon(
                        painterResource(if (isPaused) R.drawable.ic_pause else R.drawable.ic_play),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        stringResource(if (isPaused) R.string.timer_paused else R.string.timer_running),
                        style = MaterialTheme.typography.labelLarge,
                        color = tint,
                    )
                }
            }
            val time = formatStopwatch(elapsed)
            TimeText(
                time,
                description = time,
                style = MaterialTheme.typography.displayMedium.copy(
                    color = if (isPaused) colors.onSurfaceVariant else colors.onSurface,
                ),
                modifier = Modifier.padding(vertical = 16.dp),
            )
            AwareButton(onClick = { viewModel.onTimerToggle(isRunning = isPaused) }, modifier = Modifier.fillMaxWidth()) {
                IconLabel(
                    if (isPaused) R.drawable.ic_play else R.drawable.ic_pause,
                    stringResource(if (isPaused) R.string.timer_resume else R.string.timer_pause),
                )
            }
            FilledTonalButton(
                onClick = { onEditClick(elapsed) },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                IconLabel(R.drawable.ic_edit, stringResource(R.string.timer_edit))
            }
        }
    }
}

/** Ikona z podpisem w przycisku. */
@Composable
fun RowScope.IconLabel(@DrawableRes icon: Int, text: String) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
    Text(text, Modifier.padding(start = ButtonDefaults.IconSpacing))
}

/** Korekta czasu treningu (M3). */
@Composable
fun TimerEditDialog(initialSeconds: Long, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    fun part(value: Long) = value.toString().padStart(2, '0')
    var hours by rememberSaveable { mutableStateOf(part(initialSeconds / 3600)) }
    var minutes by rememberSaveable { mutableStateOf(part(initialSeconds / 60 % 60)) }
    var seconds by rememberSaveable { mutableStateOf(part(initialSeconds % 60)) }
    var isChecked by rememberSaveable { mutableStateOf(false) }
    val result = parseWorkoutDuration(hours, minutes, seconds)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.timer_edit_body))
                TimePartRow(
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

/** Błąd wspólny dla kilku pól obok siebie. */
@Composable
fun ErrorText(text: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val error = MaterialTheme.colorScheme.error
        Icon(painterResource(R.drawable.ic_error), contentDescription = null, Modifier.size(18.dp), tint = error)
        Text(text, style = MaterialTheme.typography.bodySmall, color = error)
    }
}
