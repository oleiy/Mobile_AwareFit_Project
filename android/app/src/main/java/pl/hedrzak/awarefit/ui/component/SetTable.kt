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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.Layout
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.ui.format.acceptSetInput
import pl.hedrzak.awarefit.ui.format.inputText
import pl.hedrzak.awarefit.ui.format.withInput
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Cel dotyku ✓; nagłówki zostawiają nad nim tyle samo miejsca. */
internal val BUTTON_WIDTH = 48.dp
internal val CELL_GAP = 4.dp
internal const val NUMBER_WEIGHT = 0.7f
private const val PREVIOUS_WEIGHT = 1.5f
/** Obok „Poprzednio” numer serii jest węższy. */
private const val NARROW_NUMBER_WEIGHT = 0.65f
/** Na jedną jednostkę wagi kolumny; przy tej wartości kolumna mieści się na ekranie 360 dp. */
private val MIN_COLUMN_UNIT = 38.dp

/** Do odczytu numer serii stoi pod rysunkiem ćwiczenia ([SavedExerciseHeader]), a ostatnia kolumna pod jego menu. */
private val READ_EDGE_WIDTH = 48.dp

/** Numer i trzy wartości; przy mniejszej liczbie wartości ostatnie miejsca zostają puste. */
private const val READ_COLUMNS = 4

/** Część pola „± KG” zajęta przez przełącznik znaku. */
private val SIGN_WIDTH = 30.dp

/** Margines ekranu i karty po obu stronach tabeli. */
private val TABLE_MARGIN = 64.dp

private val SetField.weight: Float
    get() = when (this) {
        SetField.WEIGHT -> 1.25f
        // Szersze, bo mieści też przełącznik znaku.
        SetField.LOAD -> 1.6f
        SetField.REPS -> 1f
        SetField.TIME -> 1.35f
        SetField.DISTANCE -> 1.25f
        SetField.RIR -> 1f
    }

/** Pole, do którego ma przejść kursor. */
data class SetFocus(val setId: Long, val field: SetField)

/** Akcje tabeli, w której można pisać. */
class SetTableActions(
    val onValuesChange: (setId: Long, field: SetField, change: (SetValues) -> SetValues) -> Unit,
    val onDelete: (setId: Long) -> Unit,
    val onFocusHandled: () -> Unit,
    /** Puste = edycja zapisanego ćwiczenia (L4): każda seria ma pola, bez „Poprzednio” i ✓. */
    val session: SessionSetActions? = null,
)

/** Akcje, które ma tylko trwający trening. */
class SessionSetActions(
    val onConfirm: (setId: Long) -> Unit,
    val onReopen: (setId: Long) -> Unit,
    val onRecordClick: (setId: Long) -> Unit,
    /** Kursor wszedł do pola albo z niego wyszedł. */
    val onFocusChange: (field: SetFocus, isFocused: Boolean) -> Unit,
)

/**
 * Tabela serii. Kolumny wynikają z trybu ćwiczenia, a cardio nie ma RIR. Bez [actions] jest tylko do odczytu.
 * Wtedy nie ma też linii: serie trzymają razem równe kolumny i mały odstęp.
 * Przy dużym tekście numer serii i ✓ stoją nad polami, bo w jednym wierszu się nie mieszczą.
 */
