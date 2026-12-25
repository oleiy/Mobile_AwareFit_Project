package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.LocalTime
import pl.hedrzak.awarefit.R

/** Najwcześniejszy rok w kalendarzu; wcześniejszych treningów nikt nie wpisze. */
private const val FIRST_YEAR = 2000

/** Standardowe okno daty Material 3; dni po dzisiejszym są wyłączone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PastDateDialog(
    initial: LocalDate?,
    onSave: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    firstYear: Int = FIRST_YEAR,
    /** Miesiąc pokazany, gdy nic nie jest jeszcze wybrane. */
    startMonth: LocalDate = initial ?: LocalDate.now(),
    /** Dla dat nieobowiązkowych: usuwa wybraną. */
    onClear: (() -> Unit)? = null,
) {
    val today = remember { LocalDate.now() }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial?.toPickerMillis(),
        initialDisplayedMonthMillis = startMonth.toPickerMillis(),
        yearRange = minOf(firstYear, startMonth.year)..maxOf(today.year, startMonth.year),
        selectableDates = remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.toPickerDate().isAfter(today)
            }
        },
    )
    val colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onSave(it.toPickerDate()) } },
                enabled = state.selectedDateMillis != null,
            ) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = {
            // Bez wiersza oba przyciski rysowałyby się jeden na drugim.
            Row {
                if (onClear != null) TextButton(onClear) { Text(stringResource(R.string.date_clear)) }
                TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
        colors = colors,
    ) {
        DatePicker(state, Modifier.verticalScroll(rememberScrollState()), colors = colors, showModeToggle = false)
    }
}

/** Standardowe okno godziny Material 3, tarcza albo pola; zawsze 24 godziny. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeOfDayDialog(initial: LocalTime, onSave: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
    // Przy dużym tekście tarcza nie mieści się na ekranie.
    val isLarge = LocalDensity.current.fontScale >= 1.5f
    var isTyping by rememberSaveable { mutableStateOf(isLarge) }
    val mode = if (isTyping) TimePickerDisplayMode.Input else TimePickerDisplayMode.Picker
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { TimePickerDialogDefaults.Title(mode) },
        modeToggleButton = {
            if (!isLarge) TimePickerDialogDefaults.DisplayModeToggle({ isTyping = !isTyping }, mode)
        },
        confirmButton = {
            TextButton({ onSave(LocalTime.of(state.hour, state.minute)) }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        if (isTyping) TimeInput(state) else TimePicker(state)
    }
}
