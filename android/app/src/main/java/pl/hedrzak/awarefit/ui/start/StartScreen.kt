package pl.hedrzak.awarefit.ui.start

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.PlanSummary
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.session.WorkoutStartViewModel
import pl.hedrzak.awarefit.ui.session.WorkoutStarter

/** Zakładka Start (B1, B4): słownik i plan na dziś. Passa, wykres i pomiary dojdą nad nimi. */
@Composable
fun StartScreen(
    onExercisesClick: () -> Unit,
    onPlanClick: (planId: Long) -> Unit,
    onOpenSession: () -> Unit,
    snackbar: SnackbarHostState,
    viewModel: StartViewModel = viewModel(factory = StartViewModel.Factory),
    starter: WorkoutStartViewModel = viewModel(factory = WorkoutStartViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutStarter(starter, onOpenSession, snackbar)
    if (state.isLoading) return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ExercisesShortcut(onExercisesClick)
        val plan = state.plan
        if (plan == null) {
            NoPlanCard(starter::onEmptyWorkoutClick)
        } else {
            TodayPlanCard(
                plan = plan,
                systemName = state.systemName,
                onStart = { starter.onPlanClick(plan.id) },
                onAddExercises = { onPlanClick(plan.id) },
                onEmptyWorkoutClick = starter::onEmptyWorkoutClick,
            )
        }
    }
}

@Composable
private fun ExercisesShortcut(onClick: () -> Unit) {
    AwareCard(Modifier.clip(CardDefaults.outlinedShape).clickable(role = Role.Button, onClick = onClick)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_book), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.exercises_title), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TodayPlanCard(
    plan: PlanSummary,
    systemName: String?,
    onStart: () -> Unit,
    onAddExercises: () -> Unit,
    onEmptyWorkoutClick: () -> Unit,
) {
    AwareCard {
        Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
            SecondaryText(stringResource(R.string.start_today_plan))
            Text(plan.name, style = MaterialTheme.typography.titleLarge)
            SecondaryText(
                listOfNotNull(
                    systemName,
                    if (plan.exerciseCount == 0) {
                        stringResource(R.string.plan_no_exercises)
                    } else {
                        pluralStringResource(R.plurals.exercises_count, plan.exerciseCount, plan.exerciseCount)
                    },
                ).joinToString(" · "),
            )
        }
        // Zwykły przycisk ma po 4 dp pola dotyku nad i pod sobą; przy dużym tekście już nie, więc odstęp dajemy cały.
        val buttonGap = if (LocalDensity.current.fontScale >= 1.3f) 12.dp else 4.dp
        Column(verticalArrangement = Arrangement.spacedBy(buttonGap)) {
            // Plan bez ćwiczeń nie ma czego zaczynać, tak samo jak w zakładce Trening.
            if (plan.exerciseCount == 0) {
                AwareButton(onAddExercises, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_add, stringResource(R.string.training_add_exercises))
                }
            } else {
                AwareButton(onStart, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_play, stringResource(R.string.training_start))
                }
            }
            FilledTonalButton(onEmptyWorkoutClick, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.start_empty_workout))
            }
        }
    }
}

@Composable
private fun NoPlanCard(onEmptyWorkoutClick: () -> Unit) {
    AwareCard {
        Text(
            stringResource(R.string.start_no_plan_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.start_no_plan_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AwareButton(onEmptyWorkoutClick, Modifier.fillMaxWidth()) {
            IconLabel(R.drawable.ic_play, stringResource(R.string.start_empty_workout))
        }
    }
}

@Composable
private fun SecondaryText(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)