@Composable
fun SetTable(
    exercise: WorkoutExercise,
    modifier: Modifier = Modifier,
    actions: SetTableActions? = null,
    focus: SetFocus? = null,
    /** Rekordy z tego treningu; ich serie mają puchar zamiast numeru. */
    records: List<PersonalRecord> = emptyList(),
    /** Niewypełnione pole, przez które nie udał się zapis. */
    invalid: SetFocus? = null,
) {
    val session = actions?.session
    val logType = exercise.logType
    val sets = exercise.sets
    val fields = exercise.setFields
    val screenWidth = LocalWindowInfo.current.containerDpSize.width
    val isStacked = LocalDensity.current.fontScale >= 1.3f
    // „Poprzednio” schodzi pod serię tylko przy dużym tekście i na bardzo wąskim ekranie.
    val hasPreviousColumn = session != null && !isStacked && run {
        val gaps = CELL_GAP * (fields.size + 2)
        val weights = NARROW_NUMBER_WEIGHT + PREVIOUS_WEIGHT + fields.sumOf { it.weight.toDouble() }.toFloat()
        (screenWidth - TABLE_MARGIN - BUTTON_WIDTH - gaps) / weights >= MIN_COLUMN_UNIT
    }
    val numberWeight = if (hasPreviousColumn) NARROW_NUMBER_WEIGHT else NUMBER_WEIGHT
    // Bez pól i przycisków nie ma celów dotyku, więc wiersze mogą być niższe.
    val rowHeight = if (actions == null) 32.dp else 48.dp
    // Kosz odsłania najwyżej jedna seria naraz.
    var openSetId by remember { mutableStateOf<Long?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (actions == null) 0.dp else CELL_GAP)) {
        Header(logType, fields, isStacked, hasPreviousColumn, numberWeight, isReadOnly = actions == null, hasButtons = session != null)
        sets.forEachIndexed { index, set ->
            key(set.id) {
                val recordFields = records.filter { it.setId == set.id }.flatMap { it.fields }
                val isRecord = recordFields.isNotEmpty()
                val rowModifier = Modifier.fillMaxWidth()
                val cells: @Composable RowScope.() -> Unit = {
                    fields.forEach { field ->
                        if (actions != null && (session == null || !set.isDone)) {
                            EditableCell(
                                logType = logType,
                                field = field,
                                set = set,
                                number = index + 1,
                                // Nowa seria z asystą zaczyna od znaku poprzedniej.
                                isAssistByDefault = sets.take(index).lastOrNull()?.values?.assistKg != null,
                                hasFocus = focus == SetFocus(set.id, field),
                                isError = invalid == SetFocus(set.id, field),
                                isLast = field == fields.last(),
                                actions = actions,
                            )
                        } else {
                            ValueCell(
                                logType,
                                field,
                                set.values,
                                index + 1,
                                isRecord = field in recordFields,
                                modifier = Modifier.weight(if (actions == null) 1f else field.weight),
                            )
                        }
                    }
                }
                val button: @Composable () -> Unit = {
                    if (session != null) CheckButton(set, index + 1, session)
                }
                val number: @Composable (String, Alignment, Modifier) -> Unit = { text, alignment, numberModifier ->
                    SetNumber(
                        text = text,
                        number = index + 1,
                        isRecord = isRecord,
                        // W osobnym wierszu puchar i numer mieszczą się razem.
                        showsBoth = isStacked,
                        onDelete = actions?.let { { it.onDelete(set.id) } },
                        onRecordClick = session?.let { { it.onRecordClick(set.id) } },
                        alignment = alignment,
                        modifier = numberModifier,
                    )
                }
                val previousLine: @Composable () -> Unit = {
                    if (session != null && !hasPreviousColumn) {
                        PreviousText(
                            stringResource(R.string.set_previous, previousText(logType, set.previous)),
                            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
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
                                button()
                            }
                            CellRow(minHeight = rowHeight, content = cells)
                            previousLine()
                        }
                    } else if (actions == null) {
                        ReadRow(Modifier.heightIn(min = rowHeight)) {
                            number((index + 1).toString(), Alignment.Center, Modifier)
                            fields.forEach { ValueCell(logType, it, set.values, index + 1, isRecord = it in recordFields) }
                        }
                    } else {
                        Column(rowModifier) {
                            CellRow(minHeight = rowHeight) {
                                number((index + 1).toString(), Alignment.Center, Modifier.weight(numberWeight))
                                if (hasPreviousColumn) {
                                    PreviousCell(previousText(logType, set.previous), Modifier.weight(PREVIOUS_WEIGHT))
                                }
                                cells()
                                button()
                            }
                            previousLine()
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
                        // Na bardzo wąskim ekranie pod polami stoi „Poprzednio”, a kosz ma być na ich wysokości.
                        buttonAlignment = if (isStacked) Alignment.Center else Alignment.TopEnd,
                        content = row,
                    )
                    val field = invalid?.takeIf { it.setId == set.id }?.field
                    if (field != null) {
                        ErrorText(stringResource(R.string.sets_edit_missing, index + 1, fieldName(logType, field, isAssist = false)))
                    }
                }
            }
        }
    }
}

