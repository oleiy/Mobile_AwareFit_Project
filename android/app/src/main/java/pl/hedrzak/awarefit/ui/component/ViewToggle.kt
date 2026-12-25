package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Wybór jednego z 2–4 widoków na całą szerokość: najmniejsze przyciski Material 3 (32 dp, cel dotyku 48 dp).
 * Kształt jest stały, wybrany różni się tylko kolorem; przy dużym tekście stoją po dwa w wierszu.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ViewToggle(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val perRow = if (LocalDensity.current.fontScale >= 1.3f) 2 else options.size
    val shape = MaterialTheme.shapes.small
    Column(modifier) {
        options.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) ->
                    ToggleButton(
                        checked = value == selected,
                        onCheckedChange = { onSelect(value) },
                        shapes = ToggleButtonShapes(shape, shape, shape),
                        // Domyślne tło niewybranych jest takie samo jak karta, więc w niej by zniknęły.
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 32.dp).semantics { role = Role.RadioButton },
                    ) { Text(label, maxLines = 1) }
                }
            }
        }
    }
}
