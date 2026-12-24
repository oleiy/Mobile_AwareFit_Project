package pl.hedrzak.awarefit.ui.training

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.plan.PlanCard

// Tymczasowa lista z wejściem do systemów i planów; właściwa zakładka to etap 5b.
@Composable
fun TrainingScreen(
    onSystemClick: (systemId: Long) -> Unit,
    onNewSystemClick: () -> Unit,
    onPlanClick: (planId: Long) -> Unit,
    onNewPlanClick: () -> Unit,
    snackbar: SnackbarHostState,
    viewModel: TrainingViewModel = viewModel(factory = TrainingViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    val buttons = @Composable {
        Column(Modifier.fillMaxWidth()) {
            AwareButton(onNewSystemClick, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.system_new))
            }
            FilledTonalButton(onNewPlanClick, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.plan_new_day))
            }
        }
    }
    when {
        state.isLoading -> Unit
        state.systems.isEmpty() && state.loosePlans.isEmpty() -> EmptyState(
            icon = R.drawable.ic_nav_training,
            title = stringResource(R.string.training_empty_title),
            body = stringResource(R.string.training_empty_body),
            action = buttons,
        )
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.systems.isNotEmpty()) {
                item(key = "systems") { SectionHeader(R.string.training_systems) }
                items(state.systems, key = { "system-${it.id}" }) { SystemCard(it) { onSystemClick(it.id) } }
            }
            if (state.loosePlans.isNotEmpty()) {
                item(key = "plans") { SectionHeader(R.string.training_loose_plans) }
                items(state.loosePlans, key = { "plan-${it.id}" }) { plan ->
                    PlanCard(plan, onEdit = { onPlanClick(plan.id) }, onDelete = { viewModel.onPlanDelete(plan.id) })
                }
            }
            item(key = "buttons") { buttons() }
        }
    }
}

@Composable
private fun SectionHeader(@StringRes text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SystemCard(system: TrainingSystem, onClick: () -> Unit) {
    AwareCard(Modifier.clip(CardDefaults.outlinedShape).clickable(onClick = onClick)) {
        Text(system.name, style = MaterialTheme.typography.titleMedium)
        Text(
            pluralStringResource(R.plurals.plan_count, system.plans.size, system.plans.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
