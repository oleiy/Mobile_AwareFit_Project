package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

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
            textAlign = if (horizontalAlignment == Alignment.CenterHorizontally) TextAlign.Center else null,
        )
    }
}

/** Karta z kilkoma liczbami. */
@Composable
fun StatsCard(vararg stats: Pair<String, String>) {
    AwareCard { Stats(*stats) }
}

/** Kilka liczb obok siebie; przy dużym tekście jedna pod drugą. */
@Composable
fun Stats(vararg stats: Pair<String, String>) {
    if (LocalDensity.current.fontScale >= 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            stats.forEach { (value, label) -> Stat(value, label, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stats.forEachIndexed { index, (value, label) ->
                if (index > 0) VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Stat(value, label, Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally)
            }
        }
    }
}
