package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.RecordType
import pl.hedrzak.awarefit.ui.component.AwareFilterChip
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.MonthHeader
import pl.hedrzak.awarefit.ui.format.formatDayMonth

/** Wszystkie rekordy, pogrupowane miesiącami (J12). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecordsScreen(onBack: () -> Unit, viewModel: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            AwareTopBar(stringResource(R.string.records_title), navigationIcon = { BackButton(onBack) })
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        if (state.months.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_trophy,
                title = stringResource(R.string.records_empty_title),
                body = stringResource(R.string.records_empty_body),
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "filters") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AwareFilterChip(
                        stringResource(R.string.progress_all_records),
                        isSelected = state.type == null,
                        onClick = { viewModel.onTypeSelected(null) },
                    )
                    state.types.forEach { type ->
                        AwareFilterChip(
                            stringResource(type.shortName),
                            isSelected = state.type == type,
                            onClick = { viewModel.onTypeSelected(type) },
                        )
                    }
                }
            }
            state.months.forEach { (month, records) ->
                item(key = month.toString()) {
                    val count = records.size
                    MonthHeader(month, pluralStringResource(R.plurals.record_count, count, count), Modifier.padding(vertical = 8.dp))
                }
                itemsIndexed(records, key = { _, it -> "${it.workoutId}-${it.exerciseId}-${it.type}" }) { index, record ->
                    Surface(
                        shape = ListItemDefaults.segmentedShapes(index, records.size).shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        PersonalRecordRow(
                            record,
                            formatDayMonth(record.startedAt),
                            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

private val RecordType.shortName: Int
    get() = when (this) {
        RecordType.WEIGHT -> R.string.record_filter_weight
        RecordType.ONE_REP_MAX -> R.string.record_filter_one_rep_max
        RecordType.VOLUME -> R.string.record_filter_volume
        RecordType.REPS -> R.string.record_filter_reps
        RecordType.TIME -> R.string.record_filter_time
        RecordType.DISTANCE -> R.string.record_filter_distance
    }
