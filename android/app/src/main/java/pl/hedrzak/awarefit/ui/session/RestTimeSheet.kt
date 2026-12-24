package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.validation.parseRestSeconds
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.TimePartField
import pl.hedrzak.awarefit.ui.component.TimePartRow
import pl.hedrzak.awarefit.ui.format.formatDuration

private val PRESETS = listOf(30, 45, 60, 90, 120, 150, 180, 240, 300)

/** Domyślny czas przerwy ćwiczenia (M6). Gotowa wartość tylko wypełnia pola, zapisuje przycisk. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RestTimeSheet(name: String, initialSeconds: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    fun part(value: Int) = value.toString().padStart(2, '0')
    var minutes by rememberSaveable { mutableStateOf(part(initialSeconds / 60)) }
    var seconds by rememberSaveable { mutableStateOf(part(initialSeconds % 60)) }
    var isChecked by rememberSaveable { mutableStateOf(false) }
    val result = parseRestSeconds(minutes, seconds)
    val isError = isChecked && result == null
    val focusManager = LocalFocusManager.current

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.rest_time_title), onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.rest_time_subtitle, name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PRESETS.forEach { preset ->
                    val isSelected = result == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            focusManager.clearFocus()
                            minutes = part(preset / 60)
                            seconds = part(preset % 60)
                        },
                        label = { Text(formatDuration(preset.toLong())) },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else {
                            null
                        },
                    )
                }
            }
            Text(
                stringResource(R.string.rest_time_custom),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            TimePartRow(
                fields = listOf(
                    { TimePartField(minutes, { minutes = it }, stringResource(R.string.time_minutes), isError, false, it) },
                    { TimePartField(seconds, { seconds = it }, stringResource(R.string.time_seconds), isError, true, it) },
                ),
            )
            if (isError) {
                ErrorText(stringResource(R.string.rest_time_range))
            } else {
                Text(
                    stringResource(R.string.rest_time_range),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AwareButton(
                onClick = { if (result == null) isChecked = true else onSave(result) },
                enabled = result != initialSeconds,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.action_save)) }
        }
    }
}
