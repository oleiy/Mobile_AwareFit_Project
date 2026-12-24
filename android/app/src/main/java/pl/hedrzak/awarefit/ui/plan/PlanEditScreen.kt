package pl.hedrzak.awarefit.ui.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.PlanExercise
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.domain.validation.PLAN_NAME_MAX
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareTextField
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.GroupLabel
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.OptionsMenu
import pl.hedrzak.awarefit.ui.component.RestTimeSheet
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.WeekdayPicker
import pl.hedrzak.awarefit.ui.component.rememberGuardedBack
import pl.hedrzak.awarefit.ui.format.formatCountdown

/** Wiersze listy przed pierwszym ćwiczeniem: formularz i nagłówek. */
private const val ROWS_BEFORE_EXERCISES = 2

/** Nowy plan dnia i jego edycja (I7, I9–I11). */
@Composable
fun PlanEditScreen(
    onClose: () -> Unit,
    onAddExerciseClick: () -> Unit,
    viewModel: PlanEditViewModel = viewModel(factory = PlanEditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val plan = viewModel.plan
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    var restId by rememberSaveable { mutableStateOf<Long?>(null) }
    var noteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val onAddClick = {
        // Po powrocie z wyboru ćwiczeń „Cofnij” dotyczyłoby dawnej czynności.
        state.deletedSet?.let(viewModel::onDeletedSetShown)
        onAddExerciseClick()
    }
    val onGuardedBack = rememberGuardedBack(viewModel.hasChanges && !state.isClosed, onClose)

    LaunchedEffect(state.isClosed) { if (state.isClosed) onClose() }
    LaunchedEffect(state.shouldFocusName) { if (state.shouldFocusName) listState.scrollToItem(0) }
    LaunchedEffect(state.scrollToId) {
        val index = plan.exercises.indexOfFirst { it.id == state.scrollToId }
        if (index >= 0) listState.animateScrollToItem(ROWS_BEFORE_EXERCISES + index)
        if (state.scrollToId != null) viewModel.onScrolled()
    }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)
    DeletedSetEffect(state.deletedSet, viewModel, snackbar)

    Scaffold(
        topBar = {
            AwareTopBar(
                title = state.savedName.ifEmpty { stringResource(R.string.plan_new) },
                navigationIcon = { BackButton(onGuardedBack) },
                actions = {
                    val onSave = {
                        focusManager.clearFocus()
                        viewModel.onSave()
                    }
                    val modifier = Modifier.padding(horizontal = 8.dp)
                    val label = @Composable { Text(stringResource(R.string.action_save), maxLines = 1) }
                    // W pustym planie głównym przyciskiem jest „Dodaj ćwiczenie”.
                    if (plan.exercises.isEmpty()) {
                        FilledTonalButton(onSave, modifier, enabled = viewModel.hasChanges) { label() }
                    } else {
                        Button(onSave, modifier, enabled = viewModel.hasChanges) { label() }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "form") { Form(plan, state, viewModel) }
            if (plan.exercises.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = R.drawable.ic_nav_training,
                        title = stringResource(R.string.plan_empty_title),
                        body = stringResource(R.string.plan_empty_body),
                        isScrollable = false,
                        action = {
                            AwareButton(onAddClick, Modifier.fillMaxWidth()) {
                                IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_exercise))
                            }
                        },
                    )
                }
            } else {
                item(key = "header") { ExercisesHeader(plan) }
                itemsIndexed(plan.exercises, key = { _, it -> it.id }) { index, exercise ->
                    if (exercise.id == state.expandedId) {
                        ExpandedCard(
                            exercise = exercise,
                            state = state,
                            viewModel = viewModel,
                            onRestClick = {
                                focusManager.clearFocus()
                                restId = exercise.id
                            },
                            onNoteClick = {
                                focusManager.clearFocus()
                                noteId = exercise.id
                            },
                            onDeleteClick = {
                                focusManager.clearFocus()
                                deletedId = exercise.id
                            },
                        )
                    } else {
                        CollapsedCard(exercise, index + 1) { viewModel.onExerciseToggle(exercise.id) }
                    }
                }
                item(key = "add") {
                    FilledTonalButton(onAddClick, Modifier.fillMaxWidth()) {
                        IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_exercise))
                    }
                }
            }
        }
    }

    fun find(id: Long?) = plan.exercises.find { it.id == id }

    find(restId)?.let { exercise ->
        RestTimeSheet(
            subtitle = stringResource(R.string.plan_rest_subtitle, exercise.name),
            initialSeconds = exercise.shownRestSeconds,
            onSave = {
                restId = null
                viewModel.onRestSecondsChange(exercise.id, it)
            },
            onDismiss = { restId = null },
        )
    }
    find(noteId)?.let { exercise ->
        NoteDialog(
            name = exercise.name,
            initialNote = exercise.note.orEmpty(),
            onSave = {
                noteId = null
                viewModel.onNoteChange(exercise.id, it)
            },
            onDismiss = { noteId = null },
        )
    }
    find(deletedId)?.let { exercise ->
        ConfirmDialog(
            title = stringResource(R.string.session_delete_title),
            body = stringResource(R.string.plan_exercise_delete_body, exercise.name),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                deletedId = null
                viewModel.onExerciseDelete(exercise.id)
            },
            onDismiss = { deletedId = null },
        )
    }
}

