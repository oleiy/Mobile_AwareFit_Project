package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

/**
 * Licznik czasu. Cyfry Poppins mają różną szerokość, więc każda stoi w polu szerokości najszerszej;
 * inaczej tekst skakałby co sekundę. Gdy brakuje miejsca, licznik się zmniejsza.
 */
@Composable
fun TimeText(
    text: String,
    description: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.clearAndSetSemantics { contentDescription = description }) {
        val digitWidth = remember(style, density) {
            ('0'..'9').maxOf { measurer.measure(it.toString(), style).size.width }
        }
        val otherWidths = remember(style, density, text.filterNot(Char::isDigit)) {
            text.filterNot(Char::isDigit).toSet().associateWith { measurer.measure(it.toString(), style).size.width }
        }
        fun widthOf(char: Char) = otherWidths[char] ?: digitWidth
        val fullWidth = text.sumOf(::widthOf)
        val scale = (constraints.maxWidth.toFloat() / fullWidth).coerceAtMost(1f)
        // Skalowanie w pikselach: przy dużej czcionce systemowej sp nie rosną liniowo.
        val scaled = if (scale == 1f) {
            style
        } else {
            with(density) { style.copy(fontSize = (style.fontSize.toPx() * scale).toSp()) }
        }
        Row {
            text.forEach { char ->
                val width = with(density) { (widthOf(char) * scale).toDp() }
                Box(Modifier.width(width), contentAlignment = Alignment.Center) {
                    Text(char.toString(), style = scaled, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
