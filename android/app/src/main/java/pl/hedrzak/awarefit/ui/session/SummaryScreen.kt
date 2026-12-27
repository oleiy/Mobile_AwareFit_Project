package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.LONG_WORKOUT_SECONDS
import pl.hedrzak.awarefit.domain.calc.byExercise
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.validation.WORKOUT_TITLE_MAX
import pl.hedrzak.awarefit.ui.component.AddNoteButton
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.EditableNote
import pl.hedrzak.awarefit.ui.component.ExerciseRecordsRow
import pl.hedrzak.awarefit.ui.component.NoteDialog
import pl.hedrzak.awarefit.ui.component.NoteOverlap
import pl.hedrzak.awarefit.ui.component.PlanHeader
import pl.hedrzak.awarefit.ui.component.PlanSurface
import pl.hedrzak.awarefit.ui.component.PlanText
import pl.hedrzak.awarefit.ui.component.RecordCount
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SavedExerciseHeader
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.StatItem
import pl.hedrzak.awarefit.ui.component.StatPanel
import pl.hedrzak.awarefit.ui.component.animateHeight
import pl.hedrzak.awarefit.ui.component.contentWidth
import pl.hedrzak.awarefit.ui.component.named
import pl.hedrzak.awarefit.ui.format.formatDateTime
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.theme.AwareColors
import pl.hedrzak.awarefit.ui.workout.WorkoutExerciseMenu
import pl.hedrzak.awarefit.ui.workout.WorkoutMenu

/** Podsumowanie przed zapisem (plansze F7 i F8). ✕ i „wstecz” wracają do treningu. */
@Composable
fun SummaryScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    /** Czas w edycji to ten z podsumowania, bo stoper trwającego treningu liczy dalej. */
    onEditClick: (workoutId: Long, durationSeconds: Long) -> Unit,
    onAddExerciseClick: (workoutId: Long) -> Unit,
    onEditSetsClick: (workoutId: Long, workoutExerciseId: Long) -> Unit,
    onSwapClick: (workoutId: Long, exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
    viewModel: SummaryViewModel = viewModel(factory = SummaryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var noteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isWorkoutNoteOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.isSaved, state.isClosed) {
        if (state.isSaved) onSaved() else if (state.isClosed) onBack()
    }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.summary_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.session_return))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = AwareColors.surfaceBar) {
                AwareButton(
                    onClick = viewModel::onSave,
                    modifier = Modifier
                        .contentWidth()
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text(stringResource(R.string.summary_save)) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) return@AwareScaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TitleCard(
                state = state,
                viewModel = viewModel,
                onEditClick = { onEditClick(state.workoutId, state.durationSeconds) },
                onAddExerciseClick = { onAddExerciseClick(state.workoutId) },
            )
            val sets = StatItem(formatNumber(state.setCount), stringResource(R.string.summary_sets))
            val time = StatItem(formatDuration(state.durationSeconds), stringResource(R.string.history_time))
            // Trening bez kilogramów (np. same deski) nie ma objętości, więc najważniejsze są serie.
            if (state.volumeKg > 0) {
                StatPanel(volumeStat(state.volumeKg), listOf(time, sets))
            } else {
                StatPanel(sets, listOf(time))
            }
            if (state.durationSeconds > LONG_WORKOUT_SECONDS) {
                LongTimeCard { onEditClick(state.workoutId, state.durationSeconds) }
            }
            Divider()
            if (state.records.isNotEmpty()) {
                Records(state.records)
                Divider()
            }
            AwareSection {
                val openNote = { isWorkoutNoteOpen = true }
                val note = state.note
                if (note == null) {
                    AddNoteButton(openNote, stringResource(R.string.session_note))
                } else {
                    EditableNote(note, onEdit = openNote, onDelete = { viewModel.onNoteChange("") })
                }
            }
            Divider()
            Exercises(
                state = state,
                viewModel = viewModel,
                onEditSets = { onEditSetsClick(state.workoutId, it) },
                onSwap = { exercise, isSimilar -> onSwapClick(state.workoutId, exercise, isSimilar) },
                onNote = { noteId = it },
            )
        }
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
    state.exercises.find { it.exercise.id == noteId }?.let { (exercise) ->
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
}

@Composable
private fun volumeStat(volumeKg: Double) = StatItem(
    stringResource(R.string.value_kg, formatNumber(volumeKg, maxDecimals = 0)),
    stringResource(R.string.session_volume),
)

