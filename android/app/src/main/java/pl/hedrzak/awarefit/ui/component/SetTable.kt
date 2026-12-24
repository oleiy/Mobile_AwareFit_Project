package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedIconToggleButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.ui.format.acceptSetInput
import pl.hedrzak.awarefit.ui.format.inputText
import pl.hedrzak.awarefit.ui.format.withInput

/** Cel dotyku ✓ i przycisku znaku; nagłówki zostawiają nad nimi tyle samo miejsca. */
private val BUTTON_WIDTH = 48.dp
private val CELL_GAP = 4.dp
private const val NUMBER_WEIGHT = 0.7f

private val SetField.weight: Float
    get() = when (this) {
        SetField.WEIGHT -> 1.25f
        SetField.LOAD -> 1.25f
        SetField.REPS -> 1f
        SetField.TIME -> 1.35f
        SetField.DISTANCE -> 1.25f
        SetField.RIR -> 1f
    }

/** Pole, do którego ma przejść kursor. */
data class SetFocus(val setId: Long, val field: SetField)

/** Akcje tabeli w trwającym treningu. */
class SetTableActions(
    val onValuesChange: (setId: Long, field: SetField, change: (SetValues) -> SetValues) -> Unit,
    val onConfirm: (setId: Long) -> Unit,
    val onReopen: (setId: Long) -> Unit,
    val onDelete: (setId: Long) -> Unit,
    val onFocusHandled: () -> Unit,
)

/**
 * Tabela serii. Kolumny wynikają z trybu ćwiczenia, a cardio nie ma RIR. Bez [actions] jest tylko do odczytu.
 * Przy dużym tekście lub wąskim ekranie numer serii i ✓ stoją nad polami, bo w jednym wierszu się nie mieszczą.
 */
@Composable
fun SetTable(
    exercise: WorkoutExercise,
    modifier: Modifier = Modifier,
    actions: SetTableActions? = null,
    focus: SetFocus? = null,
) {
    val logType = exercise.logType
    val sets = exercise.sets
    val fields = exercise.setFields
    // Na wąskim ekranie przycisk znaku zabrałby polom miejsce potrzebne na palec.
    val isTight = actions != null && SetField.LOAD in fields && LocalWindowInfo.current.containerDpSize.width < 400.dp
    val isStacked = LocalDensity.current.fontScale >= 1.3f || isTight
    // Kosz odsłania najwyżej jedna seria naraz.
    var openSetId by remember { mutableStateOf<Long?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CELL_GAP)) {
        Header(logType, fields, isStacked, hasButtons = actions != null)
        sets.forEachIndexed { index, set ->
            key(set.id) {
                val shape = MaterialTheme.shapes.small
                val rowModifier = Modifier
                    .fillMaxWidth()
                    // W odczycie wszystkie serie są zatwierdzone, więc wyróżnienie nic by nie mówiło.
                    .then(
                        if (actions != null && set.isDone) {
                            Modifier.background(MaterialTheme.colorScheme.secondaryContainer, shape)
                        } else {
                            Modifier
                        },
                    )
                val cells: @Composable RowScope.() -> Unit = {
                    fields.forEach { field ->
                        if (actions != null && !set.isDone) {
                            EditableCell(
                                logType = logType,
                                field = field,
                                set = set,
                                number = index + 1,
                                // Nowa seria z asystą zaczyna od znaku poprzedniej.
                                isAssistByDefault = sets.take(index).lastOrNull()?.values?.assistKg != null,
                                hasFocus = focus == SetFocus(set.id, field),
                                isLast = field == fields.last(),
                                actions = actions,
                            )
                        } else {
                            // Pod przyciskiem znaku z niezatwierdzonych serii, żeby kolumny się zgadzały.
                            if (actions != null && field == SetField.LOAD) Spacer(Modifier.width(BUTTON_WIDTH))
                            ValueCell(logType, field, set.values, index + 1)
                        }
                    }
                }
                val check: @Composable () -> Unit = {
                    if (actions != null) CheckButton(set, index + 1, actions)
                }
                val number: @Composable (String, Alignment, Modifier) -> Unit = { text, alignment, numberModifier ->
                    SetNumber(text, index + 1, actions?.let { { it.onDelete(set.id) } }, alignment, numberModifier)
                }
                val row = @Composable {
                    if (isStacked) {
                        Column(rowModifier) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                number(
                                    stringResource(R.string.set_number, index + 1),
                                    Alignment.CenterStart,
                                    Modifier.weight(1f),
                                )
                                check()
                            }
                            CellRow(cells)
                        }
                    } else {
                        CellRow(modifier = rowModifier) {
                            number((index + 1).toString(), Alignment.Center, Modifier.weight(NUMBER_WEIGHT))
                            cells()
                            check()
                        }
                    }
                }
                if (actions == null) {
                    row()
                } else {
                    SwipeToDelete(
                        isOpen = openSetId == set.id,
                        onOpenChange = { isOpen ->
                            if (isOpen) openSetId = set.id else if (openSetId == set.id) openSetId = null
                        },
                        onDelete = { actions.onDelete(set.id) },
                        deleteLabel = stringResource(R.string.set_delete, index + 1),
                        content = row,
                    )
                }
            }
        }
    }
}

