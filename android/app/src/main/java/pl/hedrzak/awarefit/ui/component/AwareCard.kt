package pl.hedrzak.awarefit.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.ui.component.AwareSection

/** Karta z obrysem. W arkuszu dostaje jaśniejsze tło. */
@Composable
fun AwareCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        // Kolor tekstu podany wprost: dla surfaceContainerHigh biblioteka wzięłaby przygaszony.
        colors = CardDefaults.outlinedCardColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/**
 * Część ekranu bez karty, prosto na tle. [header] to tytuł z przyciskiem: cel dotyku 48 dp wchodzi na odstęp,
 * więc odległości są takie jak przy samym tytule.
 */
@Composable
fun AwareSection(header: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy((-4).dp)) {
        header?.invoke()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Płynne rozwijanie i zwijanie treści, w tempie z motywu. */
@Composable
fun Modifier.animateHeight(): Modifier = animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())

/** Wyjaśnienie na końcu ekranu: bez karty, bo tylko dopowiada resztę. */
@Composable
fun InfoNote(@DrawableRes icon: Int, text: String) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = muted)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = muted)
    }
}
