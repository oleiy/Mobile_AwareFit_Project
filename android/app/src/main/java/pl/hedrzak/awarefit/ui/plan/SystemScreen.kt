package pl.hedrzak.awarefit.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.weeklySetCount
import pl.hedrzak.awarefit.domain.model.TrainingSystem
import pl.hedrzak.awarefit.ui.balance.BalanceRow
import pl.hedrzak.awarefit.ui.balance.BalanceSheet
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.OptionsMenu
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.contentWidth
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** System treningowy i jego plany (I3–I6). */
@Composable
fun SystemScreen(
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    onAddPlanClick: () -> Unit,
    onPlanClick: (planId: Long) -> Unit,
    viewModel: SystemViewModel = viewModel(factory = SystemViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    var isBalanceOpen by rememberSaveable { mutableStateOf(false) }
    val system = state.system
    val hasDescription = system?.description != null

    LaunchedEffect(state.isClosed) { if (state.isClosed) onBack() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSaveRetry, viewModel::onSaveErrorDismiss)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = system?.name.orEmpty(),
                navigationIcon = { BackButton(onBack) },
                actions = {
                    OptionsMenu(
                        description = stringResource(R.string.action_more),
                        options = listOf(
                            MenuOption(R.drawable.ic_edit, stringResource(R.string.system_rename), onEditClick),
                        ),
                        delete = MenuOption(R.drawable.ic_delete, stringResource(R.string.system_delete)) {
                            isDeleting = true
                        },
                    )
                },
            )
        },
        bottomBar = {
            if (!system?.plans.isNullOrEmpty()) {
                Surface(color = AwareColors.surfaceBar) {
                    AddPlanButton(
                        onAddPlanClick,
                        Modifier.contentWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            system == null -> Unit
            // Długi opis przy dużym tekście wypchnąłby przycisk, więc przewija się razem z nim.
            system.plans.isEmpty() -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .then(if (hasDescription) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            ) {
                Description(system, Modifier.padding(16.dp))
                EmptyState(
                    icon = R.drawable.ic_folder,
                    title = stringResource(R.string.system_empty_title),
                    body = stringResource(R.string.system_empty_body),
                    isScrollable = !hasDescription,
                    action = { AddPlanButton(onAddPlanClick, Modifier.fillMaxWidth()) },
                )
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
            ) {
                if (system.description != null) {
                    item(key = "description") { Description(system, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 12.dp)) }
                }
                state.balance?.let { item(key = "balance") { BalanceRow(it.balance, onClick = { isBalanceOpen = true }) } }
                item(key = "header") {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PlansHeader(system)
                }
                items(system.plans, key = { it.id }) { plan ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PlanRow(plan, onEdit = { onPlanClick(plan.id) }, onDelete = { viewModel.onPlanDelete(plan.id) })
                }
            }
        }
    }

    state.balance?.let {
        if (isBalanceOpen) BalanceSheet(day = null, system = it, onDismiss = { isBalanceOpen = false })
    }
    if (isDeleting && system != null) {
        val count = system.plans.size
        ConfirmDialog(
            title = stringResource(R.string.system_delete_title),
            body = if (count == 0) {
                stringResource(R.string.system_delete_body_empty, system.name)
            } else {
                pluralStringResource(R.plurals.system_delete_body, count, count, system.name)
            },
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                isDeleting = false
                viewModel.onSystemDelete()
            },
            onDismiss = { isDeleting = false },
        )
    }
}

@Composable
private fun AddPlanButton(onClick: () -> Unit, modifier: Modifier) {
    AwareButton(onClick, modifier) { IconLabel(R.drawable.ic_add, stringResource(R.string.plan_add)) }
}

@Composable
private fun Description(system: TrainingSystem, modifier: Modifier = Modifier) {
    if (system.description != null) {
        Text(
            system.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlansHeader(system: TrainingSystem) {
    val weeklySets = weeklySetCount(system.plans)
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.system_plans, system.plans.size),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            pluralStringResource(R.plurals.weekly_set_count, weeklySets, weeklySets),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
