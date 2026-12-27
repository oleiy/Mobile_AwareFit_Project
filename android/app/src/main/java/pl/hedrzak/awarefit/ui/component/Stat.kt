package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** [detail] stoi pod podpisem, np. zmiana względem poprzedniej wartości. */
class StatItem(
    val value: String,
    val label: String,
    val detail: String? = null,
    /** Część całości, np. 11 z 16 partii; w [StatPanel] rysuje pasek. */
    val fraction: Float? = null,
    /** Złoto dla rekordów; pozostałe liczby mają kolor tekstu. */
    val color: Color = Color.Unspecified,
)

/**
 * Liczby w jednym rzędzie, takie same w całej aplikacji: bez ramek, duża liczba i podpis pod nią. Dłuższa dostaje
 * więcej miejsca, żeby wszystkie zostały tej samej wielkości. Przy dużym tekście stoją jedna pod drugą.
 */
@Composable
fun Stats(vararg stats: Pair<String, String>) = Stats(stats.map { (value, label) -> StatItem(value, label) })

@Composable
fun Stats(items: List<StatItem>) {
    if (LocalDensity.current.fontScale >= 1.3f) return StatGrid(items, columns = 1)
    StatRow {
        // Podpis jest o połowę mniejszy, więc potrzebuje mniej miejsca na znak.
        items.forEach { Stat(it, Modifier.weight(maxOf(it.value.length.toFloat(), it.label.length * 0.6f, MIN_LENGTH))) }
    }
}

/**
 * Podsumowanie w liczbach na wypełnionym panelu: najważniejsza duża, a obok niej pozostałe, każda w swoim wierszu.
 * Przy dużym tekście pozostałe schodzą pod nią.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatPanel(main: StatItem, others: List<StatItem>, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        if (LocalDensity.current.fontScale >= 1.3f) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MainStat(main)
                others.forEach { StatLine(it) }
            }
        } else {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainStat(main, Modifier.weight(1f))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { others.forEach { StatLine(it) } }
            }
        }
    }
}

@Composable
private fun MainStat(item: StatItem, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.displaySmall
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(
            item.value,
            color = item.color,
            style = style,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
        )
        Text(item.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** „Partie   11/16”, a pod spodem pasek, gdy to część całości. */
@Composable
private fun StatLine(item: StatItem) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        NameValueRow(
            name = {
                Text(item.label, it, MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            },
        ) { Text(item.value, color = item.color, style = MaterialTheme.typography.titleMedium) }
        if (item.fraction != null) {
            BalanceBar(item.fraction, MaterialTheme.colorScheme.primary, track = MaterialTheme.colorScheme.surfaceContainerHighest)
        }
    }
}

/** Najkrótsza liczba też potrzebuje odstępu od następnej. */
private const val MIN_LENGTH = 4f

/** To samo w [columns] równych kolumnach; ostatni niepełny wiersz zachowuje ich szerokość. */
@Composable
fun StatGrid(stats: List<StatItem>, columns: Int) {
    val perRow = if (LocalDensity.current.fontScale >= 1.3f) 1 else columns
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        stats.chunked(perRow).forEach { row ->
            StatRow {
                row.forEach { Stat(it, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun StatRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
private fun Stat(item: StatItem, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        val style = MaterialTheme.typography.titleLarge
        val small = MaterialTheme.typography.bodySmall
        // Liczba nie może złamać się w środku, więc gdy brakuje miejsca, się zmniejsza.
        Text(
            item.value,
            color = item.color,
            style = style,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
        )
        Text(item.label, style = small, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (item.detail != null) Text(item.detail, style = small)
    }
}
