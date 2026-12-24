package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.RecordRow
import pl.hedrzak.awarefit.ui.component.ShareRow
import pl.hedrzak.awarefit.ui.component.recordGainText
import pl.hedrzak.awarefit.ui.component.recordName
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatLongDate

/** Tyle pominiętych partii wymieniamy z nazwy. */
private const val NAMED_SKIPPED = 3

/** Zakładka Progres: ostatnie rekordy (J5) i balans partii (J6). Wykres i kalendarz dojdą w etapie 9. */
@Composable
fun ProgressScreen(
    onRecordsClick: () -> Unit,
    onBalanceClick: () -> Unit,
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isLoading) return
    if (!state.hasWorkouts) {
        EmptyState(
            icon = R.drawable.ic_nav_progress,
            title = stringResource(R.string.progress_empty_title),
            body = stringResource(R.string.progress_empty_body),
        )
        return
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RecordsCard(state.recentRecords, onRecordsClick)
        BalanceCard(state.weekBalance, onBalanceClick)
    }
}

@Composable
private fun CardHeader(title: String, action: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        action()
    }
}

@Composable
internal fun MutedText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun RecordsCard(records: List<PersonalRecord>, onAllClick: () -> Unit) {
    AwareCard {
        CardHeader(stringResource(R.string.progress_records)) {
            if (records.isNotEmpty()) {
                TextButton(onAllClick) { Text(stringResource(R.string.progress_all_records)) }
            }
        }
        if (records.isEmpty()) MutedText(stringResource(R.string.records_empty_body))
        records.forEachIndexed { index, record ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PersonalRecordRow(record, formatDate(record.startedAt))
        }
    }
}

@Composable
internal fun PersonalRecordRow(record: PersonalRecord, date: String, modifier: Modifier = Modifier) {
    RecordRow(
        title = record.exerciseName,
        subtitle = stringResource(R.string.plan_joined, recordName(record.type, record.logType), date),
        value = recordValueText(record.type, record.value, record.logType),
        gain = recordGainText(record),
        modifier = modifier,
    )
}

@Composable
private fun BalanceCard(balance: TrainedBalance, onAllClick: () -> Unit) {
    AwareCard {
        CardHeader(stringResource(R.string.share_title)) {
            Text(
                stringResource(R.string.progress_last_week),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (balance.trained.isEmpty()) {
            MutedText(stringResource(R.string.share_empty_week))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                balance.trained.forEach { ShareRow(it, balance.trained.first().share) }
            }
            SkippedText(balance)
        }
        TextButton(onAllClick, Modifier.align(Alignment.End)) { Text(stringResource(R.string.progress_all_groups)) }
    }
}

/** „Pominięte w 7 dniach: Brzuch, Łydki, Biceps i 4 inne”. */
@Composable
private fun SkippedText(balance: TrainedBalance) {
    val skipped = balance.skipped
    if (skipped.isEmpty()) return
    val names = skipped.take(NAMED_SKIPPED).joinToString { it.group.name }
    val rest = skipped.size - NAMED_SKIPPED
    val text = if (rest > 0) {
        stringResource(R.string.progress_skipped_more, names, rest)
    } else {
        stringResource(R.string.progress_skipped, names)
    }
    // Nogi są pominięte dopiero wtedy, gdy nie było żadnej z ich partii.
    val lastLegs = skipped.filter { it.group.isLowerBody }.mapNotNull { it.lastAt }.maxOrNull()
        .takeIf { balance.trained.none { it.group.isLowerBody } }
    MutedText(
        listOfNotNull(text, lastLegs?.let { stringResource(R.string.progress_last_legs, formatLongDate(it)) }).joinToString(" "),
    )
}
