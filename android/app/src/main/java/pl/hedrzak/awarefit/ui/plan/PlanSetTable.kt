package pl.hedrzak.awarefit.ui.plan

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.hasRepsError
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.ui.component.BUTTON_WIDTH
import pl.hedrzak.awarefit.ui.component.CELL_GAP
import pl.hedrzak.awarefit.ui.component.CellRow
import pl.hedrzak.awarefit.ui.component.ErrorText
import pl.hedrzak.awarefit.ui.component.HeaderText
import pl.hedrzak.awarefit.ui.component.NUMBER_WEIGHT
import pl.hedrzak.awarefit.ui.component.SetValueField
import pl.hedrzak.awarefit.ui.format.acceptSetInput
import pl.hedrzak.awarefit.ui.format.inputText
import pl.hedrzak.awarefit.ui.format.withInput

/** Cel serii w planie. Ciężaru się nie planuje, więc kolumn „KG” tu nie ma. */
private enum class TargetField(val input: SetField, val read: (PlanSet) -> SetValues, val write: PlanSet.(SetValues) -> PlanSet) {
    DISTANCE(SetField.DISTANCE, { SetValues(distanceM = it.distanceM) }, { copy(distanceM = it.distanceM) }),
    TIME(SetField.TIME, { SetValues(durationSeconds = it.durationSeconds) }, { copy(durationSeconds = it.durationSeconds) }),
    REPS_MIN(SetField.REPS, { SetValues(reps = it.repsMin) }, { copy(repsMin = it.reps) }),
    REPS_MAX(SetField.REPS, { SetValues(reps = it.repsMax) }, { copy(repsMax = it.reps) }),
    RIR(SetField.RIR, { SetValues(rir = it.rir) }, { copy(rir = it.rir) }),
}

private val PlanExercise.targetFields: List<TargetField>
    get() = buildList {
        if (SetField.DISTANCE in logType.fields) add(TargetField.DISTANCE)
        if (SetField.TIME in logType.fields) add(TargetField.TIME)
        if (SetField.REPS in logType.fields) {
            add(TargetField.REPS_MIN)
            add(TargetField.REPS_MAX)
        }
        if (!isCardio) add(TargetField.RIR)
    }

private val DASH_WIDTH = 8.dp

/** Serie ćwiczenia w edytorze planu (I9, I10). Przy dużym tekście numer i kosz stoją nad polami. */
@Composable
fun PlanSetTable(
    exercise: PlanExercise,
    onSetChange: (setId: Long, change: (PlanSet) -> PlanSet) -> Unit,
    onSetDelete: (setId: Long) -> Unit,
    /** Seria z błędem wskazana przy zapisie. */
    invalidSetId: Long? = null,
    shouldRevealInvalid: Boolean = false,
    onRevealed: () -> Unit = {},
) {
    val fields = exercise.targetFields
    val isStacked = LocalDensity.current.fontScale >= 1.3f
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CELL_GAP)) {
        Header(exercise.logType, fields, isStacked)
        exercise.sets.forEachIndexed { index, set ->
            key(set.id) {
                val number = index + 1
                // Błąd po wyjściu z pól zakresu albo po próbie zapisu, a nie w połowie wpisywania „12”.
                var focusedReps by remember { mutableStateOf<TargetField?>(null) }
                val isErrorShown = set.hasRepsError && (focusedReps == null || set.id == invalidSetId)
                val cells: @Composable RowScope.() -> Unit = {
                    fields.forEach { field ->
                        if (field == TargetField.REPS_MAX) Dash()
                        val isReps = field.input == SetField.REPS
                        TargetCell(
                            logType = exercise.logType,
                            field = field,
                            set = set,
                            number = number,
                            isLast = field == fields.last(),
                            isError = isReps && isErrorShown,
                            onFocusChange = { isFocused ->
                                if (isReps && isFocused) focusedReps = field
                                if (!isFocused && focusedReps == field) focusedReps = null
                            },
                            onChange = { change -> onSetChange(set.id, change) },
                        )
                    }
                }
                if (isStacked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.set_number, number),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                        )
                        DeleteButton(number) { onSetDelete(set.id) }
                    }
                    CellRow(content = cells)
                } else {
                    CellRow {
                        Text(
                            number.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            // Numer jest w opisie każdego pola.
                            modifier = Modifier.weight(NUMBER_WEIGHT).clearAndSetSemantics {},
                        )
                        cells()
                        DeleteButton(number) { onSetDelete(set.id) }
                    }
                }
                if (isErrorShown) {
                    val requester = remember { BringIntoViewRequester() }
                    val shouldReveal = shouldRevealInvalid && set.id == invalidSetId
                    LaunchedEffect(shouldReveal) {
                        if (shouldReveal) {
                            requester.bringIntoView()
                            onRevealed()
                        }
                    }
                    Box(Modifier.bringIntoViewRequester(requester)) {
                        ErrorText(stringResource(R.string.plan_reps_error, number))
                    }
                }
            }
        }
    }
}

