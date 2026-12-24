package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.WEEK_TARGET
import pl.hedrzak.awarefit.domain.model.TrainedGroup
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.BalanceStatusText
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.ShareRow
import pl.hedrzak.awarefit.ui.component.StatsCard
import pl.hedrzak.awarefit.ui.component.balanceStatusText
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatNumber

private const val MONTH_DAYS = 30

/** Balans partii z zapisanych treningów (J13). */
@Composable
fun ShareScreen(onBack: () -> Unit, viewModel: ShareViewModel = viewModel(factory = ShareViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val balance = state.balance
    Scaffold(
        topBar = {
            AwareTopBar(stringResource(R.string.share_title), navigationIcon = { BackButton(onBack) })
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "days") { DaysToggle(state.days, viewModel::onDaysSelected) }
            item(key = "stats") {
                StatsCard(
                    formatNumber(balance.setCount, maxDecimals = 1) to stringResource(R.string.share_sets),
                    stringResource(
                        R.string.balance_of,
                        balance.trained.size,
                        balance.trained.size + balance.skipped.size,
                    ) to stringResource(R.string.share_groups),
                    formatNumber(balance.skipped.size) to stringResource(R.string.share_skipped),
                )
            }
            if (balance.trained.isEmpty()) {
                item(key = "empty") { MutedText(stringResource(R.string.share_empty, state.days)) }
            } else {
                item(key = "header") {
                    val count = balance.trained.size
                    Header(stringResource(R.string.share_header, pluralStringResource(R.plurals.group_count, count, count)))
                }
                items(balance.trained, key = { it.group.id }) { item ->
                    AwareCard {
                        ShareRow(item, balance.trained.first().share) { Status(item, state.days) }
                    }
                }
                item(key = "note") { MutedText(stringResource(R.string.balance_helpers)) }
            }
            if (balance.skipped.isNotEmpty()) {
                item(key = "skipped") {
                    Header(stringResource(R.string.share_skipped_header, state.days, balance.skipped.size))
                }
                item(key = "skippedGroups") { SkippedCard(balance.skipped) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DaysToggle(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        listOf(
            WEEK_DAYS to ButtonGroupDefaults.connectedLeadingButtonShapes(),
            MONTH_DAYS to ButtonGroupDefaults.connectedTrailingButtonShapes(),
        ).forEach { (days, shapes) ->
            val isSelected = days == selected
            ToggleButton(
                checked = isSelected,
                onCheckedChange = { onSelect(days) },
                shapes = shapes,
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) {
                val label = stringResource(R.string.share_days, days)
                if (isSelected) IconLabel(R.drawable.ic_check, label) else Text(label)
            }
        }
    }
}

/** Cel jest tygodniowy, więc dłuższy okres porównujemy średnią. */
@Composable
private fun Status(item: TrainedGroup, days: Int) {
    val text = balanceStatusText(item.status, WEEK_TARGET)
    BalanceStatusText(
        item.status,
        if (days == WEEK_DAYS) {
            text
        } else {
            stringResource(R.string.share_weekly_average, text, formatNumber(item.weeklySets, maxDecimals = 1))
        },
    )
}

@Composable
private fun SkippedCard(groups: List<TrainedGroup>) {
    AwareCard {
        groups.forEach { item ->
            Box(Modifier.semantics(mergeDescendants = true) {}) {
                NameValueRow(name = { Text(item.group.name, it, style = MaterialTheme.typography.bodyLarge) }) {
                    Text(
                        item.lastAt?.let { stringResource(R.string.share_last, formatDate(it)) }
                            ?: stringResource(R.string.share_never),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 4.dp).semantics { heading() },
    )
}
