package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.SheetOption
import pl.hedrzak.awarefit.ui.format.formatCountdown

class ExerciseOptionActions(
    val onSwap: () -> Unit,
    val onSkip: (isSkipped: Boolean) -> Unit,
    val onReorder: () -> Unit,
    val onRestTime: () -> Unit,
    /** Puste = ćwiczenie bez sztangi. */
    val onPlates: (() -> Unit)?,
    val onDetails: () -> Unit,
    val onDelete: () -> Unit,
)

/** Opcje ćwiczenia w trwającym treningu (E5). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseOptionsSheet(
    exercise: WorkoutExercise,
    /** Są co najmniej dwa ćwiczenia, które można przestawić. */
    canReorder: Boolean,
    actions: ExerciseOptionActions,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // Od razu cały, żeby ostatnia akcja nie chowała się pod krawędzią.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.session_options_title), onDismiss)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            )
            SheetOption(R.drawable.ic_swap, stringResource(R.string.session_swap_exercise), actions.onSwap)
            if (exercise.isSkipped) {
                SheetOption(
                    R.drawable.ic_undo,
                    stringResource(R.string.session_restore_exercise),
                    { actions.onSkip(false) },
                )
            } else {
                SheetOption(
                    R.drawable.ic_skip,
                    stringResource(R.string.session_skip_exercise),
                    { actions.onSkip(true) },
                    isEnabled = !exercise.isCompleted,
                )
            }
            SheetOption(
                R.drawable.ic_reorder,
                stringResource(R.string.reorder_open),
                actions.onReorder,
                isEnabled = canReorder,
            )
            SheetOption(
                R.drawable.ic_timer,
                stringResource(R.string.rest_time_title),
                actions.onRestTime,
                value = formatCountdown(exercise.restSeconds),
            )
            actions.onPlates?.let { SheetOption(R.drawable.ic_nav_training, stringResource(R.string.plates_title), it) }
            SheetOption(R.drawable.ic_info, stringResource(R.string.session_exercise_details), actions.onDetails)
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.outlineVariant)
            SheetOption(
                R.drawable.ic_delete,
                stringResource(R.string.session_delete_exercise),
                actions.onDelete,
                colors.error,
            )
        }
    }
}
