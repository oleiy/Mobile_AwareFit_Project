package pl.hedrzak.awarefit.ui.session

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.REST_STEP_SECONDS
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.DurationDialog
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.GroupLabel
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo
import pl.hedrzak.awarefit.ui.component.NumberedExerciseRow
import pl.hedrzak.awarefit.ui.component.RestTimeSheet
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SessionSetActions
import pl.hedrzak.awarefit.ui.component.SetFocus
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.SetTableActions
import pl.hedrzak.awarefit.ui.component.Stats
import pl.hedrzak.awarefit.ui.component.SystemNameText
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.component.setsAndTotalText
import pl.hedrzak.awarefit.ui.format.formatCountdown
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.format.formatStopwatch
import pl.hedrzak.awarefit.ui.plan.shortTargetText
import pl.hedrzak.awarefit.ui.theme.AwareColors

private enum class SessionSheet { TIMER, REST }

private enum class SessionDialog { DISCARD, FINISH, NOTHING_TO_SAVE }

/** Trwający trening. Wyjście „wstecz” go nie kończy. */
@Composable
fun SessionScreen(
    onClose: () -> Unit,
    onAddExerciseClick: () -> Unit,
    onSwapExerciseClick: (name: String) -> Unit,
    onFinish: () -> Unit,
    viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<SessionDialog?>(null) }
    var optionsId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var sheet by rememberSaveable { mutableStateOf<SessionSheet?>(null) }
    var restTimeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var recordSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editedDuration by rememberSaveable { mutableStateOf<Long?>(null) }
    val focusManager = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    LaunchedEffect(state.isClosed) { if (state.isClosed) onClose() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    NotificationPermissionEffect(viewModel)
    // Komunikat o wykonanym planie jest na górze, a ostatnie ćwiczenie na dole listy.
    LaunchedEffect(state.isPlanCompleted) { if (state.isPlanCompleted) listState.animateScrollToItem(0) }
    val isCovered = sheet != null || dialog != null || state.pendingSwap != null ||
        listOf(optionsId, deletedId, restTimeId, editedDuration, recordSetId).any { it != null }
    // Przed końcem przerwy: rekord dotyczy serii, która właśnie się skończyła.
    NewRecordEffect(state, viewModel, isCovered, snackbar, onDetailsClick = { recordSetId = it })
    RestEndEffect(viewModel, isCovered = isCovered, snackbar)

    val onFinishClick = {
        focusManager.clearFocus()
        dialog = if (state.doneSetCount == 0) SessionDialog.NOTHING_TO_SAVE else SessionDialog.FINISH
    }

    AwareScaffold(
        topBar = {
            SessionTopBar(
                viewModel = viewModel,
                isPaused = state.isTimerPaused,
                onTimerClick = {
                    focusManager.clearFocus()
                    sheet = SessionSheet.TIMER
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
            else -> LazyColumn(
                modifier = content,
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
                        isRestHost = item.exercise.id == state.restHostId,
                        focus = state.focus,
                        records = state.records,
                        viewModel = viewModel,
                        onRecordClick = {
                            focusManager.clearFocus()
                            recordSetId = it
                        },
                        onOptionsClick = {
                            focusManager.clearFocus()
                            optionsId = item.exercise.id
                        },
                        onRestClick = { isRunning ->
                            focusManager.clearFocus()
                            if (isRunning) sheet = SessionSheet.REST else restTimeId = item.exercise.id
                        },
                    )
                }
                item(key = "actions") {
                    Column {
                        FilledTonalButton(onClick = onAddExerciseClick, modifier = Modifier.fillMaxWidth()) {
                            IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_exercise))
                        }
                        DiscardButton { dialog = SessionDialog.DISCARD }
                    }
                }
            }
        }
    }

    fun find(id: Long?) = state.exercises.find { it.exercise.id == id }?.exercise

    find(optionsId)?.let { exercise ->
        ExerciseOptionsSheet(
            name = exercise.name,
            restSeconds = exercise.restSeconds,
            onRestTimeClick = {
                optionsId = null
                restTimeId = exercise.id
            },
            onSwap = {
                optionsId = null
                viewModel.onSwapStarted(exercise.id)
                onSwapExerciseClick(exercise.name)
            },
            onDelete = {
                optionsId = null
                deletedId = exercise.id
            },
            onDismiss = { optionsId = null },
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
            body = stringResource(R.string.session_swap_body, exercise.name, exercise.doneSets.size),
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
            onConfirm = {
                dialog = null
                // Po treningu nie ma na co odpoczywać, więc sygnał by tylko przeszkadzał.
                viewModel.onRestEnd()
                onFinish()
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
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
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
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionTopBar(
    viewModel: SessionViewModel,
    isPaused: Boolean,
    onTimerClick: () -> Unit,
    isFinishPrimary: Boolean,
    onMinimize: () -> Unit,
    onFinishClick: () -> Unit,
) {
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    // Dwa wiersze tekstu (16 + 28 sp) muszą się zmieścić także przy dużej czcionce.
    val textHeight = with(LocalDensity.current) { 44.sp.toDp() } + 12.dp
    Column {
        TopAppBar(
            title = {
                Column(
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            onClickLabel = stringResource(R.string.timer_title),
                            role = Role.Button,
                            onClick = onTimerClick,
                        )
                        .heightIn(min = 48.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    val label = MaterialTheme.typography.labelMedium
                    val muted = MaterialTheme.colorScheme.onSurfaceVariant
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isPaused) Icon(painterResource(R.drawable.ic_pause), null, Modifier.size(14.dp), tint = muted)
                        Text(
                            stringResource(if (isPaused) R.string.timer_paused else R.string.session_time),
                            style = label,
                            color = muted,
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = label.fontSize * 0.5f, maxFontSize = label.fontSize),
                        )
                    }
                    val time = formatStopwatch(elapsed)
                    TimeText(
                        time,
                        description = time,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = with(MaterialTheme.colorScheme) { if (isPaused) onSurfaceVariant else onSurface },
                        ),
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onMinimize) {
                    Icon(painterResource(R.drawable.ic_chevron_down), stringResource(R.string.session_minimize))
                }
            },
            actions = {
                // W treningu bez ćwiczeń głównym przyciskiem jest „Dodaj ćwiczenie”.
                val modifier = Modifier.padding(horizontal = 8.dp)
                val label = @Composable { Text(stringResource(R.string.session_finish), maxLines = 1) }
                if (isFinishPrimary) {
                    // Jasne primary, żeby w pasku był najmocniejszym elementem ekranu.
                    Button(onFinishClick, modifier) { label() }
                } else {
                    FilledTonalButton(onFinishClick, modifier) { label() }
                }
            },
            expandedHeight = max(TopAppBarDefaults.TopAppBarExpandedHeight, textHeight),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AwareColors.surfaceBar),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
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

/** „Plan: 4 × 6–8”. */
@Composable
private fun targetText(exercise: WorkoutExercise): String =
    stringResource(R.string.session_target, shortTargetText(exercise.targets, exercise.logType, exercise.plannedSetCount))

/** Cel ćwiczenia, które czeka, a gdy jest już zaczęte, także liczba zrobionych serii. */
@Composable
private fun waitingText(exercise: WorkoutExercise): String {
    val count = exercise.sets.size
    val target = if (exercise.plannedSetCount == 0) null else targetText(exercise)
    val doneCount = exercise.doneSets.size
    val sets = when {
        doneCount > 0 -> stringResource(R.string.session_sets_done, doneCount, count)
        target == null -> pluralStringResource(R.plurals.set_count, count, count)
        else -> null
    }
    return listOfNotNull(target, sets).joinToString(" · ")
}

@Composable
private fun SecondaryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Nazwa planu, system i postęp (E1). Przewija się z listą, żeby nie zabierać miejsca seriom. */
@Composable
private fun PlanHeader(name: String, state: SessionUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    AwareCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CheckBadge(contentDescription = null)
            Text(
                stringResource(R.string.session_plan_completed),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
        Stats(
            formatDuration(elapsed) to stringResource(R.string.summary_time),
            formatNumber(state.doneSetCount) to stringResource(R.string.summary_sets),
            stringResource(R.string.value_kg, formatNumber(state.volumeKg, maxDecimals = 0)) to
                stringResource(R.string.session_volume),
        )
        AwareButton(onFinishClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.session_finish_workout)) }
    }
}