@Composable
private fun Dash() {
    Text(
        stringResource(R.string.value_missing),
        textAlign = TextAlign.Center,
        softWrap = false,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.width(DASH_WIDTH).clearAndSetSemantics {},
    )
}

@Composable
private fun DeleteButton(number: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painterResource(R.drawable.ic_delete),
            stringResource(R.string.set_delete, number),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Każde pole ma pełny opis dla czytnika, więc nagłówki czytnik pomija. */
@Composable
private fun Header(logType: LogType, fields: List<TargetField>, isStacked: Boolean) {
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isStacked) HeaderText(stringResource(R.string.set_column_number), Modifier.weight(NUMBER_WEIGHT))
        fields.forEach { field ->
            if (field == TargetField.REPS_MAX) Spacer(Modifier.width(DASH_WIDTH))
            HeaderText(stringResource(field.column(logType)), Modifier.weight(1f))
        }
        if (!isStacked) Spacer(Modifier.width(BUTTON_WIDTH))
    }
}

@StringRes
private fun TargetField.column(logType: LogType): Int = when (this) {
    TargetField.DISTANCE -> if (logType.isDistanceInKm) R.string.set_column_km else R.string.set_column_meters
    TargetField.TIME -> R.string.set_column_time
    TargetField.REPS_MIN -> R.string.plan_column_reps_min
    TargetField.REPS_MAX -> R.string.plan_column_reps_max
    TargetField.RIR -> R.string.set_column_rir
}

@StringRes
private fun TargetField.fieldName(logType: LogType): Int = when (this) {
    TargetField.DISTANCE -> if (logType.isDistanceInKm) R.string.set_field_km else R.string.set_field_meters
    TargetField.TIME -> R.string.set_field_time
    TargetField.REPS_MIN -> R.string.plan_field_reps_min
    TargetField.REPS_MAX -> R.string.plan_field_reps_max
    TargetField.RIR -> R.string.set_field_rir
}

@Composable
private fun RowScope.TargetCell(
    logType: LogType,
    field: TargetField,
    set: PlanSet,
    number: Int,
    isLast: Boolean,
    isError: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onChange: ((PlanSet) -> PlanSet) -> Unit,
) {
    val savedText = field.read(set).inputText(logType, field.input)
    var text by remember { mutableStateOf(TextFieldValue(savedText)) }
    SetValueField(
        value = text,
        onValueChange = { new ->
            val accepted = acceptSetInput(logType, field.input, text.text, new.text)
            val isChanged = accepted != text.text
            text = if (accepted == new.text) new else TextFieldValue(accepted, TextRange(accepted.length))
            if (isChanged) {
                onChange { with(field) { it.write(SetValues().withInput(logType, input, accepted)) } }
            }
        },
        savedText = savedText,
        onSavedTextChange = { text = TextFieldValue(savedText) },
        onBlur = {
            // „0:90” to 90 sekund, więc po wyjściu z pola widać „1:30”.
            val normalized = SetValues().withInput(logType, field.input, text.text).inputText(logType, field.input)
            if (normalized != text.text) text = TextFieldValue(normalized)
        },
        description = stringResource(R.string.set_field_description, number, stringResource(field.fieldName(logType))),
        // Cel jest nieobowiązkowy, więc puste pole pokazuje kreskę, a nie zero.
        placeholder = stringResource(R.string.value_missing),
        keyboardType = if (field == TargetField.DISTANCE && logType.isDistanceInKm) {
            KeyboardType.Decimal
        } else {
            KeyboardType.Number
        },
        isLast = isLast,
        modifier = Modifier.weight(1f).onFocusChanged { onFocusChange(it.isFocused) },
        isError = isError,
    )
}