@Composable
private fun DeletedSetEffect(deleted: DeletedSet?, viewModel: PlanEditViewModel, snackbar: SnackbarHostState) {
    val message = stringResource(R.string.plan_set_deleted)
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(deleted) {
        if (deleted != null) {
            when (snackbar.showSnackbar(message, undo, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> viewModel.onSetRestore(deleted)
                SnackbarResult.Dismissed -> viewModel.onDeletedSetShown(deleted)
            }
        }
    }
}

@Composable
private fun Form(plan: Plan, state: PlanEditUiState, viewModel: PlanEditViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        CountedTextField(
            value = plan.name,
            onValueChange = viewModel::onNameChange,
            label = stringResource(R.string.plan_name),
            maxLength = PLAN_NAME_MAX,
            hint = stringResource(R.string.plan_name_hint),
            error = if (state.isNameError) stringResource(R.string.plan_name_blank) else null,
            shouldFocus = state.shouldFocusName,
            onFocusHandled = viewModel::onNameFocusHandled,
            onLeft = viewModel::onNameLeft,
        )
        // Bez żadnego systemu nie ma z czego wybierać.
        if (state.systems.isNotEmpty()) SystemField(plan.systemId, state.systems, viewModel::onSystemSelected)
        Weekdays(plan.weekdays, viewModel::onWeekdayToggle)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SystemField(selectedId: Long?, systems: List<TrainingSystem>, onSelect: (Long?) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val none = stringResource(R.string.plan_no_system)
    ExposedDropdownMenuBox(expanded = isOpen, onExpandedChange = { isOpen = it }) {
        AwareTextField(
            value = systems.find { it.id == selectedId }?.name ?: none,
            onValueChange = {},
            readOnly = true,
            label = stringResource(R.string.plan_system),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isOpen) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        DropdownMenuPopup(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            modifier = Modifier.exposedDropdownSize().verticalScroll(rememberScrollState()),
        ) {
            DropdownMenuGroup(
                MenuDefaults.groupShapes(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                val options = listOf<Pair<Long?, String>>(null to none) + systems.map { it.id to it.name }
                options.forEach { (id, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            isOpen = false
                            onSelect(id)
                        },
                        trailingIcon = if (id == selectedId) {
                            { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
                        } else {
                            null
                        },
                        modifier = Modifier.semantics { selected = id == selectedId },
                    )
                }
            }
        }
    }
}

@Composable
private fun Weekdays(selected: Set<Int>, onToggle: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.plan_weekdays),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WeekdayPicker(selected, onToggle)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExercisesHeader(plan: Plan) {
    val setCount = plan.exercises.sumOf { it.sets.size }
    val groupCount = plan.exercises.flatMap { it.groupNames }.distinct().size
    val sets = pluralStringResource(R.plurals.set_count, setCount, setCount)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            stringResource(R.string.plan_exercises, plan.exercises.size),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            // Samo cardio nie ma partii.
            if (groupCount == 0) {
                sets
            } else {
                stringResource(
                    R.string.plan_joined,
                    sets,
                    pluralStringResource(R.plurals.group_count, groupCount, groupCount),
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CollapsedCard(exercise: PlanExercise, number: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AwareCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(R.string.action_expand), onClick = onClick)
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val description = stringResource(R.string.plan_exercise_number, number)
            Box(
                Modifier.border(BorderStroke(1.dp, colors.outline), CircleShape).defaultMinSize(32.dp, 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp).clearAndSetSemantics { contentDescription = description },
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    planTargetText(exercise),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpandedCard(
    exercise: PlanExercise,
    state: PlanEditUiState,
    viewModel: PlanEditViewModel,
    onRestClick: () -> Unit,
    onNoteClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    AwareCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(onClickLabel = stringResource(R.string.action_collapse)) {
                        viewModel.onExerciseToggle(exercise.id)
                    }
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExerciseThumbnail(exercise.imagePath, 64.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    GroupLabel(exercise.isCardio, exercise.groupNames)
                }
                Icon(
                    painterResource(R.drawable.ic_chevron_up),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OptionsMenu(
                description = stringResource(R.string.session_exercise_options, exercise.name),
                delete = MenuOption(
                    R.drawable.ic_delete,
                    stringResource(R.string.plan_exercise_delete),
                    onDeleteClick,
                ),
                modifier = Modifier.align(Alignment.Top).offset(x = 12.dp, y = (-12).dp),
            )
        }
        val height = ButtonDefaults.ExtraSmallContainerHeight
        val modifier = Modifier.heightIn(min = height)
        val padding = ButtonDefaults.contentPaddingFor(height)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onRestClick, modifier, contentPadding = padding) {
                IconLabel(
                    R.drawable.ic_timer,
                    stringResource(R.string.rest_idle, formatCountdown(exercise.shownRestSeconds)),
                )
            }
            if (exercise.note == null) {
                OutlinedButton(onNoteClick, modifier, contentPadding = padding) {
                    IconLabel(R.drawable.ic_add, stringResource(R.string.plan_note))
                }
            } else {
                val description = stringResource(R.string.plan_note_edit, exercise.note)
                FilledTonalButton(
                    onNoteClick,
                    modifier.semantics { contentDescription = description },
                    contentPadding = padding,
                ) {
                    IconLabel(R.drawable.ic_note, stringResource(R.string.plan_note))
                }
            }
        }
        if (exercise.sets.isNotEmpty()) {
            PlanSetTable(
                exercise = exercise,
                onSetChange = { setId, change -> viewModel.onSetChange(exercise.id, setId, change) },
                onSetDelete = { viewModel.onSetDelete(exercise.id, it) },
                invalidSetId = state.invalidSetId,
                shouldRevealInvalid = state.shouldRevealSet,
                onRevealed = viewModel::onSetRevealed,
            )
        }
        OutlinedButton(
            onClick = { viewModel.onAddSet(exercise.id) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        ) {
            IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_set))
        }
    }
}
