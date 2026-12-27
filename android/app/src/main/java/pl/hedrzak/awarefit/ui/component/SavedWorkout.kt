package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseTotal
import pl.hedrzak.awarefit.domain.model.WorkoutExercise

private val THUMBNAIL_SIZE = 48.dp

/** Nazwy partii; w całej aplikacji w `primary`. */
@Composable
fun GroupNamesText(names: List<String>, modifier: Modifier = Modifier) {
    if (names.isEmpty()) return
    Text(
        names.joinToString(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

/** Partie główne wszystkich ćwiczeń treningu. */
@Composable
fun workoutGroupNames(exercises: List<WorkoutExercise>): List<String> {
    val cardio = stringResource(R.string.exercises_cardio)
    return exercises.flatMap { if (it.isCardio) listOf(cardio) else it.groupNames }.distinct()
}

/** Nagłówek zapisanego ćwiczenia: rysunek, nazwa, a pod nią partia i serie z sumą. */
@Composable
fun SavedExerciseHeader(exercise: WorkoutExercise, total: ExerciseTotal, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val openInfo = LocalExerciseInfo.current
        ExerciseThumbnail(exercise.imagePath, THUMBNAIL_SIZE, exercise.name, { openInfo(exercise.exerciseId) })
        Column(Modifier.weight(1f)) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                (workoutGroupNames(listOf(exercise)) + setsAndTotalText(exercise.sets.size, total, exercise.logType)).joinToString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
