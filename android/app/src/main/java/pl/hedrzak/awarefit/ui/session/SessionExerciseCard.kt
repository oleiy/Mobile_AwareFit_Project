package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.component.AddNoteButton
import pl.hedrzak.awarefit.ui.component.AddSetButton
import pl.hedrzak.awarefit.ui.component.CheckBadge
import pl.hedrzak.awarefit.ui.component.EditableNote
import pl.hedrzak.awarefit.ui.component.ExerciseItem
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.GroupLabel
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.LocalExerciseInfo
import pl.hedrzak.awarefit.ui.component.NoteOverlap
import pl.hedrzak.awarefit.ui.component.NumberedExerciseRow
import pl.hedrzak.awarefit.ui.component.SessionSetActions
import pl.hedrzak.awarefit.ui.component.SetFocus
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.SetTableActions
import pl.hedrzak.awarefit.ui.component.SkipBadge
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.component.openThumbnailSize
import pl.hedrzak.awarefit.ui.component.setsAndTotalText
import pl.hedrzak.awarefit.ui.format.formatCountdown
import pl.hedrzak.awarefit.ui.plan.shortTargetText

@Composable
internal fun ExerciseCard(
    item: SessionExerciseUi,
    number: Int,
    /** Linia pod wierszem, gdy pod nim też jest wiersz, a nie otwarte ćwiczenie. */
    hasDivider: Boolean,
    isRestHost: Boolean,
    focus: SetFocus?,
    records: List<PersonalRecord>,
    viewModel: SessionViewModel,
    onRecordClick: (setId: Long) -> Unit,
    onFocusChange: (field: SetFocus, isFocused: Boolean) -> Unit,
    onOptionsClick: () -> Unit,
    onNoteClick: () -> Unit,
    onRestClick: (isRunning: Boolean) -> Unit,
) {
    val exercise = item.exercise
    ExerciseItem(isOpen = item.isExpanded, hasDivider = hasDivider) {
        if (exercise.isSkipped) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                SkipBadge()
                Column(Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() },
                    )
                    SecondaryText(skippedText(exercise))
                }
                OptionsButton(exercise.name, onOptionsClick, isAtTop = false)
            }
            RestoreButton { viewModel.onSkippedChange(exercise.id, isSkipped = false) }
        } else if (exercise.isCompleted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CompletedHeader(
                    item = item,
                    onClick = { viewModel.onExerciseToggle(exercise.id, item.isExpanded) },
                    modifier = Modifier.weight(1f),
                )
                OptionsButton(exercise.name, onOptionsClick, isAtTop = item.isExpanded)
            }
        } else if (!item.isExpanded) {
            NumberedExerciseRow(number, exercise.name, waitingText(exercise)) {
                viewModel.onExerciseToggle(exercise.id, isExpanded = false)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                val openInfo = LocalExerciseInfo.current
                ExerciseThumbnail(exercise.imagePath, openThumbnailSize, exercise.name, { openInfo(exercise.exerciseId) })
                Column(Modifier.weight(1f)) {
                    Text(
                        exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    GroupLabel(exercise.isCardio, exercise.groupNames)
                    if (exercise.plannedSetCount > 0) SecondaryText(targetText(exercise))
                }
                OptionsButton(exercise.name, onOptionsClick, isAtTop = true)
            }
        }
        if (item.isExpanded) {
            exercise.note?.let {
                EditableNote(
                    it,
                    onEdit = onNoteClick,
                    onDelete = { viewModel.onExerciseNoteChange(exercise.id, "") },
                    // Mały przycisk pod spodem ma jeszcze 8 dp własnego pola dotyku.
                    bottomOverlap = NoteOverlap + 8.dp,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RestButton(exercise, isExpanded = true, isRestHost, viewModel, onRestClick)
                if (exercise.note == null) AddNoteButton(onNoteClick)
            }
        } else {
            RestButton(exercise, isExpanded = false, isRestHost, viewModel, onRestClick)
        }
        if (item.isExpanded) {
            val actions = remember(viewModel, exercise.id) {
                SetTableActions(
                    onValuesChange = { setId, field, change ->
                        viewModel.onValuesChange(exercise.id, setId, field, change)
                    },
                    onDelete = { viewModel.onSetDeleted(exercise.id, it) },
                    onFocusHandled = viewModel::onFocusHandled,
                    session = SessionSetActions(
                        onConfirm = { viewModel.onSetConfirmed(exercise.id, it) },
                        onReopen = { viewModel.onSetReopened(exercise.id, it) },
                        onRecordClick = onRecordClick,
                        onFocusChange = onFocusChange,
                    ),
                )
            }
            // Po usunięciu ostatniej serii same nagłówki nic by nie mówiły.
            if (exercise.sets.isNotEmpty()) SetTable(exercise, actions = actions, focus = focus, records = records)
            AddSetButton({ viewModel.onAddSet(exercise.id) }, isLastInCard = true)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RestoreButton(onClick: () -> Unit) {
    val height = ButtonDefaults.ExtraSmallContainerHeight
    OutlinedButton(onClick, Modifier.heightIn(min = height), contentPadding = ButtonDefaults.contentPaddingFor(height)) {
        IconLabel(R.drawable.ic_undo, stringResource(R.string.session_restore_exercise))
    }
}

/**
 * Przerwa ćwiczenia: jej długość, a gdy odlicza, pozostały czas. Zwinięte ćwiczenie pokazuje tylko trwającą.
 * Osobny element, żeby co sekundę nie odświeżała się cała karta.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RestButton(
    exercise: WorkoutExercise,
    isExpanded: Boolean,
    isHost: Boolean,
    viewModel: SessionViewModel,
    onClick: (isRunning: Boolean) -> Unit,
) {
    val current by viewModel.rest.collectAsStateWithLifecycle()
    val rest = current?.takeIf { isHost && !it.isFinished }
    if (rest == null && !isExpanded) return
    val height = ButtonDefaults.ExtraSmallContainerHeight
    val modifier = Modifier.heightIn(min = height)
    val padding = ButtonDefaults.contentPaddingFor(height)
    if (rest == null) {
        OutlinedButton(onClick = { onClick(false) }, modifier = modifier, contentPadding = padding) {
            IconLabel(R.drawable.ic_timer, stringResource(R.string.rest_idle, formatCountdown(exercise.restSeconds)))
        }
    } else {
        FilledTonalButton(onClick = { onClick(true) }, modifier = modifier, contentPadding = padding) {
            Icon(
                painterResource(if (rest.rest.isPaused) R.drawable.ic_pause else R.drawable.ic_timer),
                contentDescription = null,
                Modifier.size(ButtonDefaults.IconSize),
            )
            TimeText(
                stringResource(
                    R.string.rest_running,
                    formatCountdown(rest.leftSeconds),
                    formatCountdown(rest.rest.totalSeconds),
                ),
                description = restDescription(rest),
                modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
            )
        }
    }
}

/** ⋮ ćwiczenia; sama ikona stoi równo z treścią, a cel dotyku wchodzi na margines. */
@Composable
private fun RowScope.OptionsButton(name: String, onClick: () -> Unit, isAtTop: Boolean) {
    IconButton(
        onClick = onClick,
        modifier = if (isAtTop) {
            Modifier.align(Alignment.Top).offset(x = 12.dp, y = (-12).dp)
        } else {
            // Zwinięty wiersz ma węższy margines.
            Modifier.offset(x = 8.dp)
        },
    ) {
        Icon(
            painterResource(R.drawable.ic_more),
            stringResource(R.string.session_exercise_options, name),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CompletedHeader(item: SessionExerciseUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .clickable(
                onClickLabel = stringResource(if (item.isExpanded) R.string.action_collapse else R.string.action_expand),
                onClick = onClick,
            )
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val completed = stringResource(R.string.session_completed)
        if (item.isExpanded) {
            val openInfo = LocalExerciseInfo.current
            ExerciseThumbnail(
                item.exercise.imagePath,
                openThumbnailSize,
                item.exercise.name,
                { openInfo(item.exercise.exerciseId) },
                isChecked = true,
                checkedDescription = completed,
            )
        } else {
            CheckBadge(completed)
        }
        Column(Modifier.weight(1f)) {
            Text(item.exercise.name, style = MaterialTheme.typography.titleMedium)
            if (item.isExpanded) GroupLabel(item.exercise.isCardio, item.exercise.groupNames)
            Text(
                setsAndTotalText(item.exercise.doneSets.size, item.total, item.exercise.logType),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Icon(
            painterResource(if (item.isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
        )
    }
}

/** „Plan: 4 × 6–8”. */
@Composable
private fun targetText(exercise: WorkoutExercise): String =
    stringResource(R.string.session_target, shortTargetText(exercise.targets, exercise.logType, exercise.plannedSetCount))

/** Cel ćwiczenia, które czeka, a gdy jest już zaczęte, także liczba zrobionych serii. */
@Composable
internal fun waitingText(exercise: WorkoutExercise): String {
    val count = exercise.sets.size
    val target = if (exercise.plannedSetCount == 0) null else targetText(exercise)
    val doneCount = exercise.doneSets.size
    val sets = when {
        doneCount > 0 -> stringResource(R.string.session_sets_done, doneCount, count)
        target == null -> pluralStringResource(R.plurals.set_count, count, count)
        else -> null
    }
    return listOfNotNull(target, sets).joinToString()
}

/** „Pominięte, 2 z 4 serii”; bez zatwierdzonych serii samo „Pominięte”. */
@Composable
internal fun skippedText(exercise: WorkoutExercise): String {
    val doneCount = exercise.doneSets.size
    return listOfNotNull(
        stringResource(R.string.session_skipped),
        if (doneCount == 0) null else stringResource(R.string.session_sets_done, doneCount, exercise.sets.size),
    ).joinToString()
}

@Composable
internal fun SecondaryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
