package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.filterExercises
import pl.hedrzak.awarefit.domain.calc.keptFunction
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.SheetHeader

/** Wybór jednej lub kilku partii. Zmiany obowiązują dopiero po przycisku na dole. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleSheet(
    groups: List<MuscleGroup>,
    exercises: List<Exercise>,
    filter: ExerciseFilter,
    functions: Map<Long, MuscleFunction>,
    onConfirm: (Set<Long>, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(filter.groupIds.toLongArray()) }
    var isCardio by rememberSaveable { mutableStateOf(filter.isCardio) }
    val function = keptFunction(filter.functionId, selected.toSet(), functions)
    val count = filterExercises(exercises, ExerciseFilter(filter.query, selected.toSet(), isCardio, function, filter.hidesHome)).size

    // Przycisk zatwierdzający jest na dole, więc arkusz otwiera się od razu w całości.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        SheetHeader(stringResource(R.string.exercises_muscle_group), onDismiss)
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Tile(
                name = stringResource(R.string.exercises_all_groups),
                imagePath = null,
                isSelected = selected.isEmpty() && !isCardio,
                onClick = {
                    selected = LongArray(0)
                    isCardio = false
                },
                modifier = Modifier.fillMaxWidth(),
            )
            MuscleTiles(
                tiles = groups.map { MuscleTile(it.id, it.name, it.imagePath, it.isLowerBody) },
                selectedIds = selected.toSet(),
                onClick = { id ->
                    selected = if (id in selected) selected.filter { it != id }.toLongArray() else selected + id
                },
            )
            CardioTile(isCardio, onClick = { isCardio = !isCardio })
        }
        AwareButton(
            onClick = { onConfirm(selected.toSet(), isCardio) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Text(pluralStringResource(R.plurals.exercises_show, count, count), textAlign = TextAlign.Center)
        }
    }
}
