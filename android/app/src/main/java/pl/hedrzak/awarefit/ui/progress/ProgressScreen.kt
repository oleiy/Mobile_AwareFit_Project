package pl.hedrzak.awarefit.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.TrainedBalance
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareSection
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.ExerciseRecordsRow
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.GroupLabel
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo
import pl.hedrzak.awarefit.ui.component.MuscleMap
import pl.hedrzak.awarefit.ui.component.ScrolledEffect
import pl.hedrzak.awarefit.ui.component.ShareRow
import pl.hedrzak.awarefit.ui.component.TabContentTop
import pl.hedrzak.awarefit.ui.component.alignTextToEnd
import pl.hedrzak.awarefit.ui.component.overlap
import pl.hedrzak.awarefit.ui.exercise.ExerciseProgressContent
import pl.hedrzak.awarefit.ui.format.formatDate
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Tyle pominiętych partii wymieniamy z nazwy. */
private const val NAMED_SKIPPED = 3

/** Zakładka Progres: objętość (J1, J9, J10), kalendarz i passa (J3, J4), ćwiczenie w czasie (J7), pomiary ciała, rekordy (J5) i balans partii (J6). */
@Composable
fun ProgressScreen(
    onRecordsClick: () -> Unit,
    onBalanceClick: () -> Unit,
    /** Podsumowanie miesiąca pokazanego w kalendarzu. */
    onMonthClick: (YearMonth) -> Unit,
    /** Przejście do zakładki Trening, gdy nie ma jeszcze żadnego treningu (J11). */
    onStartClick: () -> Unit,
    onHistoryClick: (workoutId: Long) -> Unit,
    onPickExerciseClick: () -> Unit,
    onMeasurementsClick: () -> Unit,
    onAddMeasurementClick: () -> Unit,
    /** Ćwiczenie wybrane w słowniku; puste = nic nowego. */
    pickedExerciseId: Long?,
    onPickedExerciseShown: () -> Unit,
    /** Wejście ze Startu prosto do kalendarza. */
    shouldShowCalendar: Boolean,
    onCalendarShown: () -> Unit,
    onScrolledChange: (Boolean) -> Unit,
    viewModel: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bodyChanges by viewModel.bodyChanges.collectAsStateWithLifecycle()
    LaunchedEffect(pickedExerciseId) {
        if (pickedExerciseId != null) {
            viewModel.onExerciseSelected(pickedExerciseId)
            onPickedExerciseShown()
        }
    }
    val scrollState = rememberScrollState()
    ScrolledEffect(onScrolledChange) { scrollState.value > 0 }
    var calendarTop by remember { mutableStateOf<Int?>(null) }
    if (shouldShowCalendar && !state.isLoading) {
        LaunchedEffect(Unit) {
            viewModel.onCurrentMonthRequested()
            // Bez treningów kalendarza nie ma i nie ma do czego przewijać.
            if (state.hasWorkouts) scrollState.scrollTo(snapshotFlow { calendarTop }.filterNotNull().first())
            onCalendarShown()
        }
    }
    val body = bodyChanges
    if (state.isLoading || body == null) return
    val bodySection = @Composable {
        BodyChangesSection(body, viewModel::onTrendPeriodSelected, onMeasurementsClick, onAddMeasurementClick)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(scrollState).padding(start = 16.dp, end = 16.dp, top = TabContentTop, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.hasWorkouts) {
            EmptyState(
                icon = R.drawable.ic_nav_progress,
                title = stringResource(R.string.progress_empty_title),
                body = stringResource(R.string.progress_empty_body),
                isScrollable = false,
                action = {
                    AwareButton(onStartClick) { IconLabel(R.drawable.ic_play, stringResource(R.string.history_empty_start)) }
                },
            )
            // Pomiary można mieć także bez żadnego treningu.
            bodySection()
            return@Column
        }
        val divider = @Composable { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
        state.volume?.let { VolumeSection(it, viewModel::onPeriodSelected) }
        state.calendar?.let {
            divider()
            // Kolumna ma u góry margines, więc kalendarz zatrzymuje się kawałek pod górnym paskiem.
            Box(Modifier.onPlaced { box -> calendarTop = box.positionInParent().y.roundToInt() }) {
                CalendarSection(it, state.weeklyGoal, viewModel::onMonthSelected, viewModel::onDaySelected, onMonthClick)
            }
        }
        state.exercise?.let {
            divider()
            ExerciseSection(it, onPickExerciseClick)
        }
        divider()
        bodySection()
        divider()
        RecordsSection(state.recentRecords, onRecordsClick)
        divider()
        BalanceSection(state.weekBalance, onBalanceClick)
    }
    if (state.dayWorkouts.isNotEmpty()) {
        DaySheet(
            workouts = state.dayWorkouts,
            onOpenHistory = {
                viewModel.onDayDismiss()
                onHistoryClick(it)
            },
            onDismiss = viewModel::onDayDismiss,
        )
    }
}

@Composable
internal fun CardHeader(title: String, modifier: Modifier = Modifier, action: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = modifier.semantics { heading() })
        action()
    }
}

@Composable
internal fun MutedText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Postęp w jednym ćwiczeniu, wybieranym ze słownika. */
@Composable
private fun ExerciseSection(exercise: ChartedExercise, onPickClick: () -> Unit) {
    val openInfo = LocalExerciseInfo.current
    AwareSection(
        header = {
            CardHeader(stringResource(R.string.progress_exercise), Modifier.padding(vertical = 8.dp)) {
                TextButton(onPickClick, Modifier.alignTextToEnd()) { Text(stringResource(R.string.progress_change_exercise)) }
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ExerciseThumbnail(exercise.imagePath, 56.dp, exercise.name, { openInfo(exercise.id) })
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                GroupLabel(exercise.isCardio, exercise.muscles)
            }
        }
        if (exercise.progress.isEmpty()) {
            MutedText(stringResource(R.string.progress_exercise_empty))
        } else {
            ExerciseProgressContent(exercise.progress, exercise.logType, AwareColors.backgroundBase)
        }
    }
}

@Composable
private fun RecordsSection(records: List<List<PersonalRecord>>, onAllClick: () -> Unit) {
    val title = @Composable {
        CardHeader(stringResource(R.string.progress_records), if (records.isEmpty()) Modifier else Modifier.padding(vertical = 8.dp)) {
            if (records.isNotEmpty()) {
                TextButton(onAllClick, Modifier.alignTextToEnd()) { Text(stringResource(R.string.progress_all_records)) }
            }
        }
    }
    // Bez przycisku nagłówek to sam tytuł, ze zwykłym odstępem.
    AwareSection(header = title.takeIf { records.isNotEmpty() }) {
        if (records.isEmpty()) title()
        if (records.isEmpty()) MutedText(stringResource(R.string.records_empty_body))
        records.forEachIndexed { index, record ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ExerciseRecordsRow(record, date = formatDate(record.first().startedAt))
        }
    }
}

@Composable
private fun BalanceSection(balance: TrainedBalance, onAllClick: () -> Unit) {
    AwareSection {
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
            MuscleMap(balance)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                balance.trained.forEach { ShareRow(it) }
            }
            SkippedText(balance)
        }
        TextButton(onAllClick, Modifier.align(Alignment.End).alignTextToEnd().overlap(top = 6.dp, bottom = 14.dp)) {
            Text(stringResource(R.string.progress_all_groups))
        }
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
