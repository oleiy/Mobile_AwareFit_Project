package pl.hedrzak.awarefit.ui.training

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.balance.BalanceSheet
import pl.hedrzak.awarefit.ui.balance.balance
import pl.hedrzak.awarefit.ui.balance.dayBalance
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.plan.SystemField
import pl.hedrzak.awarefit.ui.session.WorkoutStartViewModel
import pl.hedrzak.awarefit.ui.session.WorkoutStarter
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Zakładka Trening: wybrany system i jego plany (C1–C8). */
@Composable
fun TrainingScreen(
    onOpenSession: () -> Unit,
    onSystemClick: (systemId: Long) -> Unit,
    onNewSystemClick: () -> Unit,
    onPlanClick: (planId: Long) -> Unit,
    onNewPlanClick: (systemId: Long?) -> Unit,
    snackbar: SnackbarHostState,
    viewModel: TrainingViewModel = viewModel(factory = TrainingViewModel.Factory),
    starter: WorkoutStartViewModel = viewModel(factory = WorkoutStartViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)
    WorkoutStarter(starter, onOpenSession, snackbar)
    if (state.isLoading) return
    if (state.systems.isEmpty() && !state.hasLoosePlans) {
        NoPlans(onNewSystemClick, { onNewPlanClick(null) }, starter::onEmptyWorkoutClick)
        return
    }
    val system = state.selectedSystem
    // Wspólne dla systemów: nowy plan mógł trafić do innego niż ten, który było widać.
    var knownIds by rememberSaveable { mutableStateOf(state.allPlanIds) }
    var shownPlanId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isBalanceOpen by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SystemField(
                selectedId = system?.id,
                systems = state.systems,
                onSelect = viewModel::onSystemSelected,
                modifier = Modifier.weight(1f),
                hasNone = state.hasLoosePlans,
                onManageClick = onSystemClick,
                onNewClick = onNewSystemClick,
            )
            if (state.plans.isNotEmpty()) {
                OutlinedIconButton(
                    onClick = { isBalanceOpen = true },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.outlinedIconButtonColors(
                        containerColor = AwareColors.balanceContainer,
                        contentColor = AwareColors.onBalanceContainer,
                    ),
                    border = BorderStroke(2.dp, AwareColors.balanceOutline),
                ) {
                    Icon(painterResource(R.drawable.ic_balance), stringResource(R.string.balance_title), Modifier.size(28.dp))
                }
            }
        }
        if (state.plans.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_folder,
                title = stringResource(R.string.system_empty_title),
                body = stringResource(R.string.system_empty_body),
                isScrollable = false,
                action = {
                    AwareButton({ onNewPlanClick(system?.id) }, Modifier.fillMaxWidth()) {
                        IconLabel(R.drawable.ic_add, stringResource(R.string.plan_add))
                    }
                },
            )
        } else {
            // Każdy system ma własne miejsce przewinięcia, a następnego dnia zaczyna od nowego planu na dziś.
            key(system?.id, state.today) {
                PlanPager(
                    plans = state.plans,
                    today = state.today,
                    knownIds = knownIds,
                    onPlanShown = { shownPlanId = it },
                    onShown = { knownIds = (knownIds + it).distinct() },
                    onStart = starter::onPlanClick,
                    onEdit = onPlanClick,
                    onDelete = viewModel::onPlanDelete,
                )
            }
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Shortcuts(onNewSystemClick, { onNewPlanClick(system?.id) })
            EmptyWorkoutButton(starter::onEmptyWorkoutClick)
        }
    }
    if (isBalanceOpen && state.plans.isNotEmpty()) {
        // Przycisk stoi przy systemie, więc zaczynamy od całego tygodnia; druga zakładka to widoczny plan.
        val shownPlan = state.plans.find { it.id == shownPlanId } ?: state.plans.first()
        BalanceSheet(
            day = remember(shownPlan, state.muscles) { shownPlan.dayBalance(state.muscles) },
            system = remember(system, state.muscles) { system?.balance(state.muscles) },
            startsWithSystem = true,
            onDismiss = { isBalanceOpen = false },
        )
    }
}

@Composable
private fun NoPlans(onNewSystemClick: () -> Unit, onNewPlanClick: () -> Unit, onEmptyWorkoutClick: () -> Unit) {
    EmptyState(
        icon = R.drawable.ic_nav_training,
        title = stringResource(R.string.training_empty_title),
        body = stringResource(R.string.training_empty_body),
        action = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AwareButton(onNewSystemClick, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_add, stringResource(R.string.training_create_system))
                }
                OutlinedButton(onNewPlanClick, Modifier.fillMaxWidth()) {
                    IconLabel(R.drawable.ic_calendar, stringResource(R.string.training_create_plan))
                }
                EmptyWorkoutButton(onEmptyWorkoutClick)
            }
        },
    )
}

private val MIN_ROW_WIDTH = 360.dp

@Composable
private fun Shortcuts(onNewSystemClick: () -> Unit, onNewPlanClick: () -> Unit) {
    val padding = PaddingValues(horizontal = 8.dp, vertical = ButtonDefaults.ContentPadding.calculateTopPadding())
    val buttons = @Composable { modifier: Modifier ->
        OutlinedButton(onNewSystemClick, modifier, contentPadding = padding) {
            IconLabel(R.drawable.ic_folder, stringResource(R.string.system_new))
        }
        OutlinedButton(onNewPlanClick, modifier, contentPadding = padding) {
            IconLabel(R.drawable.ic_calendar, stringResource(R.string.plan_new_day))
        }
    }
    // Obok siebie mieszczą się tylko wtedy, gdy ekran jest dość szeroki dla tej wielkości tekstu.
    val width = LocalWindowInfo.current.containerDpSize.width / LocalDensity.current.fontScale
    if (width < MIN_ROW_WIDTH) {
        buttons(Modifier.fillMaxWidth())
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { buttons(Modifier.weight(1f)) }
    }
}

@Composable
private fun EmptyWorkoutButton(onClick: () -> Unit) {
    FilledTonalButton(onClick, Modifier.fillMaxWidth()) {
        IconLabel(R.drawable.ic_play, stringResource(R.string.start_empty_workout))
    }
}
