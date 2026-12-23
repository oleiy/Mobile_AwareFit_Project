package pl.hedrzak.awarefit.ui.dictionary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.assetUri

/** Wybór partii kafelkami; można zaznaczyć kilka naraz. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleSheet(state: DictionaryState, viewModel: DictionaryViewModel, onDismiss: () -> Unit) {
    val groups = state.catalog?.groups.orEmpty()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.muscle_group),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.all_groups)) }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                listOf(R.string.upper_body to false, R.string.lower_body to true).forEach { (title, lower) ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                    }
                    items(groups.filter { it.lowerBody == lower }, key = { it.key }) { group ->
                        Tile(group.name, group.imagePath, group.key in state.filter.groups) {
                            viewModel.toggleGroup(group.key)
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.other), style = MaterialTheme.typography.titleMedium)
                }
                item { Tile(stringResource(R.string.cardio), null, state.filter.cardio, viewModel::toggleCardio) }
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text(stringResource(R.string.show_exercises))
            }
        }
    }
}

@Composable
private fun Tile(name: String, imagePath: String?, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) colors.secondaryContainer else colors.surfaceContainer,
        ),
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
        modifier = Modifier.semantics { this.selected = selected },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            imagePath?.let {
                AsyncImage(model = assetUri(it), contentDescription = null, modifier = Modifier.size(72.dp))
            }
            // Zaznaczenie widać nie tylko po kolorze.
            if (selected) Icon(painterResource(R.drawable.ic_check), null, Modifier.height(18.dp))
            Text(name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}
