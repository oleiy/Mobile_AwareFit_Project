package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import pl.hedrzak.awarefit.ui.format.formatMonth

/** Od tylu treningów widać na słupkach, jak zmieniała się objętość. */
private const val MIN_BARS = 3
private val BAR_STEP = 9.dp
private val MAX_BARS_WIDTH = 140.dp

/** Nagłówek miesiąca w Historii: nazwa, pod nią suma, a z prawej objętość kolejnych treningów. */
@Composable
fun MonthHeaderWithBars(month: YearMonth, summary: String, volumes: List<Double>, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
            Text(formatMonth(month), style = MaterialTheme.typography.titleLarge)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Tylko obrazek: kilogramy każdego treningu są niżej na liście.
        if (volumes.count { it > 0 } >= MIN_BARS && LocalDensity.current.fontScale < 1.3f) {
            MiniBars(volumes, Modifier.width(minOf(BAR_STEP * volumes.size, MAX_BARS_WIDTH)).height(36.dp), gap = 3.dp)
        }
    }
}

/** Nagłówek miesiąca z podsumowaniem; przy dużym tekście schodzi ono do drugiego wiersza. */
@Composable
fun MonthHeader(month: YearMonth, summary: String, modifier: Modifier = Modifier) {
    FlowRow(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(formatMonth(month), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
        Text(
            summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
