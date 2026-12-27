package pl.hedrzak.awarefit.ui.measurement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.InfoNote
import pl.hedrzak.awarefit.ui.component.PastDateDialog
import pl.hedrzak.awarefit.ui.component.PickerField
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.alignTextToEnd
import pl.hedrzak.awarefit.ui.component.rememberGuardedBack
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.format.formatNumber

/** „123,4”; dłuższego tekstu i tak nie przyjmie filtr znaków. */
private const val VALUE_LENGTH = 5

/** Nowy pomiar (K11–K13). Wszystkie wartości są nieobowiązkowe, ale choć jedną trzeba podać. */
@Composable
fun MeasurementEditScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: MeasurementEditViewModel = viewModel(factory = MeasurementEditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    var isDateOpen by rememberSaveable { mutableStateOf(false) }
    var isGuideOpen by rememberSaveable { mutableStateOf(false) }
    val onGuardedBack = rememberGuardedBack(viewModel.hasValues && !state.isSaved, onBack)
    LaunchedEffect(state.isSaved) { if (state.isSaved) onSaved() }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.measurement_add),
                navigationIcon = {
                    IconButton(onClick = onGuardedBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                    }
                },
                actions = {
                    Button(viewModel::onSave, Modifier.padding(horizontal = 8.dp), enabled = viewModel.hasValues) {
                        Text(stringResource(R.string.action_save), maxLines = 1)
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PickerField(
                value = formatLongDate(state.date),
                label = stringResource(R.string.measurement_date),
                icon = R.drawable.ic_calendar,
                onClick = {
                    focusManager.clearFocus()
                    isDateOpen = true
                },
            )
            MetricFields(listOf(BodyMetric.WEIGHT, BodyMetric.HEIGHT), state, viewModel)
            // Przy dużym tekście przycisk schodzi pod nagłówek.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.measurements_circumferences),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        isGuideOpen = true
                    },
                    modifier = Modifier.alignTextToEnd(),
                ) { IconLabel(R.drawable.ic_ruler, stringResource(R.string.measure_guide_open)) }
            }
            MetricFields(BodyMetric.circumferences, state, viewModel)
            InfoNote(R.drawable.ic_info, stringResource(R.string.measurement_info))
        }
    }

    if (isGuideOpen) MeasurementGuideSheet { isGuideOpen = false }
    if (isDateOpen) {
        PastDateDialog(
            initial = state.date,
            onSave = {
                viewModel.onDateChange(it)
                isDateOpen = false
            },
            onDismiss = { isDateOpen = false },
        )
    }
}

/** Po dwa pola w wierszu, przy dużym tekście jedno pod drugim. */
@Composable
private fun MetricFields(metrics: List<BodyMetric>, state: MeasurementEditUiState, viewModel: MeasurementEditViewModel) {
    val perRow = if (LocalDensity.current.fontScale >= 1.3f) 1 else 2
    metrics.chunked(perRow).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { MetricField(it, state, viewModel, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun MetricField(
    metric: BodyMetric,
    state: MeasurementEditUiState,
    viewModel: MeasurementEditViewModel,
    modifier: Modifier,
) {
    val isWeight = metric == BodyMetric.WEIGHT
    CountedTextField(
        value = viewModel.text(metric),
        onValueChange = { viewModel.onTextChange(metric, it) },
        label = stringResource(if (isWeight) R.string.metric_label_kg else R.string.metric_label_cm, stringResource(metric.label)),
        maxLength = VALUE_LENGTH,
        modifier = modifier,
        hint = state.previous[metric]?.let {
            stringResource(R.string.measurement_previous, formatNumber(it, maxDecimals = 1))
        },
        error = if (metric in state.invalid) {
            stringResource(if (isWeight) R.string.measurement_range_kg else R.string.measurement_range_cm, metric.min, metric.max)
        } else {
            null
        },
        hasCounter = false,
        imeAction = if (metric == BodyMetric.entries.last()) ImeAction.Done else ImeAction.Next,
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shouldFocus = state.focus == metric,
        onFocusHandled = viewModel::onFocusHandled,
        onLeft = { viewModel.onLeft(metric) },
    )
}