@Composable
private fun CheckBadge(contentDescription: String?) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(32.dp).background(colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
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

/** Rysunek jest tylko na otwartej karcie; zwinięta pokazuje sam znak ukończenia. */
private val THUMBNAIL_SIZE = 64.dp

@Composable
private fun ExerciseCard(
    item: SessionExerciseUi,
    number: Int,
    isRestHost: Boolean,
    focus: SetFocus?,
    records: List<PersonalRecord>,
    viewModel: SessionViewModel,
    onRecordClick: (setId: Long) -> Unit,
    onOptionsClick: () -> Unit,
    onRestClick: (isRunning: Boolean) -> Unit,
) {
    val exercise = item.exercise
    AwareCard {
        if (exercise.isCompleted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompletedHeader(
                    item = item,
                    onClick = { viewModel.onExerciseToggle(exercise.id, item.isExpanded) },
                    modifier = Modifier.weight(1f),
                )
                OptionsButton(exercise.name, onOptionsClick, isAtTop = item.isExpanded)
            }
        } else if (!item.isExpanded) {
            NumberedExerciseRow(number, exercise.name, waitingText(exercise)) {
                viewModel.onExerciseToggle(exercise.id, isExpanded = false)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                val openInfo = LocalExerciseInfo.current
                ExerciseThumbnail(exercise.imagePath, THUMBNAIL_SIZE, exercise.name, { openInfo(exercise.exerciseId) })
                Column(Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    GroupLabel(exercise.isCardio, exercise.groupNames)
                    if (exercise.plannedSetCount > 0) SecondaryText(targetText(exercise))
                }
                OptionsButton(exercise.name, onOptionsClick, isAtTop = true)
            }
        }
        RestButton(exercise, item.isExpanded, isRestHost, viewModel, onRestClick)
        if (item.isExpanded) {
            val actions = remember(viewModel, exercise.id) {
                SetTableActions(
                    onValuesChange = { setId, field, change ->
                        viewModel.onValuesChange(exercise.id, setId, field, change)
                    },
                    onDelete = { viewModel.onSetDeleted(exercise.id, it) },
                    onFocusHandled = viewModel::onFocusHandled,
                    session = SessionSetActions(
                        onConfirm = { viewModel.onSetConfirmed(exercise.id, it) },
                        onReopen = { viewModel.onSetReopened(exercise.id, it) },
                        onRecordClick = onRecordClick,
                    ),
                )
            }
            // Po usunięciu ostatniej serii same nagłówki nic by nie mówiły.
            if (exercise.sets.isNotEmpty()) SetTable(exercise, actions = actions, focus = focus, records = records)
            OutlinedButton(
                onClick = { viewModel.onAddSet(exercise.id) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            ) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_set))
            }
        }
    }
}

