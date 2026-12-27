package pl.hedrzak.awarefit.ui.measurement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.MeasuredValue
import pl.hedrzak.awarefit.domain.calc.MeasurementEntry
import pl.hedrzak.awarefit.domain.calc.latestValues
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.StatGrid
import pl.hedrzak.awarefit.ui.component.StatItem
import pl.hedrzak.awarefit.ui.format.formatDate

/** Ostatnie pomiary na profilu (K2, K5) albo zachęta do pierwszego (K3). */
@Composable
fun MeasurementsSection(history: List<MeasurementEntry>, onAddClick: () -> Unit, onHistoryClick: () -> Unit) {
    val last = history.firstOrNull()
    AwareSection {
        NameValueRow(
            name = {
                Text(
                    stringResource(R.string.measurements_title),
                    it.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
            },
        ) {
            if (last != null) {
                Text(
                    stringResource(R.string.measurements_last, formatDate(last.measuredAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (last == null) {
            MeasurementsEmpty(onAddClick, isScrollable = false)
            return@AwareSection
        }
        val latest = latestValues(history)
        val main = latest.filterKeys { it !in BodyMetric.circumferences }
        val circumferences = latest - main.keys
        if (main.isNotEmpty()) StatGrid(statItems(main), columns = 2)
        if (circumferences.isNotEmpty()) {
            Text(
                stringResource(R.string.measurements_circumferences),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            )
            StatGrid(statItems(circumferences), columns = 3)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalButton(onAddClick, Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_add, stringResource(R.string.measurement_add))
            }
            TextButton(onHistoryClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.measurements_history_short)) }
        }
    }
}

@Composable
private fun statItems(values: Map<BodyMetric, MeasuredValue>): List<StatItem> = values.map { (metric, item) ->
    StatItem(
        value = metricText(metric, item.value),
        label = stringResource(metric.label),
        detail = item.change?.takeIf { it != 0.0 }?.let { metricChangeText(metric, it) },
    )
}

@Composable
internal fun MeasurementsEmpty(onAddClick: () -> Unit, modifier: Modifier = Modifier, isScrollable: Boolean = true) = EmptyState(
    icon = R.drawable.ic_ruler,
    title = stringResource(R.string.measurements_empty_title),
    body = stringResource(R.string.measurements_empty_body),
    modifier = modifier,
    isScrollable = isScrollable,
    action = {
        FilledTonalButton(onAddClick) { IconLabel(R.drawable.ic_add, stringResource(R.string.measurements_add_first)) }
    },
)
