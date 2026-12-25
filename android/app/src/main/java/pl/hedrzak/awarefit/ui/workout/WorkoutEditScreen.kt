package pl.hedrzak.awarefit.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.exerciseTotal
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.validation.NOTE_MAX
import pl.hedrzak.awarefit.domain.validation.WORKOUT_TITLE_MAX
import pl.hedrzak.awarefit.ui.component.AddNoteButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.DurationDialog
import pl.hedrzak.awarefit.ui.component.EditableNote
import pl.hedrzak.awarefit.ui.component.ErrorText
import pl.hedrzak.awarefit.ui.component.FieldRow
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.InfoCard
import pl.hedrzak.awarefit.ui.component.NoteDialog
import pl.hedrzak.awarefit.ui.component.PastDateDialog
import pl.hedrzak.awarefit.ui.component.PickerField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SavedExerciseHeader
import pl.hedrzak.awarefit.ui.component.SetTableActions
import pl.hedrzak.awarefit.ui.component.TimeOfDayDialog
import pl.hedrzak.awarefit.ui.component.rememberSavingBack
import pl.hedrzak.awarefit.ui.format.formatStopwatch
import pl.hedrzak.awarefit.ui.format.formatWeekdayDate

private enum class Picker { DATE, TIME, DURATION }

/** Pozycje listy przed pierwszym ćwiczeniem: formularz i nagłówek. */
private const val ROWS_BEFORE_EXERCISES = 2

/** Cały trening na jednym ekranie: dane (L6, L7) oraz ćwiczenia z seriami. */
@Composable
fun WorkoutEditScreen(
    onBack: () -> Unit,
    onSaved: (title: String) -> Unit,
    onAddExerciseClick: () -> Unit,
    onSwapExerciseClick: (exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
    viewModel: WorkoutEditViewModel = viewModel(factory = WorkoutEditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val form = viewModel.form
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    var noteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val onSave = {
        focusManager.clearFocus()
        viewModel.onSave()
    }
    val onGuardedBack = rememberSavingBack(
        hasChanges = viewModel.hasChanges && !state.isSaved,
        body = stringResource(R.string.workout_edit_unsaved),
        onSave = onSave,
        onBack = onBack,
    )
    LaunchedEffect(state.isSaved, state.isMissing) {
        if (state.isSaved) onSaved(form?.title.orEmpty().trim()) else if (state.isMissing) onBack()
    }
    val showsForm = state.shouldFocusTitle || state.shouldShowStart
    LaunchedEffect(showsForm) {
        // Widoczne pole pokazuje się samo, a poza ekranem lista go nie tworzy.
        if (showsForm && listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
    }
    LaunchedEffect(state.hasNoExercisesError) { if (state.hasNoExercisesError) listState.animateScrollToItem(1) }
    LaunchedEffect(state.scrollToId) {
        val scrollToId = state.scrollToId ?: return@LaunchedEffect
        val index = viewModel.form?.exercises.orEmpty().indexOfFirst { it.id == scrollToId }
        val layout = listState.layoutInfo
        val isWhole = layout.visibleItemsInfo.any {
            it.key == scrollToId && it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset
        }
        if (index >= 0 && !isWhole) listState.scrollToItem(ROWS_BEFORE_EXERCISES + index)
        viewModel.onScrolled()
    }
    DeletedSetEffect(state.deletedSet, snackbar, viewModel::onSetRestore, viewModel::onDeletedSetShown)
    DeletedNoteEffect(state.deletedNote, snackbar, viewModel)
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.workout_edit),
                navigationIcon = {
                    IconButton(onClick = onGuardedBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                    }
                },
                actions = {
                    Button(onSave, Modifier.padding(horizontal = 8.dp), enabled = viewModel.hasChanges) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (form == null) return@AwareScaffold
        val open = { value: Picker ->
            focusManager.clearFocus()
            picker = value
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "form") { Form(form, state, viewModel, onPick = open) }
            item(key = "header") {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.plan_exercises, form.exercises.size),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (state.hasNoExercisesError) ErrorText(stringResource(R.string.workout_edit_no_exercises))
                }
            }
            items(form.exercises, key = { it.id }) { exercise ->
                ExerciseCard(
                    exercise = exercise,
                    state = state,
                    viewModel = viewModel,
                    onSwap = { isSimilar ->
                        focusManager.clearFocus()
                        viewModel.onSwapStarted(exercise.id)
                        onSwapExerciseClick(exercise, isSimilar)
                    },
                    onNoteClick = {
                        focusManager.clearFocus()
                        noteId = exercise.id
                    },
                )
            }
            item(key = "add") {
                FilledTonalButton(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.onPickerOpened()
                        onAddExerciseClick()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_exercise))
                }
            }
            item(key = "info") {
                val info = stringResource(R.string.workout_edit_info)
                InfoCard(
                    R.drawable.ic_info,
                    state.systemName?.let { stringResource(R.string.workout_edit_info_system, it, info) } ?: info,
                )
            }
        }
        form.exercises.find { it.id == noteId }?.let { exercise ->
            NoteDialog(
                name = exercise.name,
                initialNote = exercise.note.orEmpty(),
                onSave = {
                    noteId = null
                    viewModel.onExerciseNoteChange(exercise.id, it)
                },
                onDismiss = { noteId = null },
            )
        }
        state.pendingReplacement?.let { replacement ->
            val exercise = form.exercises.find { it.id == replacement.workoutExerciseId } ?: return@let
            ConfirmDialog(
                title = stringResource(R.string.session_swap_title),
                body = stringResource(
                    if (exercise.note == null) R.string.workout_edit_swap_body else R.string.workout_edit_swap_body_note,
                    exercise.name,
                    pluralStringResource(R.plurals.set_count, exercise.sets.size, exercise.sets.size),
                ),
                confirmLabel = stringResource(R.string.session_swap_confirm),
                isDestructive = true,
                icon = R.drawable.ic_swap,
                onConfirm = { viewModel.onReplacementConfirmed(replacement) },
                onDismiss = viewModel::onReplacementDismissed,
            )
        }
        when (picker) {
            Picker.DATE -> PastDateDialog(
                initial = form.date,
                onSave = {
                    picker = null
                    viewModel.onDateChange(it)
                },
                onDismiss = { picker = null },
            )
            Picker.TIME -> TimeOfDayDialog(
                initial = form.time,
                onSave = {
                    picker = null
                    viewModel.onTimeChange(it)
                },
                onDismiss = { picker = null },
            )
            Picker.DURATION -> DurationDialog(
                title = stringResource(R.string.summary_time),
                body = stringResource(R.string.workout_edit_duration_body),
                initialSeconds = form.durationSeconds,
                onSave = {
                    picker = null
                    viewModel.onDurationChange(it)
                },
                onDismiss = { picker = null },
            )
            null -> Unit
        }
    }
}

