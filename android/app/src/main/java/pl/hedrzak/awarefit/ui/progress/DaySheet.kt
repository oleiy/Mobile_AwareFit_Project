package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.animateHeight
import pl.hedrzak.awarefit.ui.format.formatFullDate
import pl.hedrzak.awarefit.ui.history.WorkoutExercises
import pl.hedrzak.awarefit.ui.history.WorkoutSummary
import pl.hedrzak.awarefit.ui.history.expandLabel

/** Treningi z dnia wybranego w kalendarzu (J4). Dotknięcie rozwija cały trening, jak w Historii. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(workouts: List<HistoryWorkout>, onOpenHistory: (workoutId: Long) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // „Czwartek, 19 listopada 2026”: data bez godziny z pierwszego wiersza.
        SheetHeader(formatFullDate(workouts.first().workout.startedAt).substringBeforeLast(", "), onDismiss)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            workouts.forEachIndexed { index, item ->
                key(item.workout.id) {
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DayWorkout(item) { onOpenHistory(item.workout.id) }
                }
            }
        }
    }
}

@Composable
private fun DayWorkout(item: HistoryWorkout, onOpenHistory: () -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            // Sam gest, bez `clickable`: czytnik ekranu ma przycisk w nagłówku, a serie czyta osobno.
            .pointerInput(Unit) { detectTapGestures { isExpanded = !isExpanded } }
            .animateHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.clickable(onClickLabel = expandLabel(isExpanded)) { isExpanded = !isExpanded },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WorkoutSummary(item, Modifier.weight(1f), hasTime = true, hasNote = isExpanded)
            Icon(
                painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isExpanded) WorkoutExercises(item, actions = null)
        FilledTonalButton(onOpenHistory, Modifier.fillMaxWidth()) {
            IconLabel(R.drawable.ic_nav_history, stringResource(R.string.calendar_open_history))
        }
    }
}