/** Ta sama karta, od której trening się zaczął, teraz z datą zamiast planu. */
@Composable
private fun TitleCard(
    state: SummaryUiState,
    viewModel: SummaryViewModel,
    onEditClick: () -> Unit,
    onAddExerciseClick: () -> Unit,
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    PlanSurface {
        PlanHeader(
            name = if (state.planName == null) stringResource(R.string.start_empty_workout) else viewModel.title,
            groups = groups.named(state.exercises.flatMap { it.exercise.groupNames }),
            details = listOf(formatDateTime(state.startedAt)),
            action = {
                // Sama ikona stoi równo z treścią, a cel dotyku wchodzi na margines karty.
                Box(Modifier.offset(x = 12.dp, y = (-12).dp)) {
                    WorkoutMenu(stringResource(R.string.summary_options), onEditClick, onAddExerciseClick)
                }
            },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(20.dp), tint = AwareColors.success)
                PlanText(stringResource(R.string.summary_done))
            }
        }
        if (state.planName == null) TitleField(state, viewModel)
    }
}

@Composable
private fun TitleField(state: SummaryUiState, viewModel: SummaryViewModel) {
    CountedTextField(
        value = viewModel.title,
        onValueChange = viewModel::onTitleChange,
        label = stringResource(R.string.summary_name),
        maxLength = WORKOUT_TITLE_MAX,
        hint = stringResource(R.string.summary_name_hint),
        placeholder = stringResource(R.string.summary_name_example),
        error = if (state.isTitleError) stringResource(R.string.summary_name_error) else null,
        shouldFocus = state.shouldFocusTitle,
        onFocusHandled = viewModel::onTitleFocusHandled,
        onLeft = viewModel::onTitleLeft,
    )
}

/** Tylko podpowiedź: czasu nie zmienia i nie zatrzymuje zapisu. */
@Composable
private fun LongTimeCard(onEditClick: () -> Unit) {
    AwareCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_schedule), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.summary_long_time), style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedButton(onEditClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.summary_fix_time)) }
    }
}

@Composable
private fun Records(records: List<PersonalRecord>) {
    AwareSection {
        Row(
            Modifier.semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.summary_records), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            RecordCount(formatNumber(records.size), isLarge = true)
        }
        records.byExercise().forEachIndexed { index, exerciseRecords ->
            if (index > 0) Divider()
            ExerciseRecordsRow(exerciseRecords)
        }
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun Exercises(
    state: SummaryUiState,
    viewModel: SummaryViewModel,
    onEditSets: (workoutExerciseId: Long) -> Unit,
    onSwap: (exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
    onNote: (workoutExerciseId: Long) -> Unit,
) {
    AwareSection {
        Text(
            stringResource(R.string.summary_exercises),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        state.exercises.forEachIndexed { index, item ->
            val id = item.exercise.id
            if (index > 0) Divider()
            key(id) {
                Column(Modifier.animateHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseRow(
                        item = item,
                        records = state.records,
                        isOnly = state.exercises.size == 1,
                        onEditSets = { onEditSets(id) },
                        onSwap = { onSwap(item.exercise, it) },
                        onNote = { onNote(id) },
                        onNoteDelete = { viewModel.onExerciseNoteChange(id, "") },
                        onDelete = { viewModel.onDeleteExercise(id) },
                    )
                }
            }
        }
    }
}

/** Dotknięcie pokazuje serie ćwiczenia. */
@Composable
private fun ExerciseRow(
    item: SummaryExerciseUi,
    records: List<PersonalRecord>,
    isOnly: Boolean,
    onEditSets: () -> Unit,
    onSwap: (isSimilar: Boolean) -> Unit,
    onNote: () -> Unit,
    onNoteDelete: () -> Unit,
    onDelete: () -> Unit,
) {
    val exercise = item.exercise
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .clickable(
                    onClickLabel = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
                ) { isExpanded = !isExpanded }
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SavedExerciseHeader(exercise, item.total, Modifier.weight(1f))
            Icon(
                painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WorkoutExerciseMenu(
            exercise = exercise,
            onEditSets = onEditSets,
            onSwap = onSwap,
            onNote = onNote,
            onDelete = onDelete,
            deleteTitle = stringResource(R.string.session_delete_title),
            deleteBody = { name, sets ->
                stringResource(
                    if (isOnly) R.string.summary_delete_only_exercise else R.string.summary_delete_exercise_body,
                    name,
                    sets,
                )
            },
        )
    }
    exercise.note?.let {
        // Na końcu wiersza zostaje całe miejsce na kosz, bo wiersz przycina to, co z niego wystaje.
        EditableNote(it, onEdit = onNote, onDelete = onNoteDelete, bottomOverlap = if (isExpanded) NoteOverlap else 4.dp)
    }
    if (isExpanded) SetTable(exercise, records = records)
}
