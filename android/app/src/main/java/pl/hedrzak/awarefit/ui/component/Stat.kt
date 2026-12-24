package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics

/** Liczba z podpisem. */
@Composable
fun Stat(
    value: String,
    label: String,
    modifier: Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    valueColor: Color = Color.Unspecified,
) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = horizontalAlignment) {
        val style = MaterialTheme.typography.titleLarge
        // Liczba nie może złamać się w środku, więc przy dużym tekście się zmniejsza.
        Text(
            value,
            style = style,
            color = valueColor,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
