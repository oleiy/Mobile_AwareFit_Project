package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.format.formatFullDate
import pl.hedrzak.awarefit.ui.history.WorkoutSummary

/** Treningi z dnia wybranego w kalendarzu (J4). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DaySheet(workouts: List<HistoryWorkout>, onOpenHistory: (workoutId: Long) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // „Czwartek, 19 listopada 2026”: data bez godziny z pierwszego wiersza.
        SheetHeader(formatFullDate(workouts.first().workout.startedAt).substringBefore(" · "), onDismiss)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            workouts.forEach { item ->
                AwareCard(Modifier.semantics(mergeDescendants = true) {}, MaterialTheme.colorScheme.surfaceContainerHigh) {
                    WorkoutSummary(item, formatFullDate(item.workout.startedAt).substringAfter(" · "))
                }
            }
            FilledTonalButton({ onOpenHistory(workouts.last().workout.id) }, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_nav_history, stringResource(R.string.calendar_open_history))
            }
        }
    }
}
