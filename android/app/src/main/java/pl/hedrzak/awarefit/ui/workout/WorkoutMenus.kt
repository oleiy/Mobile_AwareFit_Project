package pl.hedrzak.awarefit.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.OptionsMenu
import pl.hedrzak.awarefit.ui.exercise.SwapSheet

/** Przejścia do ekranów edycji, wspólne dla Historii i podsumowania. */
class WorkoutEditActions(
    val onEdit: (workoutId: Long) -> Unit,
    val onAddExercise: (workoutId: Long) -> Unit,
    val onEditSets: (workoutId: Long, workoutExerciseId: Long) -> Unit,
    val onSwap: (workoutId: Long, exercise: WorkoutExercise, isSimilar: Boolean) -> Unit,
)

/** Menu treningu (H9, L1). Usuwanie jest tylko w Historii. */
@Composable
fun WorkoutMenu(description: String, onEdit: () -> Unit, onAddExercise: () -> Unit, delete: MenuOption? = null) {
    OptionsMenu(
        description = description,
        options = listOf(
            MenuOption(R.drawable.ic_edit, stringResource(R.string.workout_edit), onEdit),
            MenuOption(R.drawable.ic_add, stringResource(R.string.session_add_exercise), onAddExercise),
        ),
        delete = delete,
    )
}

/** Menu ćwiczenia razem z wyborem rodzaju zamiany (N1) i pytaniem przed usunięciem (L2, L3, L8, L9). */
@Composable
fun WorkoutExerciseMenu(
    exercise: WorkoutExercise,
    /** Puste = serie są już na tym samym ekranie. */
    onEditSets: (() -> Unit)?,
    onSwap: (isSimilar: Boolean) -> Unit,
    onDelete: () -> Unit,
    deleteTitle: String,
    /** Dostaje nazwę ćwiczenia i liczbę serii, np. „Przysiad”, „4 serie”. */
    deleteBody: @Composable (name: String, sets: String) -> String,
    modifier: Modifier = Modifier,
    /** Puste = notatkę zmienia się w „Edytuj trening”. */
    onNote: (() -> Unit)? = null,
) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    var isSwapping by rememberSaveable { mutableStateOf(false) }
    OptionsMenu(
        description = stringResource(R.string.session_exercise_options, exercise.name),
        options = listOfNotNull(
            onEditSets?.let { MenuOption(R.drawable.ic_edit, stringResource(R.string.sets_edit), it) },
            MenuOption(R.drawable.ic_swap, stringResource(R.string.session_swap_exercise)) { isSwapping = true },
            onNote?.let { MenuOption(R.drawable.ic_note, stringResource(R.string.note_exercise), it) },
        ),
        delete = MenuOption(R.drawable.ic_delete, stringResource(R.string.workout_delete_exercise)) { isDeleting = true },
        modifier = modifier,
    )
    if (isSwapping) {
        SwapSheet(
            exercise = exercise,
            onPick = {
                isSwapping = false
                onSwap(it)
            },
            onDismiss = { isSwapping = false },
        )
    }
    if (isDeleting) {
        ConfirmDialog(
            title = deleteTitle,
            body = deleteBody(
                exercise.name,
                pluralStringResource(R.plurals.set_count, exercise.sets.size, exercise.sets.size),
            ),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                isDeleting = false
                onDelete()
            },
            onDismiss = { isDeleting = false },
        )
    }
}
