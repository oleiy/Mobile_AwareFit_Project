package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.MuscleFunction
import pl.hedrzak.awarefit.ui.component.ChoiceRow
import pl.hedrzak.awarefit.ui.component.SheetHeader

/** Wybór funkcji mięśnia. Dotknięcie wiersza od razu filtruje i zamyka arkusz. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FunctionSheet(
    options: List<MuscleFunction>,
    selectedId: Long?,
    groupNames: Map<Long, String>,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(stringResource(R.string.exercises_function), onDismiss)
        LazyColumn {
            item {
                ChoiceRow(stringResource(R.string.exercises_all_functions), selectedId == null) { onSelect(null) }
            }
            items(options, key = { it.id }) { function ->
                val name = function.name.replaceFirstChar { it.uppercase() }
                // Przy kilku partiach ta sama nazwa ruchu może się powtarzać.
                val group = groupNames[function.groupId]
                val text = if (group == null) {
                    name
                } else {
                    stringResource(R.string.exercises_function_of_group, name, group)
                }
                ChoiceRow(text, function.id == selectedId) { onSelect(function.id) }
            }
        }
    }
}
