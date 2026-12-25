package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareFilterChip
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.ExerciseRecordsRow
import pl.hedrzak.awarefit.ui.component.MonthHeader
import pl.hedrzak.awarefit.ui.component.NoFilterResults
import pl.hedrzak.awarefit.ui.component.PeriodFilterBar
import pl.hedrzak.awarefit.ui.component.shortName
import pl.hedrzak.awarefit.ui.format.formatDayMonth

/** Wszystkie rekordy, pogrupowane miesiącami (J12). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecordsScreen(onBack: () -> Unit, viewModel: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AwareScaffold(
        topBar = {
            AwareTopBar(stringResource(R.string.records_title), navigationIcon = { BackButton(onBack) })
        },
    ) { padding ->
        if (state.isLoading) return@AwareScaffold
        if (state.monthOptions.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_trophy,
                title = stringResource(R.string.records_empty_title),
                body = stringResource(R.string.records_empty_body),
                modifier = Modifier.padding(padding),
            )
            return@AwareScaffold
        }
        Column(Modifier.fillMaxSize().padding(padding)) {
            PeriodFilterBar(
                filter = state.filter,
                months = state.monthOptions,
                countText = { pluralStringResource(R.plurals.record_count, it, it) },
                onChange = viewModel::onFilterChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )
            val list = rememberLazyListState()
            // Po zmianie filtra to inna lista, więc zaczyna się od góry.
            val filters = "${state.type}|${state.filter?.encode()}"
            var seenFilters by rememberSaveable { mutableStateOf(filters) }
            LaunchedEffect(filters) {
                if (filters != seenFilters) list.scrollToItem(0)
                seenFilters = filters
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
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
                        val count = records.sumOf { it.size }
                        MonthHeader(month, pluralStringResource(R.plurals.record_count, count, count), Modifier.padding(vertical = 8.dp))
                    }
                    itemsIndexed(records, key = { _, it -> "${it[0].workoutId}-${it[0].exerciseId}" }) { index, record ->
                        Surface(
                            shape = ListItemDefaults.segmentedShapes(index, records.size).shape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            ExerciseRecordsRow(
                                record,
                                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                date = formatDayMonth(record[0].startedAt),
                            )
                        }
                    }
                }
                if (state.months.isEmpty()) {
                    item(key = "empty") {
                        NoFilterResults(R.string.records_no_results_title, isScrollable = false) { viewModel.onFilterChange(null) }
                    }
                }
            }
        }
    }
}
