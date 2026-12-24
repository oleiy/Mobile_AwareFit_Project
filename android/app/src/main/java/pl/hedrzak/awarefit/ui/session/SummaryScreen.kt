package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.validation.WORKOUT_TITLE_MAX
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.CountedTextField
import pl.hedrzak.awarefit.ui.component.RecordCount
import pl.hedrzak.awarefit.ui.component.RecordRow
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.Stat
import pl.hedrzak.awarefit.ui.component.SystemNameText
import pl.hedrzak.awarefit.ui.component.recordGainText
import pl.hedrzak.awarefit.ui.component.recordName
import pl.hedrzak.awarefit.ui.component.recordValueText
import pl.hedrzak.awarefit.ui.component.setsAndTotalText
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.format.formatWorkoutDate
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Podsumowanie przed zapisem (plansze F7 i F8). ✕ i „wstecz” wracają do treningu. */
@Composable
fun SummaryScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SummaryViewModel = viewModel(factory = SummaryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.isSaved, state.isClosed) {
        if (state.isSaved) onSaved() else if (state.isClosed) onBack()
    }
    SaveErrorEffect(state.hasSaveError, snackbar, viewModel::onSave, viewModel::onSaveErrorDismiss)

    Scaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.summary_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.session_return))
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = AwareColors.surfaceBar) {
                AwareButton(
                    onClick = viewModel::onSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text(stringResource(R.string.summary_save)) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TitleCard(state, viewModel)
            Stats(state)
            if (state.records.isNotEmpty()) Records(state.records)
            Exercises(state.exercises, state.records)
        }
    }
}

@Composable
private fun TitleCard(state: SummaryUiState, viewModel: SummaryViewModel) {
    val colors = MaterialTheme.colorScheme
    AwareCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).background(colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                stringResource(R.string.summary_done),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (state.planName == null) {
            TitleField(state, viewModel)
        } else {
            Column {
                Text(viewModel.title, style = MaterialTheme.typography.titleLarge)
                if (state.systemName != null) SystemNameText(state.systemName)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_calendar),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                formatWorkoutDate(state.startedAt, state.finishedAt),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TitleField(state: SummaryUiState, viewModel: SummaryViewModel) {
    CountedTextField(
        value = viewModel.title,
        onValueChange = viewModel::onTitleChange,
        label = stringResource(R.string.summary_name),
        maxLength = WORKOUT_TITLE_MAX,
        hint = stringResource(R.string.summary_name_hint),
        placeholder = stringResource(R.string.summary_name_example),
        error = if (state.isTitleError) stringResource(R.string.summary_name_error) else null,
        shouldFocus = state.shouldFocusTitle,
        onFocusHandled = viewModel::onTitleFocusHandled,
        onLeft = viewModel::onTitleLeft,
    )
}

@Composable
private fun Stats(state: SummaryUiState) {
    val divider = MaterialTheme.colorScheme.outlineVariant
    AwareCard {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Stat(formatDuration(state.durationSeconds), stringResource(R.string.summary_time), Modifier.weight(1f))
            VerticalDivider(color = divider)
            Stat(
                stringResource(R.string.value_kg, formatNumber(state.volumeKg, maxDecimals = 0)),
                stringResource(R.string.summary_volume),
                Modifier.weight(1f),
            )
        }
        HorizontalDivider(color = divider)
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Stat(formatNumber(state.setCount), stringResource(R.string.summary_sets), Modifier.weight(1f))
            VerticalDivider(color = divider)
            Stat(formatNumber(state.exercises.size), stringResource(R.string.summary_exercises), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Records(records: List<PersonalRecord>) {
    Row(
        Modifier.padding(top = 4.dp).semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.summary_records), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        RecordCount(formatNumber(records.size))
    }
    AwareCard {
        records.forEachIndexed { index, record ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RecordRow(
                title = record.exerciseName,
                subtitle = recordName(record.type, record.logType),
                value = recordValueText(record.type, record.value, record.logType),
                gain = recordGainText(record),
            )
        }
    }
}

@Composable
private fun Exercises(exercises: List<SummaryExerciseUi>, records: List<PersonalRecord>) {
    Text(
        stringResource(R.string.summary_exercises),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 4.dp).semantics { heading() },
    )
    AwareCard {
        exercises.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ExerciseRow(item, records)
        }
    }
}

/** Dotknięcie pokazuje serie ćwiczenia. */
@Composable
private fun ExerciseRow(item: SummaryExerciseUi, records: List<PersonalRecord>) {
    val exercise = item.exercise
    var isExpanded by rememberSaveable(exercise.id) { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                onClickLabel = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
            ) { isExpanded = !isExpanded }
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            Text(
                setsAndTotalText(exercise.sets.size, item.total, exercise.logType),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (isExpanded) SetTable(exercise, records = records)
}