@Composable
private fun Form(form: WorkoutForm, state: WorkoutEditUiState, viewModel: WorkoutEditViewModel, onPick: (Picker) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        CountedTextField(
            value = form.title,
            onValueChange = viewModel::onTitleChange,
            label = stringResource(R.string.summary_name),
            maxLength = WORKOUT_TITLE_MAX,
            error = if (state.isTitleError) stringResource(R.string.summary_name_error) else null,
            shouldFocus = state.shouldFocusTitle,
            onFocusHandled = viewModel::onTitleFocusHandled,
            onLeft = viewModel::onTitleLeft,
        )
        PickerField(
            value = formatWeekdayDate(form.date),
            label = stringResource(R.string.workout_edit_date),
            icon = R.drawable.ic_calendar,
            onClick = { onPick(Picker.DATE) },
            modifier = Modifier.fillMaxWidth(),
        )
        FieldRow(
            fields = listOf(
                {
                    PickerField(
                        value = form.time.toString(),
                        label = stringResource(R.string.workout_edit_time),
                        icon = R.drawable.ic_schedule,
                        onClick = { onPick(Picker.TIME) },
                        modifier = it,
                        error = if (state.isStartError) stringResource(R.string.workout_edit_future) else null,
                        shouldShow = state.shouldShowStart,
                        onShown = viewModel::onStartShown,
                    )
                },
                {
                    PickerField(
                        value = formatStopwatch(form.durationSeconds),
                        label = stringResource(R.string.summary_time),
                        icon = R.drawable.ic_timer,
                        onClick = { onPick(Picker.DURATION) },
                        modifier = it,
                    )
                },
            ),
        )
        CountedTextField(
            value = form.note,
            onValueChange = viewModel::onNoteChange,
            label = stringResource(R.string.workout_edit_note),
            maxLength = NOTE_MAX,
            isSingleLine = false,
        )
    }
}

/** „Usunięto notatkę” z przyciskiem „Cofnij”, tak jak przy serii. */
@Composable
private fun DeletedNoteEffect(deleted: DeletedNote?, snackbar: SnackbarHostState, viewModel: WorkoutEditViewModel) {
    val message = stringResource(R.string.note_deleted)
    val undo = stringResource(R.string.action_undo)
    LaunchedEffect(deleted) {
        if (deleted != null) {
            when (snackbar.showSnackbar(message, undo, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> viewModel.onNoteRestore(deleted)
                SnackbarResult.Dismissed -> viewModel.onDeletedNoteShown(deleted)
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: WorkoutExercise,
    state: WorkoutEditUiState,
    viewModel: WorkoutEditViewModel,
    onSwap: (isSimilar: Boolean) -> Unit,
    onNoteClick: () -> Unit,
) {
    val id = exercise.id
    AwareCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SavedExerciseHeader(exercise, exerciseTotal(exercise, state.bodyWeightKg), Modifier.weight(1f))
            WorkoutExerciseMenu(
                exercise = exercise,
                onEditSets = null,
                onSwap = onSwap,
                onNote = onNoteClick,
                onDelete = { viewModel.onExerciseDelete(id) },
                deleteTitle = stringResource(R.string.session_delete_title),
                deleteBody = { name, sets -> stringResource(R.string.workout_edit_delete_exercise, name, sets) },
            )
        }
        val note = exercise.note
        if (note == null) {
            AddNoteButton(onNoteClick)
        } else {
            EditableNote(note, onEdit = onNoteClick, onDelete = { viewModel.onNoteDelete(id) })
        }
        val actions = remember(viewModel, id) {
            SetTableActions(
                onValuesChange = { setId, _, change -> viewModel.onValuesChange(id, setId, change) },
                onDelete = { viewModel.onSetDelete(id, it) },
                onFocusHandled = viewModel::onFocusHandled,
            )
        }
        SetsEditor(
            exercise = exercise,
            actions = actions,
            onAddSet = { viewModel.onAddSet(id) },
            focus = state.focus,
            invalid = state.invalid,
            emptyError = if (state.emptyExerciseId == id) stringResource(R.string.sets_edit_empty) else null,
        )
    }
}