/** Numer serii. W trwającym treningu otwiera menu z usuwaniem, dla osób, które nie przesuną wiersza palcem. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetNumber(
    text: String,
    number: Int,
    onDelete: (() -> Unit)?,
    alignment: Alignment,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.set_number, number)
    val label = @Composable {
        Text(text, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium)
    }
    if (onDelete == null) {
        Box(modifier.semantics { contentDescription = description }, contentAlignment = alignment) { label() }
        return
    }
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    onClickLabel = stringResource(R.string.set_options),
                    role = Role.Button,
                    onClick = { isOpen = true },
                )
                .semantics { contentDescription = description },
            contentAlignment = alignment,
        ) {
            Box(Modifier.padding(start = if (alignment == Alignment.CenterStart) 8.dp else 0.dp)) { label() }
        }
        DropdownMenuPopup(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            DropdownMenuGroup(MenuDefaults.groupShapes(), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                val error = MaterialTheme.colorScheme.error
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.set_delete, number)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
                    colors = MenuDefaults.itemColors(textColor = error, leadingIconColor = error),
                    onClick = {
                        isOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun CellRow(content: @Composable RowScope.() -> Unit) = CellRow(Modifier.fillMaxWidth(), content)

@Composable
private fun CellRow(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Każde pole ma pełny opis dla czytnika, więc nagłówki czytnik pomija. */
@Composable
private fun Header(logType: LogType, fields: List<SetField>, isStacked: Boolean, hasButtons: Boolean) {
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isStacked) HeaderText(stringResource(R.string.set_column_number), Modifier.weight(NUMBER_WEIGHT))
        fields.forEach { field ->
            if (hasButtons && field == SetField.LOAD) Spacer(Modifier.width(BUTTON_WIDTH))
            HeaderText(
                stringResource(
                    when (field) {
                        SetField.WEIGHT -> R.string.set_column_weight
                        SetField.LOAD -> R.string.set_column_load
                        SetField.REPS -> R.string.set_column_reps
                        SetField.TIME -> R.string.set_column_time
                        SetField.DISTANCE ->
                            if (logType.isDistanceInKm) R.string.set_column_km else R.string.set_column_meters
                        SetField.RIR -> R.string.set_column_rir
                    },
                ),
                Modifier.weight(field.weight),
            )
        }
        if (!isStacked && hasButtons) Spacer(Modifier.width(BUTTON_WIDTH))
    }
}

@Composable
private fun HeaderText(text: String, modifier: Modifier) {
    val style = MaterialTheme.typography.labelMedium
    // Bez zawijania: przy dużym tekście słowo się zmniejsza, zamiast łamać w środku.
    Text(
        text,
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
        modifier = modifier,
    )
}

@Composable
private fun fieldName(logType: LogType, field: SetField, isAssist: Boolean): String = stringResource(
    when (field) {
        SetField.WEIGHT -> R.string.set_field_weight
        SetField.LOAD -> if (isAssist) R.string.set_field_assist else R.string.set_field_added
        SetField.REPS -> R.string.set_field_reps
        SetField.TIME -> R.string.set_field_time
        SetField.DISTANCE -> if (logType.isDistanceInKm) R.string.set_field_km else R.string.set_field_meters
        SetField.RIR -> R.string.set_field_rir
    },
)

@Composable
private fun RowScope.ValueCell(logType: LogType, field: SetField, values: SetValues, number: Int) {
    val input = values.inputText(logType, field)
    val isAssist = field == SetField.LOAD && values.assistKg != null
    val sign = when {
        field != SetField.LOAD || input.isEmpty() || input == "0" -> ""
        isAssist -> stringResource(R.string.set_minus)
        else -> stringResource(R.string.set_plus)
    }
    val description = stringResource(
        R.string.set_value_description,
        number,
        fieldName(logType, field, isAssist),
        input.ifEmpty { stringResource(R.string.value_missing_word) },
    )
    Text(
        if (input.isEmpty()) stringResource(R.string.value_missing) else sign + input,
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(field.weight).clearAndSetSemantics { contentDescription = description },
    )
}

