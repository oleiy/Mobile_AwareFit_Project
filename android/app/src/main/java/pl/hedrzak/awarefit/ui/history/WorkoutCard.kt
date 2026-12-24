package pl.hedrzak.awarefit.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.HistoryExercise
import pl.hedrzak.awarefit.domain.calc.HistoryWorkout
import pl.hedrzak.awarefit.domain.model.PersonalRecord
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.ui.component.AwareCard
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.GroupLabel
import pl.hedrzak.awarefit.ui.component.MenuOption
import pl.hedrzak.awarefit.ui.component.NoteText
import pl.hedrzak.awarefit.ui.component.OptionsMenu
import pl.hedrzak.awarefit.ui.component.RecordCount
import pl.hedrzak.awarefit.ui.component.SetTable
import pl.hedrzak.awarefit.ui.component.Stat
import pl.hedrzak.awarefit.ui.component.SystemNameText
import pl.hedrzak.awarefit.ui.component.setsAndTotalText
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.format.formatFullDate
import pl.hedrzak.awarefit.ui.format.formatLongDate
import pl.hedrzak.awarefit.ui.format.formatNumber
import pl.hedrzak.awarefit.ui.plan.Tag

private val THUMBNAIL_SIZE = 56.dp

/** Zapisany trening. Dotknięcie nagłówka pokazuje serie. */
@Composable
fun WorkoutCard(item: HistoryWorkout, onDelete: () -> Unit) {
    val workout = item.workout
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    AwareCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(
                        onClickLabel = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
                    ) { isExpanded = !isExpanded }
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Summary(item, isExpanded, Modifier.weight(1f))
                Icon(
                    painterResource(if (isExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isExpanded) WorkoutMenu(workout, onDelete)
        }
        if (isExpanded) {
            Stats(item)
            workout.note?.let { NoteText(it) }
            item.exercises.forEach { ExerciseSets(it, item.records) }
        }
    }
}

@Composable
private fun Summary(item: HistoryWorkout, isExpanded: Boolean, modifier: Modifier) {
    val workout = item.workout
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(formatFullDate(workout.startedAt), style = MaterialTheme.typography.bodySmall, color = muted)
        Text(
            workout.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        if (workout.planName == null) {
            Tag(stringResource(R.string.start_empty_workout))
        } else {
            workout.systemName?.let { SystemNameText(it) }
        }
        val cardio = stringResource(R.string.exercises_cardio)
        val groups = workout.exercises.flatMap { if (it.isCardio) listOf(cardio) else it.groupNames }.distinct()
        if (groups.isNotEmpty()) {
            Text(
                groups.joinToString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (item.records.isNotEmpty()) {
            RecordCount(pluralStringResource(R.plurals.record_count, item.records.size, item.records.size))
        }
        // Po rozwinięciu te same liczby są w kafelkach.
        if (isExpanded) return@Column
        val result = if (item.volumeKg > 0) {
            volumeText(item.volumeKg)
        } else {
            pluralStringResource(R.plurals.set_count, workout.setCount, workout.setCount)
        }
        Text(
            "${formatDuration(workout.durationSeconds)} · $result",
            style = MaterialTheme.typography.bodySmall,
            color = muted,
        )
    }
}

@Composable
private fun volumeText(volumeKg: Double) = stringResource(R.string.value_kg, formatNumber(volumeKg, maxDecimals = 0))

@Composable
private fun Stats(item: HistoryWorkout) {
    val stats = listOfNotNull(
        formatDuration(item.workout.durationSeconds) to stringResource(R.string.history_time),
        // Trening bez kilogramów (np. same deski) nie ma objętości do pokazania.
        if (item.volumeKg > 0) volumeText(item.volumeKg) to stringResource(R.string.session_volume) else null,
        formatNumber(item.workout.setCount) to stringResource(R.string.summary_sets),
    )
    // Przy dużym tekście podpisy nie mieszczą się obok siebie.
    if (LocalDensity.current.fontScale >= 1.3f) {
        stats.forEach { (value, label) -> StatTile(value, label, Modifier.fillMaxWidth()) }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.forEach { (value, label) -> StatTile(value, label, Modifier.weight(1f)) }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Stat(
            value,
            label,
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            valueColor = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun ExerciseSets(item: HistoryExercise, records: List<PersonalRecord>) {
    val exercise = item.exercise
    Row(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumbnail(exercise.imagePath, THUMBNAIL_SIZE)
        Column(Modifier.weight(1f)) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            GroupLabel(exercise.isCardio, exercise.groupNames)
            Text(
                setsAndTotalText(exercise.sets.size, item.total, exercise.logType),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    exercise.note?.let { NoteText(it) }
    SetTable(exercise, records = records)
}

@Composable
private fun WorkoutMenu(workout: Workout, onDelete: () -> Unit) {
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    OptionsMenu(
        description = stringResource(R.string.history_options, workout.title),
        delete = MenuOption(R.drawable.ic_delete, stringResource(R.string.history_delete)) { isDeleting = true },
    )
    if (isDeleting) {
        ConfirmDialog(
            title = stringResource(R.string.history_delete_title),
            body = stringResource(R.string.history_delete_body, workout.title, formatLongDate(workout.startedAt)),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = R.drawable.ic_delete,
            onConfirm = {
                isDeleting = false
                onDelete()
            },
            onDismiss = { isDeleting = false },
        )
    }
}