/** Numer serii. Tam, gdzie można pisać, otwiera menu z usuwaniem, dla osób, które nie przesuną wiersza palcem. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SetNumber(
    text: String,
    number: Int,
    isRecord: Boolean,
    showsBoth: Boolean,
    onDelete: (() -> Unit)?,
    onRecordClick: (() -> Unit)?,
    alignment: Alignment,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(if (isRecord) R.string.record_set_number else R.string.set_number, number)
    val label = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isRecord) {
                Icon(
                    painterResource(R.drawable.ic_trophy),
                    contentDescription = null,
                    Modifier.size(20.dp),
                    tint = AwareColors.record,
                )
            }
            if (!isRecord || showsBoth) {
                Text(
                    text,
                    Modifier.clearAndSetSemantics {},
                    style = if (onDelete == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                    color = if (onDelete == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                )
            }
        }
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
                if (isRecord && onRecordClick != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.record_set_details)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_trophy), contentDescription = null) },
                        onClick = {
                            isOpen = false
                            onRecordClick()
                        },
                    )
                }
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

/** Kolumna „Poprzednio”; czytnik dostaje pełne zdanie, bo nagłówki pomija. */
@Composable
private fun PreviousCell(text: String, modifier: Modifier) {
    val description = stringResource(R.string.set_previous, text)
    val style = MaterialTheme.typography.bodySmall
    // Jeden wiersz, np. „72,5kg × 7”; gdy się nie mieści, tekst się zmniejsza.
    Text(
        text.replace("\u00A0kg", "kg"),
        style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.75f, maxFontSize = style.fontSize),
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    )
}

@Composable
private fun PreviousText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
internal fun CellRow(minHeight: Dp = 48.dp, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = minHeight),
        horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Wiersz tabeli do odczytu: środki wszystkich kolumn, także numeru, są w równych odstępach, takich samych przy każdym ćwiczeniu. */
@Composable
private fun ReadRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { measurables, constraints ->
        val edge = READ_EDGE_WIDTH.roundToPx()
        val step = (constraints.maxWidth - edge) / (READ_COLUMNS - 1)
        val cells = measurables.mapIndexed { index, cell ->
            cell.measure(Constraints(maxWidth = if (index == 0 || index == READ_COLUMNS - 1) edge else step))
        }
        val height = maxOf(constraints.minHeight, cells.maxOf { it.height })
        layout(constraints.maxWidth, height) {
            cells.forEachIndexed { index, cell ->
                cell.placeRelative(edge / 2 + index * step - cell.width / 2, (height - cell.height) / 2)
            }
        }
    }
}

/** Każde pole ma pełny opis dla czytnika, więc nagłówki czytnik pomija. */
@Composable
private fun Header(
    logType: LogType,
    fields: List<SetField>,
    isStacked: Boolean,
    hasPreviousColumn: Boolean,
    numberWeight: Float,
    isReadOnly: Boolean,
    hasButtons: Boolean,
) {
    val label: @Composable (SetField, Modifier) -> Unit = { field, modifier ->
        HeaderText(
            stringResource(
                when (field) {
                    SetField.WEIGHT -> R.string.set_column_weight
                    SetField.LOAD -> R.string.set_column_load
                    SetField.REPS -> R.string.set_column_reps
                    SetField.TIME -> R.string.set_column_time
                    SetField.DISTANCE -> if (logType.isDistanceInKm) R.string.set_column_km else R.string.set_column_meters
                    SetField.RIR -> R.string.set_column_rir
                },
            ),
            modifier,
        )
    }
    if (isReadOnly && !isStacked) {
        ReadRow(Modifier.clearAndSetSemantics {}) {
            HeaderText(stringResource(R.string.set_column_number), Modifier)
            fields.forEach { label(it, Modifier) }
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isStacked) HeaderText(stringResource(R.string.set_column_number), Modifier.weight(numberWeight))
        if (hasPreviousColumn) {
            HeaderText(stringResource(R.string.set_column_previous), Modifier.weight(PREVIOUS_WEIGHT))
        }
        fields.forEach { label(it, Modifier.weight(if (isReadOnly) 1f else it.weight)) }
        if (!isStacked && hasButtons) Spacer(Modifier.width(BUTTON_WIDTH))
    }
}

@Composable
internal fun HeaderText(text: String, modifier: Modifier) {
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
private fun ValueCell(
    logType: LogType,
    field: SetField,
    values: SetValues,
    number: Int,
    isRecord: Boolean,
    modifier: Modifier = Modifier,
) {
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
    ).let { if (isRecord) stringResource(R.string.record_value_description, it) else it }
    Text(
        if (input.isEmpty()) stringResource(R.string.value_missing) else sign + input,
        style = MaterialTheme.typography.titleMedium,
        color = if (isRecord) AwareColors.record else Color.Unspecified,
        textAlign = TextAlign.Center,
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
    )
}

/** Zakres widać tylko bez wcześniejszego wyniku; przed ✓ trzeba go wtedy zastąpić liczbą. */
private val PlanSet?.isRepsRange: Boolean get() = this != null && repsMin != repsMax

