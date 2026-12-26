package pl.hedrzak.awarefit.ui.measurement

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.MeasuredValue
import pl.hedrzak.awarefit.domain.calc.MeasurementEntry
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.NameValueRow
import pl.hedrzak.awarefit.ui.component.SavedMessageEffect
import pl.hedrzak.awarefit.ui.component.animateHeight
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatDayMonth
import pl.hedrzak.awarefit.ui.format.formatNumber

private const val DATE_WEIGHT = 1.3f

/** Wszystkie pomiary (K14, K15); wiersz rozwija się do kompletu wartości ze zmianami. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MeasurementHistoryScreen(
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    isMeasurementSaved: Boolean,
    onSavedShown: () -> Unit,
    viewModel: MeasurementsViewModel = viewModel(factory = MeasurementsViewModel.Factory),
) {
    val loaded by viewModel.history.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var expandedId by rememberSaveable { mutableStateOf<Long?>(null) }
    SavedMessageEffect(isMeasurementSaved, stringResource(R.string.measurement_saved), snackbar, onSavedShown)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.measurements_history),
                navigationIcon = { BackButton(onBack) },
                actions = {
                    IconButton(onAddClick) {
                        Icon(painterResource(R.drawable.ic_add), stringResource(R.string.measurement_add))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val history = loaded ?: return@AwareScaffold
        if (history.isEmpty()) {
            MeasurementsEmpty(onAddClick, Modifier.padding(padding))
            return@AwareScaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "header") { Header() }
            itemsIndexed(history, key = { _, it -> it.id }) { index, entry ->
                val isExpanded = entry.id == expandedId
                Surface(
                    shape = ListItemDefaults.segmentedShapes(index, history.size).shape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(Modifier.animateHeight()) {
                        EntryRow(entry, isExpanded) { expandedId = entry.id.takeIf { !isExpanded } }
                        if (isExpanded) EntryDetails(entry)
                    }
                }
            }
        }
    }
}

/** Kolumny tabeli; przy dużym tekście obwody mieszczą się dopiero po rozwinięciu wiersza. */
@Composable
private fun shownMetrics(): List<BodyMetric> =
    if (LocalDensity.current.fontScale >= 1.3f) {
        listOf(BodyMetric.WEIGHT)
    } else {
        listOf(BodyMetric.WEIGHT, BodyMetric.WAIST, BodyMetric.CHEST)
    }

@Composable
private fun Header() {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(
            stringResource(R.string.measurements_order),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.measurements_units), style = MaterialTheme.typography.bodySmall, color = muted)
        // Każdy wiersz czyta swoje kolumny sam, więc nagłówki byłyby dla czytnika powtórzeniem.
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).clearAndSetSemantics {}) {
            val style = MaterialTheme.typography.labelMedium
            Text(stringResource(R.string.measurement_date_short), Modifier.weight(DATE_WEIGHT), color = muted, style = style)
            shownMetrics().forEach {
                Text(stringResource(it.label), Modifier.weight(1f), color = muted, style = style, textAlign = TextAlign.End)
            }
            // Miejsce na strzałkę.
            Spacer(Modifier.width(32.dp))
        }
    }
}

@Composable
private fun EntryRow(entry: MeasurementEntry, isExpanded: Boolean, onClick: () -> Unit) {
    val year = Instant.ofEpochMilli(entry.measuredAt).atZone(ZoneId.systemDefault()).year
    val date = if (year == LocalDate.now().year) formatDayMonth(entry.measuredAt) else formatDate(entry.measuredAt)
    val metrics = shownMetrics()
    val values = metrics.map { metric ->
        val value = entry.values[metric]?.let { metricText(metric, it.value) } ?: stringResource(R.string.value_missing_word)
        "${stringResource(metric.label)} $value"
    }
    val description = (listOf(formatDate(entry.measuredAt)) + values).joinToString()
    val action = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand)
    val state = stringResource(if (isExpanded) R.string.state_expanded else R.string.state_collapsed)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = action, onClick = onClick)
            .semantics { stateDescription = state }
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clearAndSetSemantics { contentDescription = description },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(date, Modifier.weight(DATE_WEIGHT), style = MaterialTheme.typography.titleSmall)
            metrics.forEach { metric ->
                Text(
                    entry.values[metric]?.let { formatNumber(it.value, maxDecimals = 1) } ?: stringResource(R.string.value_missing),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.End,
                )
            }
        }
        Icon(
            painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = null,
            Modifier.padding(start = 8.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Wszystkie wartości pomiaru i zmiana każdej z nich względem poprzedniej. */
@Composable
private fun EntryDetails(entry: MeasurementEntry) {
    val isLarge = LocalDensity.current.fontScale >= 1.3f
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (!isLarge) {
            DetailsRow(
                stringResource(R.string.measurement_column_name),
                stringResource(R.string.measurement_column_value),
                stringResource(R.string.measurement_column_change),
                isHeader = true,
            )
        }
        BodyMetric.entries.forEach { metric ->
            val item = entry.values[metric]
            val name = stringResource(metric.label)
            val value = item?.let { metricText(metric, it.value) } ?: stringResource(R.string.value_missing)
            val change = changeText(metric, item)
            if (isLarge) {
                NameValueRow({ Text(name, it, style = MaterialTheme.typography.bodyMedium) }) {
                    Text(
                        if (item?.change == null) value else stringResource(R.string.measurement_value_change, value, change),
                        Modifier.missingAsWord(value),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                DetailsRow(name, value, change)
            }
        }
    }
}

@Composable
private fun changeText(metric: BodyMetric, item: MeasuredValue?): String = when (val change = item?.change) {
    null -> stringResource(R.string.value_missing)
    0.0 -> stringResource(R.string.measurement_no_change)
    else -> metricChangeText(metric, change)
}

/** Czytnik ekranu pomija samą kreskę. */
@Composable
private fun Modifier.missingAsWord(text: String): Modifier {
    if (text != stringResource(R.string.value_missing)) return this
    val word = stringResource(R.string.value_missing_word)
    return semantics { contentDescription = word }
}

@Composable
private fun DetailsRow(name: String, value: String, change: String, isHeader: Boolean = false) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(name, Modifier.weight(1.2f), style = style, color = muted)
        Text(
            value,
            Modifier.weight(1f).missingAsWord(value),
            style = style,
            color = if (isHeader) muted else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
        Text(change, Modifier.weight(1f).missingAsWord(change), style = style, color = muted, textAlign = TextAlign.End)
    }
}
