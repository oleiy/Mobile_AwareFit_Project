package pl.hedrzak.awarefit.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.InfoNote
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SetTableActions
import pl.hedrzak.awarefit.ui.component.UndoEffect
import pl.hedrzak.awarefit.ui.component.rememberSavingBack
import pl.hedrzak.awarefit.ui.format.formatLongDate

/** Serie jednego ćwiczenia z treningu (L4, L5), także dodawanego i takiego, które zastąpi inne. */
@Composable
fun SetsEditScreen(onClose: () -> Unit, viewModel: SetsEditViewModel = viewModel(factory = SetsEditViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val name = state.exercise?.name.orEmpty()
    val onSave = {
        focusManager.clearFocus()
        viewModel.onSave()
    }
    val onGuardedBack = rememberSavingBack(
        hasChanges = viewModel.hasChanges && !state.isClosed,
        body = stringResource(
            when {
                state.isNew -> R.string.sets_edit_unsaved_new
                state.replaced != null -> R.string.sets_edit_unsaved_swap
                else -> R.string.sets_edit_unsaved
            },
            name,
        ),
        onSave = onSave,
        onBack = onClose,
    )
    LaunchedEffect(state.isClosed) { if (state.isClosed) onClose() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)
    UndoEffect(state.deletedSet, stringResource(R.string.plan_set_deleted), snackbar, viewModel::onSetRestore, viewModel::onDeletedSetShown)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(
                    when {
                        state.isNew -> R.string.session_add_exercise
                        state.replaced != null -> R.string.session_swap_exercise
                        else -> R.string.sets_edit
                    },
                ),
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
        val exercise = state.exercise ?: return@AwareScaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AwareSection {
                Column {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        // Pusty trening w podsumowaniu może nie mieć jeszcze nazwy.
                        stringResource(
                            R.string.plan_joined,
                            state.workoutTitle.ifBlank { stringResource(R.string.start_empty_workout) },
                            formatLongDate(state.startedAt),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.replaced?.let {
                        Text(
                            stringResource(R.string.sets_edit_swap_info, it.name, setCountText(it)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val actions = remember(viewModel) {
                    SetTableActions(
                        onValuesChange = { setId, _, change -> viewModel.onValuesChange(setId, change) },
                        onDelete = viewModel::onSetDelete,
                        onFocusHandled = viewModel::onFocusHandled,
                    )
                }
                SetsEditor(
                    exercise = exercise.copy(sets = viewModel.sets),
                    actions = actions,
                    onAddSet = viewModel::onAddSet,
                    focus = state.focus,
                    invalid = state.invalid,
                    emptyError = when {
                        !state.isEmptyError -> null
                        state.isNew || state.replaced != null -> stringResource(R.string.sets_edit_empty_new)
                        else -> stringResource(R.string.sets_edit_empty)
                    },
                )
            }
            InfoNote(R.drawable.ic_info, stringResource(R.string.workout_edit_info))
        }
    }
    state.replaced?.takeIf { state.isSwapPending }?.let { replaced ->
        ConfirmDialog(
            title = stringResource(R.string.session_swap_title),
            body = stringResource(
                if (replaced.note == null) R.string.sets_edit_swap_body else R.string.sets_edit_swap_body_note,
                replaced.name,
                setCountText(replaced),
            ),
            confirmLabel = stringResource(R.string.session_swap_confirm),
            isDestructive = true,
            icon = R.drawable.ic_swap,
            onConfirm = viewModel::onSwapConfirmed,
            onDismiss = viewModel::onSwapDismissed,
        )
    }
}

@Composable
private fun setCountText(exercise: WorkoutExercise) =
    pluralStringResource(R.plurals.set_count, exercise.sets.size, exercise.sets.size)
