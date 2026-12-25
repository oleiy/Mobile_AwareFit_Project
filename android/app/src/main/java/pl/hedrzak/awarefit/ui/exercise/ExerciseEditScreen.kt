package pl.hedrzak.awarefit.ui.exercise

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Muscle
import pl.hedrzak.awarefit.domain.validation.EXERCISE_NAME_MAX
import pl.hedrzak.awarefit.domain.validation.INSTRUCTION_MAX
import pl.hedrzak.awarefit.domain.validation.TIP_MAX
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.ChoiceRow
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.PhotoErrorEffect
import pl.hedrzak.awarefit.ui.component.PhotoSheet
import pl.hedrzak.awarefit.ui.component.PickerField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.rememberGuardedBack

private enum class EditSheet { LOG_TYPE, MUSCLE, SECONDARY, FUNCTION }

/** Własne ćwiczenie: wymagane są nazwa i partia główna, reszta jest nieobowiązkowa albo ma wartość domyślną. */
@Composable
fun ExerciseEditScreen(
    onBack: () -> Unit,
    onSaved: (exerciseId: Long) -> Unit,
    viewModel: ExerciseEditViewModel = viewModel(factory = ExerciseEditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    var sheet by rememberSaveable { mutableStateOf<EditSheet?>(null) }
    var isPhotoOpen by rememberSaveable { mutableStateOf(false) }
    val onGuardedBack = rememberGuardedBack(viewModel.hasChanges && state.savedId == null) {
        viewModel.onLeave()
        onBack()
    }
    LaunchedEffect(state.savedId) { state.savedId?.let(onSaved) }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)
    PhotoErrorEffect(state.hasPhotoError, snackbar, viewModel::onPhotoErrorDismiss)
    PhotoSheet(stringResource(R.string.exercise_photo), viewModel.photoPath != null, isPhotoOpen, viewModel) {
        isPhotoOpen = false
    }

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(if (viewModel.isNew) R.string.exercise_new else R.string.exercise_edit),
                navigationIcon = {
                    IconButton(onClick = onGuardedBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                    }
                },
                actions = {
                    Button(viewModel::onSave, Modifier.padding(horizontal = 8.dp), enabled = viewModel.hasChanges) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) return@AwareScaffold
        val form = viewModel.form
        val muscle = state.muscles.find { it.id == form.muscleId }
        fun open(target: EditSheet): () -> Unit = {
            // Klawiatura zasłaniałaby arkusz.
            focusManager.clearFocus()
            sheet = target
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CountedTextField(
                value = form.name,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.exercise_name),
                maxLength = EXERCISE_NAME_MAX,
                error = if (state.hasNameError) stringResource(R.string.exercise_name_error) else null,
                shouldFocus = state.focus == ExerciseField.NAME,
                onFocusHandled = viewModel::onFocusHandled,
                onLeft = viewModel::onNameLeft,
            )
            PickerField(
                value = when {
                    form.isCardio -> stringResource(R.string.exercises_cardio)
                    else -> muscle?.name.orEmpty()
                },
                label = stringResource(R.string.exercise_muscle),
                icon = R.drawable.ic_chevron_down,
                onClick = open(EditSheet.MUSCLE),
                error = if (state.hasMuscleError) stringResource(R.string.exercise_muscle_error) else null,
                shouldShow = state.focus == ExerciseField.MUSCLE,
                onShown = viewModel::onFocusHandled,
            )
            if (muscle != null && muscle.functions.size > 1) {
                PickerField(
                    value = muscle.functions.filter { it.id in form.functionIds }.joinToString { it.name }.capitalized(),
                    label = stringResource(R.string.exercise_function),
                    icon = R.drawable.ic_chevron_down,
                    onClick = open(EditSheet.FUNCTION),
                    hint = stringResource(R.string.exercise_function_hint),
                )
            }
            if (!form.isCardio) {
                PickerField(
                    value = state.muscles.filter { it.id in form.secondaryMuscleIds }.joinToString { it.name },
                    label = stringResource(R.string.exercise_secondary),
                    icon = R.drawable.ic_chevron_down,
                    onClick = open(EditSheet.SECONDARY),
                    hint = stringResource(R.string.exercise_secondary_hint),
                )
            }
            PickerField(
                value = stringResource(form.logType.label),
                label = stringResource(R.string.exercise_log_type),
                icon = R.drawable.ic_chevron_down,
                onClick = open(EditSheet.LOG_TYPE),
                hint = stringResource(if (form.isUsed) R.string.exercise_log_type_locked else R.string.exercise_log_type_hint),
                isEnabled = !form.isUsed,
            )
            PhotoField(viewModel.photoPath, form.name) {
                focusManager.clearFocus()
                isPhotoOpen = true
            }
            CountedTextField(
                value = form.instruction,
                onValueChange = viewModel::onInstructionChange,
                label = stringResource(R.string.exercise_instruction),
                maxLength = INSTRUCTION_MAX,
                hint = stringResource(R.string.exercise_instruction_hint),
                isSingleLine = false,
            )
            CountedTextField(
                value = form.tip,
                onValueChange = viewModel::onTipChange,
                label = stringResource(R.string.exercise_tip),
                maxLength = TIP_MAX,
                isSingleLine = false,
            )
        }
        ChoiceSheets(sheet, state, viewModel) { sheet = null }
    }
}

