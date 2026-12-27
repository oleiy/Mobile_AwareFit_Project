package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.WEEK_TARGET
import pl.hedrzak.awarefit.domain.model.TrainedGroup
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.BalanceStatusText
import pl.hedrzak.awarefit.ui.component.GroupNamesText
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.ShareRow
import pl.hedrzak.awarefit.ui.component.StatItem
import pl.hedrzak.awarefit.ui.component.StatPanel
import pl.hedrzak.awarefit.ui.component.ViewToggle
import pl.hedrzak.awarefit.ui.component.balanceStatusText
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatNumber

private const val MONTH_DAYS = 30

/** Balans partii z zapisanych treningów (J13). */
@Composable
fun ShareScreen(onBack: () -> Unit, viewModel: ShareViewModel = viewModel(factory = ShareViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val balance = state.balance
    AwareScaffold(
        topBar = {
            AwareTopBar(stringResource(R.string.share_title), navigationIcon = { BackButton(onBack) })
        },
    ) { padding ->
        if (state.isLoading) return@AwareScaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "days") {
                // Przyciski mają po 8 dp pola dotyku nad i pod sobą, więc widać zwykłe 16 i 12 dp.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ViewToggle(
                        options = listOf(WEEK_DAYS, MONTH_DAYS).map { it to stringResource(R.string.share_days, it) },
                        selected = state.days,
                        onSelect = viewModel::onDaysSelected,
                    )
                    val groupCount = balance.trained.size + balance.skipped.size
                    StatPanel(
                        StatItem(formatNumber(balance.setCount, maxDecimals = 1), stringResource(R.string.share_sets)),
                        listOf(
                            StatItem(
                                stringResource(R.string.balance_of, balance.trained.size, groupCount),
                                stringResource(R.string.share_groups),
                                fraction = if (groupCount == 0) 0f else balance.trained.size / groupCount.toFloat(),
                            ),
                            StatItem(formatNumber(balance.skipped.size), stringResource(R.string.share_skipped)),
                        ),
                    )
                }
            }
            if (balance.trained.isEmpty()) {
                item(key = "empty") { MutedText(stringResource(R.string.share_empty, state.days)) }
            } else {
                item(key = "header") {
                    val count = balance.trained.size
                    Header(stringResource(R.string.share_header, pluralStringResource(R.plurals.group_count, count, count)))
                }
                itemsIndexed(balance.trained, key = { _, item -> item.group.id }) { index, item ->
                    if (index > 0) HorizontalDivider(Modifier.padding(bottom = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    AwareSection { ShareRow(item) { Status(item, state.days) } }
                }
                item(key = "note") { AwareSection { MutedText(stringResource(R.string.balance_helpers)) } }
            }
            if (balance.skipped.isNotEmpty()) {
                item(key = "skipped") {
                    Header(stringResource(R.string.share_skipped_header, state.days, balance.skipped.size))
                }
                item(key = "skippedGroups") { SkippedGroups(balance.skipped) }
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
private fun SkippedGroups(groups: List<TrainedGroup>) {
    AwareSection {
        groups.forEach { item ->
            Box(Modifier.semantics(mergeDescendants = true) {}) {
                NameValueRow(name = { GroupNamesText(listOf(item.group.name), it) }) {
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
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp).semantics { heading() },
    )
}
