package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.reorderable
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.CheckBadge
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.DurationDialog
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo
import pl.hedrzak.awarefit.ui.component.NoteDialog
import pl.hedrzak.awarefit.ui.component.PlanSurface
import pl.hedrzak.awarefit.ui.component.ReorderItem
import pl.hedrzak.awarefit.ui.component.ReorderScreen
import pl.hedrzak.awarefit.ui.component.RestTimeSheet
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SetFocus
import pl.hedrzak.awarefit.ui.component.Stats
import pl.hedrzak.awarefit.ui.component.SystemNameText
import pl.hedrzak.awarefit.ui.component.overlap
import pl.hedrzak.awarefit.ui.component.setsAndTotalText
import pl.hedrzak.awarefit.ui.exercise.SwapSheet
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber

private enum class SessionSheet { TIMER, REST }

private enum class SessionDialog { DISCARD, FINISH, NOTHING_TO_SAVE }

/** Trwający trening. Wyjście „wstecz” go nie kończy. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionScreen(
    onClose: () -> Unit,
    onAddExerciseClick: () -> Unit,
    onSwapExerciseClick: (exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
    onFinish: (updatesPlan: Boolean) -> Unit,
    viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<SessionDialog?>(null) }
    var optionsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var swappedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var noteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isWorkoutNoteOpen by rememberSaveable { mutableStateOf(false) }
    var isReordering by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf<SessionSheet?>(null) }
    var restTimeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var platesId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Puste = kalkulator sam wybiera serię, która czeka na zrobienie.
    var platesSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var focusedField by remember { mutableStateOf<SetFocus?>(null) }
    var recordSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editedDuration by rememberSaveable { mutableStateOf<Long?>(null) }
    val barbellIds by viewModel.barbellIds.collectAsStateWithLifecycle()
    val smithMachineIds by viewModel.smithMachineIds.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val openInfo = LocalExerciseInfo.current

    LaunchedEffect(state.isClosed) { if (state.isClosed) onClose() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    NotificationPermissionEffect(viewModel)
    // Komunikat o wykonanym planie jest na górze, a ostatnie ćwiczenie na dole listy.
    LaunchedEffect(state.isPlanCompleted) { if (state.isPlanCompleted) listState.animateScrollToItem(0) }
    val isCovered = sheet != null || dialog != null || state.pendingSwap != null || isWorkoutNoteOpen || isReordering ||
        listOf(optionsId, swappedId, deletedId, noteId, restTimeId, platesId, editedDuration, recordSetId).any { it != null }
    // Przed końcem przerwy: rekord dotyczy serii, która właśnie się skończyła.
    NewRecordEffect(state, viewModel, isCovered, snackbar, onDetailsClick = { recordSetId = it })
    RestEndEffect(viewModel, isCovered = isCovered, snackbar)

    val changedPlanName by viewModel.changedPlanName.collectAsStateWithLifecycle()
    val finish = { updatesPlan: Boolean ->
        // Po treningu nie ma na co odpoczywać, więc sygnał by tylko przeszkadzał.
        viewModel.onRestEnd()
        onFinish(updatesPlan)
    }
    val onFinishClick = {
        focusManager.clearFocus()
        when {
            state.doneSetCount == 0 -> dialog = SessionDialog.NOTHING_TO_SAVE
            state.pendingSetCount > 0 || changedPlanName != null -> dialog = SessionDialog.FINISH
            // Nie ma o co pytać, a z podsumowania można wrócić do treningu.
            else -> finish(false)
        }
    }

    if (isReordering && !state.isLoading) {
        ReorderScreen(
            items = reorderable(state.exercises.map { it.exercise }).map { exercise ->
                val total = state.exercises.first { it.exercise.id == exercise.id }.total
                ReorderItem(
                    id = exercise.id,
                    name = exercise.name,
                    text = when {
                        exercise.isCompleted -> setsAndTotalText(exercise.sets.size, total, exercise.logType)
                        exercise.isSkipped -> skippedText(exercise)
                        else -> waitingText(exercise)
                    },
                    isLocked = exercise.isCompleted,
                )
            },
            onDone = viewModel::onReorder,
            onClose = { isReordering = false },
        )
        return
    }

    fun find(id: Long?) = state.exercises.find { it.exercise.id == id }?.exercise

    fun hasPlates(exercise: WorkoutExercise) =
        exercise.exerciseId in barbellIds || exercise.exerciseId in smithMachineIds

    AwareScaffold(
        // Między seriami nikt nie dotyka ekranu, a telefon ma dalej pokazywać przerwę. Wstrzymany trening nie trzyma go włączonego.
        modifier = if (state.isTimerPaused) Modifier else Modifier.keepScreenOn(),
        topBar = {
            SessionTopBar(
                viewModel = viewModel,
                isPaused = state.isTimerPaused,
                onTimerClick = {
                    focusManager.clearFocus()
                    sheet = SessionSheet.TIMER
                },
                hasNote = state.note != null,
                onNoteClick = {
                    focusManager.clearFocus()
                    isWorkoutNoteOpen = true
                },
                // Pusty trening prowadzi do „Dodaj ćwiczenie”, a wykonany plan do „Zakończ trening”.
                isFinishPrimary = state.exercises.isNotEmpty() && !state.isPlanCompleted,
                onMinimize = onClose,
                onFinishClick = onFinishClick,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val content = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
        when {
            state.isLoading -> Unit
            state.exercises.isEmpty() -> EmptySession(
                title = state.planName ?: stringResource(R.string.session_empty_title),
                onAddClick = onAddExerciseClick,
                onDiscardClick = { dialog = SessionDialog.DISCARD },
                modifier = content,
            )
            else -> Column(content) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.planName?.let { name ->
                        item(key = "plan") { PlanHeader(name, state) }
                    }
                    if (state.isPlanCompleted) {
                        item(key = "completed") { PlanCompletedCard(state, viewModel, onFinishClick) }
                    }
                    itemsIndexed(state.exercises, key = { _, item -> item.exercise.id }) { index, item ->
                        ExerciseCard(
                            item = item,
                            number = index + 1,
                            hasDivider = !item.isExpanded && state.exercises.getOrNull(index + 1)?.isExpanded == false,
                            isRestHost = item.exercise.id == state.restHostId,
                            focus = state.focus,
                            records = state.records,
                            viewModel = viewModel,
                            onRecordClick = {
                                focusManager.clearFocus()
                                recordSetId = it
                            },
                            onFocusChange = { field, isFocused ->
                                if (isFocused) focusedField = field else if (focusedField == field) focusedField = null
                            },
                            onOptionsClick = {
                                focusManager.clearFocus()
                                optionsId = item.exercise.id
                            },
                            onNoteClick = {
                                focusManager.clearFocus()
                                noteId = item.exercise.id
                            },
                            onRestClick = { isRunning ->
                                focusManager.clearFocus()
                                if (isRunning) sheet = SessionSheet.REST else restTimeId = item.exercise.id
                            },
                        )
                    }
                    item(key = "actions") {
                        Column {
                            FilledTonalButton(onClick = onAddExerciseClick, modifier = Modifier.overlap(bottom = 0.dp).fillMaxWidth()) {
                                IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_exercise))
                            }
                            DiscardButton { dialog = SessionDialog.DISCARD }
                        }
                    }
                }
                val weightField = focusedField?.takeIf { it.field == SetField.WEIGHT }
                val exercise = state.exercises.map { it.exercise }
                    .find { exercise -> hasPlates(exercise) && exercise.sets.any { it.id == weightField?.setId } }
                if (exercise != null && WindowInsets.isImeVisible) {
                    PlatesBar(
                        onClick = {
                            platesSetId = weightField?.setId
                            platesId = exercise.id
                            focusManager.clearFocus()
                        },
                    )
                }
            }
        }
    }

    find(optionsId)?.let { exercise ->
        ExerciseOptionsSheet(
            exercise = exercise,
            canReorder = state.exercises.count { !it.exercise.isCompleted } > 1,
            actions = ExerciseOptionActions(
                onSwap = {
                    optionsId = null
                    swappedId = exercise.id
                },
                onSkip = {
                    optionsId = null
                    viewModel.onSkippedChange(exercise.id, it)
                },
                onReorder = {
                    optionsId = null
                    isReordering = true
                },
                onRestTime = {
                    optionsId = null
                    restTimeId = exercise.id
                },
                onPlates = {
                    optionsId = null
                    platesSetId = null
                    platesId = exercise.id
                }.takeIf { hasPlates(exercise) },
                onDetails = {
                    optionsId = null
                    openInfo(exercise.exerciseId)
                },
                onDelete = {
                    optionsId = null
                    deletedId = exercise.id
                },
            ),
            onDismiss = { optionsId = null },
        )
    }
    find(swappedId)?.let { exercise ->
        SwapSheet(
            exercise = exercise,
            onPick = { isSimilar ->
                swappedId = null
                viewModel.onSwapStarted(exercise.id)
                onSwapExerciseClick(exercise, isSimilar)
            },
            onDismiss = { swappedId = null },
        )
    }
    find(noteId)?.let { exercise ->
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
    if (isWorkoutNoteOpen && !state.isLoading) {
        NoteDialog(
            title = stringResource(R.string.session_note),
            name = listOfNotNull(state.planName ?: stringResource(R.string.start_empty_workout), state.systemName)
                .joinToString(),
            initialNote = state.note.orEmpty(),
            onSave = {
                isWorkoutNoteOpen = false
                viewModel.onNoteChange(it)
            },
            onDismiss = { isWorkoutNoteOpen = false },
        )
    }
    recordSetId?.let { setId ->
        val records = state.records.filter { it.setId == setId }
        val exercise = state.exercises.map { it.exercise }.find { exercise -> exercise.sets.any { it.id == setId } }
        if (exercise != null && records.isNotEmpty()) {
            RecordSheet(exercise, setId, records, onDismiss = { recordSetId = null })
        }
    }
    find(restTimeId)?.let { exercise ->
        RestTimeSheet(
            subtitle = stringResource(R.string.rest_time_subtitle, exercise.name),
            initialSeconds = exercise.restSeconds,
            onSave = {
                restTimeId = null
                viewModel.onRestSecondsChange(exercise.id, it)
            },
            onDismiss = { restTimeId = null },
        )
    }
    find(platesId)?.let { exercise ->
        val isSmithMachine = exercise.exerciseId in smithMachineIds
        PlateSheet(
            exercise = exercise,
            setId = platesSetId,
            initialPlates = settings.plates,
            // Gryf Smitha waży różnie i wiele osób go nie liczy, więc nie zmienia zapamiętanego gryfu sztangi.
            initialBar = if (isSmithMachine) 0 else settings.barKg,
            onPlatesChange = viewModel::onPlatesChange,
            onBarChange = { if (!isSmithMachine) viewModel.onBarChange(it) },
            onDismiss = { platesId = null },
        )
    }
    when (sheet) {
        SessionSheet.TIMER -> TimerSheet(
            viewModel = viewModel,
            isPaused = state.isTimerPaused,
            onEditClick = {
                sheet = null
                editedDuration = it
            },
            onDismiss = { sheet = null },
        )
        SessionSheet.REST -> OpenRestSheet(viewModel) { sheet = null }
        null -> Unit
    }
    editedDuration?.let { initial ->
        DurationDialog(
            title = stringResource(R.string.timer_edit),
            body = stringResource(R.string.timer_edit_body),
            initialSeconds = initial,
            onSave = {
                editedDuration = null
                viewModel.onDurationChange(it)
            },
            onDismiss = { editedDuration = null },
        )
    }
    find(deletedId)?.let { exercise ->
        val doneCount = exercise.doneSets.size
        ConfirmDialog(
            title = stringResource(R.string.session_delete_title),
            body = if (doneCount == 0) {
                stringResource(R.string.session_delete_body_empty, exercise.name)
            } else {
                stringResource(R.string.session_delete_body, exercise.name, doneCount)
            },
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                deletedId = null
                viewModel.onExerciseDeleted(exercise.id)
            },
            onDismiss = { deletedId = null },
        )
    }
    state.pendingSwap?.let { swap ->
        val exercise = find(swap.workoutExerciseId) ?: return@let
        ConfirmDialog(
            title = stringResource(R.string.session_swap_title),
            body = stringResource(
                if (exercise.note == null) R.string.session_swap_body else R.string.session_swap_body_note,
                exercise.name,
                exercise.doneSets.size,
                exercise.sets.size,
            ),
            confirmLabel = stringResource(R.string.session_swap_confirm),
            isDestructive = true,
            icon = R.drawable.ic_swap,
            onConfirm = { viewModel.onSwapConfirmed(swap) },
            onDismiss = viewModel::onSwapDismissed,
        )
    }

    when (dialog) {
        SessionDialog.DISCARD -> ConfirmDialog(
            title = stringResource(R.string.session_discard_title),
            body = when {
                state.doneSetCount == 0 && state.planName == null -> stringResource(R.string.session_discard_body_empty)
                state.doneSetCount == 0 -> stringResource(R.string.session_discard_body_plan_empty)
                state.planName == null -> stringResource(R.string.session_discard_body, state.doneSetCount)
                else -> stringResource(R.string.session_discard_body_plan, state.planName.orEmpty(), state.doneSetCount)
            },
            confirmLabel = stringResource(R.string.session_discard_confirm),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                dialog = null
                viewModel.onDiscard()
            },
            onDismiss = { dialog = null },
        )
        SessionDialog.NOTHING_TO_SAVE -> ConfirmDialog(
            title = stringResource(R.string.session_nothing_title),
            body = stringResource(R.string.session_nothing_body),
            confirmLabel = stringResource(R.string.session_discard_confirm),
            dismissLabel = stringResource(R.string.session_return),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                dialog = null
                viewModel.onDiscard()
            },
            onDismiss = { dialog = null },
        )
        SessionDialog.FINISH -> FinishDialog(
            viewModel = viewModel,
            state = state,
            changedPlanName = changedPlanName,
            onConfirm = { updatesPlan ->
                dialog = null
                finish(updatesPlan)
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun FinishDialog(
    viewModel: SessionViewModel,
    state: SessionUiState,
    changedPlanName: String?,
    onConfirm: (updatesPlan: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var updatesPlan by rememberSaveable { mutableStateOf(true) }
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    val time = stringResource(R.string.session_finish_time, formatDuration(elapsed))
    val pendingSetCount = state.pendingSetCount
    ConfirmDialog(
        title = stringResource(R.string.session_finish_title),
        body = listOfNotNull(
            time,
            if (state.planName == null) {
                null
            } else {
                pluralStringResource(
                    R.plurals.session_finish_plan,
                    state.exercises.size,
                    state.completedCount,
                    state.exercises.size,
                    state.doneSetCount,
                    state.doneSetCount + pendingSetCount,
                )
            },
            if (pendingSetCount == 0) {
                null
            } else {
                pluralStringResource(R.plurals.session_finish_pending, pendingSetCount, pendingSetCount)
            },
        ).joinToString(" "),
        confirmLabel = stringResource(R.string.session_finish),
        dismissLabel = stringResource(R.string.session_return),
        onConfirm = { onConfirm(changedPlanName != null && updatesPlan) },
        onDismiss = onDismiss,
        extra = changedPlanName?.let { name ->
            {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(updatesPlan, role = Role.Checkbox, onValueChange = { updatesPlan = it })
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = updatesPlan, onCheckedChange = null)
                    Text(stringResource(R.string.session_save_to_plan, name))
                }
            }
        },
    )
}

@Composable
private fun EmptySession(title: String, onAddClick: () -> Unit, onDiscardClick: () -> Unit, modifier: Modifier) {
    Column(modifier) {
        EmptyState(
            icon = R.drawable.ic_nav_training,
            title = title,
            body = stringResource(R.string.session_empty_body),
            modifier = Modifier.weight(1f),
        )
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AwareButton(onClick = onAddClick, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_exercise))
            }
            DiscardButton(onDiscardClick)
        }
    }
}

/** Nazwa planu, system i postęp (E1). Przewija się z listą, żeby nie zabierać miejsca seriom. */
@Composable
private fun PlanHeader(name: String, state: SessionUiState) {
    Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.systemName != null) SystemNameText(state.systemName, Modifier.weight(1f))
                SecondaryText(
                    pluralStringResource(
                        R.plurals.session_progress,
                        state.exercises.size,
                        state.completedCount,
                        state.exercises.size,
                    ),
                )
            }
        }
        val progress = state.completedCount.toFloat() / state.exercises.size
        // To samo mówi tekst obok.
        LinearProgressIndicator(progress = { progress }, Modifier.fillMaxWidth().clearAndSetSemantics {})
    }
}

