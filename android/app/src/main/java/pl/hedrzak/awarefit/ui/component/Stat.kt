package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        val style = MaterialTheme.typography.titleMedium
        // Liczba nie może złamać się w środku, więc przy dużym tekście się zmniejsza.
        Text(
            value,
            style = style,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Kafelki z liczbami, takie same w całej aplikacji: tło i obrys karty, liczba w `secondary`, podpis pod nią.
 * Cztery stoją po dwa, przy dużym tekście każdy zajmuje cały wiersz.
 */
@Composable
fun Stats(vararg stats: Pair<String, String>) {
    val columns = when {
        LocalDensity.current.fontScale >= 1.3f -> 1
        stats.size == 4 -> 2
        else -> stats.size
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.toList().chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) -> StatTile(value, label, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Stat(value, label, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp))
    }
}