@Composable
private fun RowScope.EditableCell(
    logType: LogType,
    field: SetField,
    set: WorkoutSet,
    number: Int,
    isAssistByDefault: Boolean,
    hasFocus: Boolean,
    isError: Boolean,
    isLast: Boolean,
    actions: SetTableActions,
) {
    val saved = set.values
    // Bez rememberSaveable: jedynym źródłem jest baza, a zapamiętany tekst mógłby być starszy od niej.
    val savedText = saved.inputText(logType, field)
    var text by remember { mutableStateOf(TextFieldValue(savedText)) }
    val hint = if (field == SetField.REPS && set.hint?.reps == null && set.target.isRepsRange) {
        stringResource(R.string.plan_range, "${set.target?.repsMin}", "${set.target?.repsMax}")
    } else {
        set.hint?.inputText(logType, field).orEmpty()
    }
    // Pusta seria ma znak podpowiedzi, bo to ją zatwierdzi ✓.
    val emptyIsAssist = if (field == SetField.LOAD && hint.isNotEmpty()) {
        set.previous?.assistKg != null
    } else {
        isAssistByDefault
    }
    var isAssist by remember {
        mutableStateOf(saved.assistKg != null || saved.weightKg == null && emptyIsAssist)
    }
    // Po usunięciu wcześniejszej serii zmienia się numer, a z nim podpowiedź i jej znak.
    LaunchedEffect(emptyIsAssist) { if (text.text.isEmpty()) isAssist = emptyIsAssist }
    fun save() {
        val value = text.text
        val assist = isAssist
        actions.onValuesChange(set.id, field) { it.withInput(logType, field, value, assist) }
    }

    Box(Modifier.weight(field.weight)) {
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
                if (accepted.isEmpty() && hint.isNotEmpty()) isAssist = emptyIsAssist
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
            description = stringResource(R.string.set_field_description, number, fieldName(logType, field, isAssist)).let {
                if (text.text.isEmpty() && hint.isNotEmpty()) {
                    stringResource(R.string.set_field_hint_description, it, hint)
                } else {
                    it
                }
            },
            placeholder = if (hint.isNotEmpty()) hint else stringResource(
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
            onFocusChange = { actions.session?.onFocusChange(SetFocus(set.id, field), it) },
            startPadding = if (field == SetField.LOAD) SIGN_WIDTH else 4.dp,
            isError = isError,
            modifier = Modifier.fillMaxWidth(),
        )
        if (field == SetField.LOAD) {
            SignToggle(
                isAssist = isAssist,
                number = number,
                onClick = {
                    isAssist = !isAssist
                    // Odwrócony znak podpowiedzi to już decyzja użytkownika, więc liczba trafia do pola.
                    if (text.text.isEmpty() && hint.isNotEmpty()) text = TextFieldValue(hint)
                    save()
                },
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
    }
}

/** Mały przełącznik „+” / „−” w polu ciężaru, bo klawiatura liczbowa zwykle nie ma minusa. */
@Composable
private fun SignToggle(isAssist: Boolean, number: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .width(SIGN_WIDTH)
            .height(48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(22.dp).background(colors.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (isAssist) R.drawable.ic_remove else R.drawable.ic_add),
                stringResource(if (isAssist) R.string.set_switch_to_added else R.string.set_switch_to_assist, number),
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun SetValueField(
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
    modifier: Modifier = Modifier,
    hasFocus: Boolean = false,
    onFocusHandled: () -> Unit = {},
    onFocusChange: (Boolean) -> Unit = {},
    startPadding: Dp = 4.dp,
    isError: Boolean = false,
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
    // Zatwierdzona seria traci pola razem z kursorem, więc wyjście trzeba zgłosić także przy usuwaniu pola.
    DisposableEffect(isFocused) {
        val isReported = isFocused
        if (isReported) onFocusChange(true)
        onDispose { if (isReported) onFocusChange(false) }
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
                        if (isError) colors.error else if (isFocused) colors.primary else colors.outline,
                        shape,
                    )
                    .padding(start = startPadding, end = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (value.text.isEmpty()) {
                    // Ozdoba: czytnik zna pole z opisu, a podpowiedź nie jest wpisaną wartością.
                    val style = MaterialTheme.typography.bodyLarge
                    // Zakres „7–8” w wąskim polu zmniejsza się, zamiast łamać na dwa wiersze.
                    Text(
                        placeholder,
                        style = style,
                        color = colors.onSurfaceVariant,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.7f, maxFontSize = style.fontSize),
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun CheckButton(set: WorkoutSet, number: Int, actions: SessionSetActions) {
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