@Composable
private fun RowScope.EditableCell(
    logType: LogType,
    field: SetField,
    set: WorkoutSet,
    number: Int,
    isAssistByDefault: Boolean,
    hasFocus: Boolean,
    isLast: Boolean,
    actions: SetTableActions,
) {
    val saved = set.values
    // Bez rememberSaveable: jedynym źródłem jest baza, a zapamiętany tekst mógłby być starszy od niej.
    val savedText = saved.inputText(logType, field)
    var text by remember { mutableStateOf(TextFieldValue(savedText)) }
    var isAssist by remember {
        mutableStateOf(saved.assistKg != null || saved.weightKg == null && isAssistByDefault)
    }
    fun save() {
        val value = text.text
        val assist = isAssist
        actions.onValuesChange(set.id, field) { it.withInput(logType, field, value, assist) }
    }

    if (field == SetField.LOAD) {
        // Klawiatura liczbowa zwykle nie ma minusa, dlatego znak zmienia przycisk.
        FilledTonalIconButton(
            onClick = {
                isAssist = !isAssist
                save()
            },
        ) {
            Icon(
                painterResource(if (isAssist) R.drawable.ic_remove else R.drawable.ic_add),
                stringResource(if (isAssist) R.string.set_switch_to_added else R.string.set_switch_to_assist, number),
            )
        }
    }
    SetValueField(
        value = text,
        onValueChange = { new ->
            val accepted = acceptSetInput(logType, field, text.text, new.text)
            val isChanged = accepted != text.text
            text = if (accepted == new.text) {
                new
            } else {
                TextFieldValue(accepted, TextRange(accepted.length))
            }
            if (isChanged) save()
        },
        savedText = savedText,
        onSavedTextChange = {
            text = TextFieldValue(savedText)
            if (saved.assistKg != null || saved.weightKg != null) isAssist = saved.assistKg != null
        },
        onBlur = {
            // „0:90” zapisuje się jako 90 sekund, więc po wyjściu z pola widać „1:30”.
            val normalized = SetValues().withInput(logType, field, text.text).inputText(logType, field)
            if (normalized != text.text) text = TextFieldValue(normalized)
        },
        description = stringResource(R.string.set_field_description, number, fieldName(logType, field, isAssist)),
        placeholder = stringResource(
            when (field) {
                SetField.TIME -> R.string.set_hint_time
                // Zero w RIR to prawdziwa wartość, więc podpowiedzią nie może być liczba.
                SetField.RIR -> R.string.value_missing
                else -> R.string.set_hint_number
            },
        ),
        keyboardType = when (field) {
            SetField.WEIGHT, SetField.LOAD -> KeyboardType.Decimal
            SetField.DISTANCE -> if (logType.isDistanceInKm) KeyboardType.Decimal else KeyboardType.Number
            else -> KeyboardType.Number
        },
        isLast = isLast,
        hasFocus = hasFocus,
        onFocusHandled = actions.onFocusHandled,
        modifier = Modifier.weight(field.weight),
    )
}

@Composable
private fun SetValueField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    savedText: String,
    /** Baza ma inną wartość niż przy ostatnim odczycie, a pole nie jest właśnie edytowane. */
    onSavedTextChange: () -> Unit,
    onBlur: () -> Unit,
    description: String,
    placeholder: String,
    keyboardType: KeyboardType,
    isLast: Boolean,
    hasFocus: Boolean,
    onFocusHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    val requester = remember { FocusRequester() }
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    var wasFocused by remember { mutableStateOf(false) }

    LaunchedEffect(savedText) { if (!isFocused && savedText != value.text) onSavedTextChange() }
    LaunchedEffect(hasFocus) {
        if (hasFocus) {
            requester.requestFocus()
            onFocusHandled()
        }
    }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            // Dopiero po dotknięciu, które samo ustawia kursor.
            onValueChange(value.copy(selection = TextRange(0, value.text.length)))
        } else if (wasFocused) {
            onBlur()
        }
        wasFocused = isFocused
    }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        interactionSource = interaction,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        modifier = modifier.focusRequester(requester).semantics { contentDescription = description },
        decorationBox = { field ->
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .background(colors.surfaceContainerHigh, shape)
                    .border(
                        if (isFocused) 2.dp else 1.dp,
                        if (isFocused) colors.primary else colors.outline,
                        shape,
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (value.text.isEmpty()) {
                    // Ozdoba: czytnik zna pole z opisu, a podpowiedź nie jest wpisaną wartością.
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun CheckButton(set: WorkoutSet, number: Int, actions: SetTableActions) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.set_confirm, number)
    OutlinedIconToggleButton(
        checked = set.isDone,
        onCheckedChange = { if (it) actions.onConfirm(set.id) else actions.onReopen(set.id) },
        colors = IconButtonDefaults.outlinedIconToggleButtonColors(
            containerColor = Color.Transparent,
            contentColor = colors.onSurfaceVariant,
            checkedContainerColor = colors.primaryContainer,
            checkedContentColor = colors.onPrimaryContainer,
        ),
        border = if (set.isDone) null else BorderStroke(1.dp, colors.outline),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        // Fajka widać zawsze; zatwierdzenie odróżnia wypełnione koło, nie sam kolor ikony.
        Icon(painterResource(R.drawable.ic_check), contentDescription = null)
    }
}
