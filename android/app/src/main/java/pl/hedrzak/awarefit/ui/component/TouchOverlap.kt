package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Przycisk ma 40 dp, a jego cel dotyku 48 dp: po tyle niewidocznego miejsca jest nad i pod nim. */
val ButtonTouchMargin = 4.dp

/** Niewidoczna część celu dotyku wchodzi na odstępy, więc odległości liczą się od tego, co widać. */
fun Modifier.overlap(top: Dp = ButtonTouchMargin, bottom: Dp = ButtonTouchMargin): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height - top.roundToPx() - bottom.roundToPx()) { placeable.place(0, -top.roundToPx()) }
}

/**
 * Tekst przycisku kończy się równo z treścią: jego własny margines wychodzi poza prawą krawędź.
 * Przy dużym tekście przycisk schodzi pod tytuł, więc zostaje na miejscu.
 */
@Composable
fun Modifier.alignTextToEnd(): Modifier = if (LocalDensity.current.fontScale >= 1.3f) this else offset(x = 12.dp)
