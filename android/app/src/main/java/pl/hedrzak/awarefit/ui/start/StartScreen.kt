package pl.hedrzak.awarefit.ui.start

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.session.WorkoutStartViewModel
import pl.hedrzak.awarefit.ui.session.WorkoutStarter

// Tymczasowa treść Startu z wejściem do treningu i słownika; właściwy ekran to etap 6.
@Composable
fun StartScreen(
    onExercisesClick: () -> Unit,
    onOpenSession: () -> Unit,
    snackbar: SnackbarHostState,
    viewModel: WorkoutStartViewModel = viewModel(factory = WorkoutStartViewModel.Factory),
) {
    WorkoutStarter(viewModel, onOpenSession, snackbar)
    EmptyState(
        icon = R.drawable.ic_nav_start,
        title = stringResource(R.string.coming_soon_title),
        body = stringResource(R.string.coming_soon_body),
        action = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AwareButton(onClick = viewModel::onEmptyWorkoutClick) { Text(stringResource(R.string.start_empty_workout)) }
                FilledTonalButton(onClick = onExercisesClick) { Text(stringResource(R.string.exercises_title)) }
            }
        },
    )
}