/**
 * Przerwa ćwiczenia: jej długość, a gdy odlicza, pozostały czas. Zwinięta karta pokazuje tylko trwającą.
 * Osobny element, żeby co sekundę nie odświeżała się cała karta.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RestButton(
    exercise: WorkoutExercise,
    isExpanded: Boolean,
    isHost: Boolean,
    viewModel: SessionViewModel,
    onClick: (isRunning: Boolean) -> Unit,
) {
    val current by viewModel.rest.collectAsStateWithLifecycle()
    val rest = current?.takeIf { isHost && !it.isFinished }
    if (rest == null && !isExpanded) return
    val height = ButtonDefaults.ExtraSmallContainerHeight
    val modifier = Modifier.heightIn(min = height)
    val padding = ButtonDefaults.contentPaddingFor(height)
    if (rest == null) {
        OutlinedButton(onClick = { onClick(false) }, modifier = modifier, contentPadding = padding) {
            IconLabel(R.drawable.ic_timer, stringResource(R.string.rest_idle, formatCountdown(exercise.restSeconds)))
        }
    } else {
        FilledTonalButton(onClick = { onClick(true) }, modifier = modifier, contentPadding = padding) {
            Icon(
                painterResource(if (rest.rest.isPaused) R.drawable.ic_pause else R.drawable.ic_timer),
                contentDescription = null,
                Modifier.size(ButtonDefaults.IconSize),
            )
            TimeText(
                stringResource(
                    R.string.rest_running,
                    formatCountdown(rest.leftSeconds),
                    formatCountdown(rest.rest.totalSeconds),
                ),
                description = restDescription(rest),
                modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
            )
        }
    }
}

@Composable
private fun OpenRestSheet(viewModel: SessionViewModel, onDismiss: () -> Unit) {
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val current = rest
    if (current != null) RestTimerSheet(current, viewModel, onDismiss)
}

/**
 * Koniec przerwy, gdy minutnik jest zamknięty; otwarty sam pokazuje komunikat.
 * Pod innym oknem nikt by go nie zobaczył, więc czeka na jego zamknięcie.
 */
