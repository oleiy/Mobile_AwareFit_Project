package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Między przyciskami jeden pod drugim widać 12 dp. Zwykły przycisk ma po 4 dp pola dotyku nad i pod sobą,
 * a powiększony przez duży tekst już nie.
 */
@Composable
fun buttonSpacing(): Dp = if (LocalDensity.current.fontScale >= 1.3f) 12.dp else 4.dp

/**
 * Treść u góry (albo na środku wolnego miejsca, [isCentered]) i akcje przy dolnej krawędzi.
 * Gdy brakuje miejsca, całość się przewija.
 */
@Composable
fun FooterScreen(
    padding: PaddingValues,
    footer: @Composable ColumnScope.() -> Unit,
    contentSpacing: Dp = 20.dp,
    isCentered: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight).padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Pusty element na górze: SpaceBetween daje wtedy tyle samo miejsca nad treścią i pod nią.
            if (isCentered) Spacer(Modifier)
            Column(verticalArrangement = Arrangement.spacedBy(contentSpacing), content = content)
            Column(
                Modifier.fillMaxWidth().padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(buttonSpacing()),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = footer,
            )
        }
    }
}
