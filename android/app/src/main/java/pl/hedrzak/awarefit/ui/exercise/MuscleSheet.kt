package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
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

    // Przy dużym tekście dwie kolumny łamałyby nazwy w środku słowa.
    val columns = if (LocalDensity.current.fontScale >= 1.5f) 1 else 2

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
                onToggle = {
                    selected = LongArray(0)
                    isCardio = false
                },
                modifier = Modifier.fillMaxWidth(),
            )
            listOf(false, true).forEach { isLower ->
                SectionTitle(
                    stringResource(if (isLower) R.string.exercises_lower_body else R.string.exercises_upper_body),
                )
                groups.filter { it.isLowerBody == isLower }.chunked(columns).forEach { pair ->
                    Row(
                        // Wyrównanie wysokości dotyczy tylko kafelków stojących obok siebie.
                        if (columns > 1) Modifier.height(IntrinsicSize.Min) else Modifier,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { group ->
                            Tile(
                                name = group.name,
                                imagePath = group.imagePath,
                                isSelected = group.id in selected,
                                onToggle = {
                                    selected = if (group.id in selected) {
                                        selected.filter { it != group.id }.toLongArray()
                                    } else {
                                        selected + group.id
                                    }
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (pair.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            }
            SectionTitle(stringResource(R.string.exercises_other))
            Tile(
                name = stringResource(R.string.exercises_cardio),
                imagePath = null,
                isSelected = isCardio,
                onToggle = { isCardio = !isCardio },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        AwareButton(
            onClick = { onConfirm(selected.toSet(), isCardio) },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Text(pluralStringResource(R.plurals.exercises_show, count, count), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
    )
}

@Composable
private fun Tile(
    name: String,
    imagePath: String?,
    isSelected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerHigh,
        // Bez tego tekst przejąłby szary kolor od surfaceVariant o tej samej wartości.
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colors.primary else colors.outlineVariant,
        ),
    ) {
        Box(Modifier.toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onToggle() })) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight().heightIn(min = 48.dp).padding(12.dp),
                // Nazwa zawsze przy dolnej krawędzi, także gdy sąsiedni kafelek jest wyższy.
                verticalArrangement = if (imagePath == null) Arrangement.Center else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            if (imagePath != null) {
                MuscleImage(imagePath, Modifier.widthIn(max = 200.dp).fillMaxWidth())
            }
            Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    // Miejsce po bokach, żeby znak zaznaczenia nie wchodził na nazwę.
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (imagePath == null) 0.dp else 8.dp),
                )
            }
            // Zaznaczenie to nie tylko kolor. Stan czytnik zna z samej kontrolki.
            if (isSelected) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp),
                )
            }
        }
    }
}