/** Cały plan wykonany (E4). */
@Composable
private fun PlanCompletedCard(state: SessionUiState, viewModel: SessionViewModel, onFinishClick: () -> Unit) {
    PlanSurface {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CheckBadge(contentDescription = null)
            Text(
                if (state.skippedCount == 0) {
                    stringResource(R.string.session_plan_completed)
                } else {
                    stringResource(R.string.session_plan_completed_skipped, state.completedCount, state.skippedCount)
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
        Stats(
            formatDuration(elapsed) to stringResource(R.string.history_time),
            formatNumber(state.doneSetCount) to stringResource(R.string.summary_sets),
            stringResource(R.string.value_kg, formatNumber(state.volumeKg, maxDecimals = 0)) to
                stringResource(R.string.session_volume),
        )
        AwareButton(onFinishClick, Modifier.overlap().fillMaxWidth()) { Text(stringResource(R.string.session_finish_workout)) }
    }
}

@Composable
private fun DiscardButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(painterResource(R.drawable.ic_delete), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
        Text(stringResource(R.string.session_discard), Modifier.padding(start = ButtonDefaults.IconSpacing))
    }
}

@Composable
private fun OpenRestSheet(viewModel: SessionViewModel, onDismiss: () -> Unit) {
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val current = rest
    if (current != null) RestTimerSheet(current, viewModel, onDismiss)
}
