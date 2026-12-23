package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.MuscleFunction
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
                Option(stringResource(R.string.exercises_all_functions), selectedId == null) { onSelect(null) }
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
                Option(text, function.id == selectedId) { onSelect(function.id) }
            }
        }
    }
}

@Composable
private fun Option(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