@Composable
private fun RestEndEffect(viewModel: SessionViewModel, isCovered: Boolean, snackbar: SnackbarHostState) {
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val isFinished = rest?.isFinished == true
    val message = stringResource(R.string.rest_done_message)
    val action = stringResource(R.string.rest_add_short)
    LaunchedEffect(isFinished, isCovered) {
        if (isFinished && !isCovered) {
            when (snackbar.showSnackbar(message, action, duration = SnackbarDuration.Long)) {
                SnackbarResult.ActionPerformed -> viewModel.onRestShift(REST_STEP_SECONDS)
                SnackbarResult.Dismissed -> viewModel.onRestEnd()
            }
        }
    }
}

/** „Nowy rekord” nie zatrzymuje treningu (F-55); szczegóły są też w menu pod pucharem. */
@Composable
private fun NewRecordEffect(
    state: SessionUiState,
    viewModel: SessionViewModel,
    isCovered: Boolean,
    snackbar: SnackbarHostState,
    onDetailsClick: (setId: Long) -> Unit,
) {
    val setId = state.newRecordSetId
    val records = state.records.filter { it.setId == setId }
    val message = when (records.size) {
        0 -> null
        1 -> records.single().let {
            stringResource(R.string.record_new, recordValueText(it.type, it.value, it.logType))
        }
        else -> stringResource(R.string.record_new_many, records.size)
    }
    val action = stringResource(R.string.record_details)
    LaunchedEffect(setId, message, isCovered) {
        if (setId != null && message != null && !isCovered) {
            val result = snackbar.showSnackbar(message, action, duration = SnackbarDuration.Long)
            viewModel.onNewRecordShown()
            if (result == SnackbarResult.ActionPerformed) onDetailsClick(setId)
        }
    }
}

/** O zgodę na powiadomienia pytamy przy pierwszej przerwie. Po odmowie już nie wracamy do tematu. */
@Composable
private fun NotificationPermissionEffect(viewModel: SessionViewModel) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val isResting = rest?.isFinished == false
    val activity = LocalActivity.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var isAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isResting) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (isResting && !isAsked && activity != null &&
            activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED &&
            !activity.shouldShowRequestPermissionRationale(permission)
        ) {
            isAsked = true
            launcher.launch(permission)
        }
    }
}

/** ⋮ karty; sama ikona stoi 16 dp od krawędzi, a cel dotyku wchodzi na margines karty. */
@Composable
private fun RowScope.OptionsButton(name: String, onClick: () -> Unit, isAtTop: Boolean) {
    IconButton(
        onClick = onClick,
        modifier = if (isAtTop) {
            Modifier.align(Alignment.Top).offset(x = 12.dp, y = (-12).dp)
        } else {
            Modifier.offset(x = 12.dp)
        },
    ) {
        Icon(
            painterResource(R.drawable.ic_more),
            stringResource(R.string.session_exercise_options, name),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompletedHeader(item: SessionExerciseUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .clickable(
                onClickLabel = stringResource(if (item.isExpanded) R.string.action_collapse else R.string.action_expand),
                onClick = onClick,
            )
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val completed = stringResource(R.string.session_completed)
        if (item.isExpanded) {
            val openInfo = LocalExerciseInfo.current
            ExerciseThumbnail(
                item.exercise.imagePath,
                THUMBNAIL_SIZE,
                item.exercise.name,
                { openInfo(item.exercise.exerciseId) },
                isChecked = true,
                checkedDescription = completed,
            )
        } else {
            CheckBadge(completed)
        }
        Column(Modifier.weight(1f)) {
            Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
            if (item.isExpanded) GroupLabel(item.exercise.isCardio, item.exercise.groupNames)
            Text(
                setsAndTotalText(item.exercise.doneSets.size, item.total, item.exercise.logType),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Icon(
            painterResource(if (item.isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
        )
    }
}
