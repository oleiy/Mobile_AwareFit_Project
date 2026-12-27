package pl.hedrzak.awarefit.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.ui.theme.AwareColors

/**
 * Ćwiczenie w trwającym treningu albo w planie. Kolor karty planu ma tylko otwarte, bo z nim się teraz pracuje;
 * pozostałe są zwykłymi wierszami, a [hasDivider] rysuje linię pod wierszem.
 */
@Composable
fun ExerciseItem(isOpen: Boolean, hasDivider: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val card = AwareColors.planCard
    val color by animateColorAsState(
        if (isOpen) card else card.copy(alpha = 0f),
        MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                // Samo tło, bez przycinania do rogów: w zwiniętym wierszu obcięłyby przycisk przy krawędzi.
                .background(color, MaterialTheme.shapes.extraLarge)
                .animateHeight()
                .padding(horizontal = if (isOpen) 16.dp else 8.dp, vertical = if (isOpen) 16.dp else 0.dp),
        ) {
            PlanCardTheme(isOnCard = isOpen) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
            }
        }
        if (hasDivider) HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Miniatura w otwartym ćwiczeniu; przy dużym tekście mniejsza, żeby słowa w nazwie nie łamały się w środku. */
internal val openThumbnailSize: Dp
    @Composable get() = if (LocalDensity.current.fontScale >= 1.3f) 48.dp else 64.dp
