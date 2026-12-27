package pl.hedrzak.awarefit.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.MetricTrend
import pl.hedrzak.awarefit.domain.calc.VolumeSeries
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo
import pl.hedrzak.awarefit.ui.component.MiniBars
import pl.hedrzak.awarefit.ui.component.PlanText
import pl.hedrzak.awarefit.ui.component.RecordTypeBadge
import pl.hedrzak.awarefit.ui.component.TrendLine
import pl.hedrzak.awarefit.ui.component.alignTextToEnd
import pl.hedrzak.awarefit.ui.component.recordGainText
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.component.tonnesText
import pl.hedrzak.awarefit.ui.format.formatDateRange
import pl.hedrzak.awarefit.ui.format.formatNearDate
import pl.hedrzak.awarefit.ui.measurement.metricChangeText
import pl.hedrzak.awarefit.ui.measurement.metricText
import pl.hedrzak.awarefit.ui.theme.AwareColors

private val CHART_HEIGHT = 56.dp

/** Objętość i waga obok siebie; przy dużym tekście jeden kafelek pod drugim. */
@Composable
internal fun StartTiles(
    volume: VolumeSeries?,
    weight: MetricTrend?,
    onVolumeClick: () -> Unit,
    onAddMeasurementClick: () -> Unit,
    onMeasurementsClick: () -> Unit,
) {
    val tiles = @Composable { modifier: Modifier ->
        VolumeTile(volume, onVolumeClick, modifier)
        WeightTile(weight, onAddMeasurementClick, onMeasurementsClick, modifier)
    }
    if (LocalDensity.current.fontScale >= 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { tiles(Modifier.fillMaxWidth()) }
    } else {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            tiles(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** Ten tydzień i wcześniejsze jako słupki; dokładny wykres jest w Progresie. */
@Composable
private fun VolumeTile(volume: VolumeSeries?, onClick: () -> Unit, modifier: Modifier) =
    Tile(stringResource(R.string.start_open_progress), onClick, modifier) {
        TileText(
            label = stringResource(R.string.start_volume),
            value = tonnesText(volume?.current?.volumeKg ?: 0.0),
            detail = if (volume == null) {
                stringResource(R.string.start_volume_empty)
            } else {
                stringResource(R.string.start_volume_previous, tonnesText(volume.previous.volumeKg))
            },
        )
        TileChart { modifier -> if (volume != null) MiniBars(volume.buckets.map { it.volumeKg }, modifier, isLastOngoing = true) }
    }

/** Ostatnia waga i jej zmiana. Dotknięcie prowadzi do historii pomiarów, a plus do nowego pomiaru. */
@Composable
private fun WeightTile(weight: MetricTrend?, onAddClick: () -> Unit, onHistoryClick: () -> Unit, modifier: Modifier) {
    val openLabel = stringResource(if (weight == null) R.string.measurement_add else R.string.measurements_history)
    // Przycisk obok kafelka, a nie w nim: czytnik ekranu ma dwa osobne cele.
    Box(modifier) {
        Tile(openLabel, if (weight == null) onAddClick else onHistoryClick, Modifier.fillMaxWidth().fillMaxHeight()) {
            TileText(
                label = weight?.let { stringResource(R.string.start_weight, formatDateRange(it.last.date, it.last.date)) }
                    ?: stringResource(R.string.start_weight_empty),
                value = weight?.let { metricText(BodyMetric.WEIGHT, it.last.value) } ?: stringResource(R.string.value_missing),
                detail = if (weight == null) stringResource(R.string.start_weight_add) else weightChange(weight),
                modifier = Modifier.padding(end = 40.dp),
            )
            TileChart { modifier -> if (weight != null) TrendLine(weight.points, modifier, hasArea = true) }
        }
        FilledTonalIconButton(
            onAddClick,
            Modifier.align(Alignment.TopEnd).padding(4.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.measurement_add))
        }
    }
}

/** „−1,8 kg od 27 lis”. */
@Composable
private fun weightChange(weight: MetricTrend): String {
    val change = weight.change ?: return stringResource(R.string.start_weight_first)
    val changeText = if (change == 0.0) {
        stringResource(R.string.measurement_no_change)
    } else {
        metricChangeText(BodyMetric.WEIGHT, change)
    }
    return stringResource(R.string.start_weight_change, changeText, formatDateRange(weight.first.date, weight.first.date))
}

/** Wypełniony kafelek bez obrysu, mniej zaokrąglony niż karta planu, bo jest od niej mniej ważny. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Tile(clickLabel: String, onClick: () -> Unit, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        onClick,
        modifier.semantics {
            role = Role.Button
            onClick(clickLabel, null)
        },
        shape = MaterialTheme.shapes.largeIncreased,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(Modifier.fillMaxHeight().padding(16.dp), content = content)
    }
}

@Composable
private fun TileText(label: String, value: String, detail: String, modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Text(label, modifier, muted, style = typography.bodySmall)
    Text(value, modifier, style = typography.titleLarge)
    Text(detail, color = muted, style = typography.bodySmall)
}

/** Wykres zawsze na dole kafelka, także wtedy, gdy obok tekst zajmuje więcej wierszy. */
@Composable
private fun ColumnScope.TileChart(chart: @Composable (Modifier) -> Unit) {
    Spacer(Modifier.weight(1f))
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(CHART_HEIGHT)) { chart(Modifier.matchParentSize()) }
}

/** Ostatnio pobite wyniki na całą szerokość; plakietka mówi, jaki to rekord. */
@Composable
internal fun RecentRecords(records: List<RecentRecord>, onAllClick: () -> Unit) {
    AwareSection(
        header = {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.progress_records),
                    Modifier.weight(1f).padding(vertical = 12.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (records.isNotEmpty()) {
                    TextButton(onAllClick, Modifier.alignTextToEnd()) { Text(stringResource(R.string.progress_all_records)) }
                }
            }
        },
    ) {
        if (records.isEmpty()) PlanText(stringResource(R.string.records_empty_body))
        records.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RecordItem(item)
        }
    }
}

@Composable
private fun RecordItem(item: RecentRecord) {
    val record = item.record
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.bodySmall
    val openInfo = LocalExerciseInfo.current
    val isStacked = LocalDensity.current.fontScale >= 1.3f
    val result = @Composable {
        Text(
            recordValueText(record.type, record.value, record.logType),
            style = MaterialTheme.typography.titleMedium,
            color = AwareColors.record,
        )
        Text(recordGainText(record), style = small, color = muted)
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumbnail(item.imagePath, 48.dp, record.exerciseName, { openInfo(record.exerciseId) })
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(record.exerciseName, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                RecordTypeBadge(record.type)
                Text(formatNearDate(record.startedAt), style = small, color = muted)
            }
            if (isStacked) result()
        }
        if (!isStacked) Column(horizontalAlignment = Alignment.End) { result() }
    }
}