@Composable
private fun PhotoField(path: String?, name: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (path != null) ExercisePhoto(path, name)
        FilledTonalButton(onClick, Modifier.fillMaxWidth()) {
            IconLabel(
                R.drawable.ic_camera,
                stringResource(if (path == null) R.string.exercise_photo_add else R.string.exercise_photo_change),
            )
        }
    }
}

@Composable
private fun ChoiceSheets(sheet: EditSheet?, state: ExerciseEditUiState, viewModel: ExerciseEditViewModel, onDismiss: () -> Unit) {
    val form = viewModel.form
    when (sheet) {
        null -> {}
        EditSheet.LOG_TYPE -> ChoiceSheet(R.string.exercise_log_type, onDismiss) {
            items(LogType.entries) { type ->
                ChoiceRow(stringResource(type.label), type == form.logType, stringResource(type.example)) {
                    viewModel.onLogTypeChange(type)
                    onDismiss()
                }
            }
        }
        EditSheet.MUSCLE -> TileSheet(R.string.exercise_muscle_title, onDismiss) {
            MuscleTiles(
                tiles = state.muscles.map { it.toTile() },
                selectedIds = setOfNotNull(form.muscleId),
                onClick = { id ->
                    viewModel.onMuscleChange(state.muscles.first { it.id == id })
                    onDismiss()
                },
                isMulti = false,
            )
            CardioTile(
                form.isCardio,
                onClick = {
                    viewModel.onMuscleChange(null)
                    onDismiss()
                },
                isMulti = false,
            )
        }
        EditSheet.SECONDARY -> TileSheet(R.string.exercise_secondary, onDismiss, hasDone = true) {
            MuscleTiles(
                tiles = state.muscles.filter { it.id != form.muscleId }.map { it.toTile() },
                selectedIds = form.secondaryMuscleIds,
                onClick = viewModel::onSecondaryToggle,
            )
        }
        EditSheet.FUNCTION -> ChoiceSheet(R.string.exercise_function, onDismiss, hasDone = true) {
            items(state.muscles.find { it.id == form.muscleId }?.functions.orEmpty()) { function ->
                ChoiceRow(function.name.capitalized(), function.id in form.functionIds, isMulti = true) {
                    viewModel.onFunctionToggle(function.id)
                }
            }
        }
    }
}

@Composable
private fun ChoiceSheet(@StringRes title: Int, onDismiss: () -> Unit, hasDone: Boolean = false, rows: LazyListScope.() -> Unit) =
    EditSheetFrame(title, onDismiss, hasDone) { LazyColumn(Modifier.weight(1f, fill = false), content = rows) }

/** Te same kafelki co w filtrze słownika. */
@Composable
private fun TileSheet(@StringRes title: Int, onDismiss: () -> Unit, hasDone: Boolean = false, tiles: @Composable () -> Unit) =
    EditSheetFrame(title, onDismiss, hasDone) {
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { tiles() }
    }

/** [hasDone]: wybór kilku pozycji, więc dotknięcie jednej nie zamyka arkusza. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSheetFrame(
    @StringRes title: Int,
    onDismiss: () -> Unit,
    hasDone: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Od razu cały: w połowie wysokości „Gotowe” byłoby niewidoczne.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(title), onDismiss)
        content()
        if (hasDone) {
            FilledTonalButton(onDismiss, Modifier.fillMaxWidth().padding(16.dp)) { Text(stringResource(R.string.action_done)) }
        }
    }
}

private fun Muscle.toTile() = MuscleTile(id, name, imagePath, isLowerBody)

private fun String.capitalized() = replaceFirstChar { it.uppercase() }

@get:StringRes
private val LogType.label: Int
    get() = when (this) {
        LogType.WEIGHT_REPS -> R.string.log_type_weight_reps
        LogType.REPS -> R.string.log_type_reps
        LogType.TIME -> R.string.log_type_time
        LogType.DISTANCE_WEIGHT -> R.string.log_type_distance_weight
        LogType.LOAD_REPS -> R.string.log_type_load_reps
        LogType.TIME_WEIGHT -> R.string.log_type_time_weight
        LogType.DISTANCE_TIME -> R.string.log_type_distance_time
    }

@get:StringRes
private val LogType.example: Int
    get() = when (this) {
        LogType.WEIGHT_REPS -> R.string.log_type_weight_reps_example
        LogType.REPS -> R.string.log_type_reps_example
        LogType.TIME -> R.string.log_type_time_example
        LogType.DISTANCE_WEIGHT -> R.string.log_type_distance_weight_example
        LogType.LOAD_REPS -> R.string.log_type_load_reps_example
        LogType.TIME_WEIGHT -> R.string.log_type_time_weight_example
        LogType.DISTANCE_TIME -> R.string.log_type_distance_time_example
    }
