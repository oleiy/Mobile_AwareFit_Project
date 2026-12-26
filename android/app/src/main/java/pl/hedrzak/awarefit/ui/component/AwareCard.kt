package pl.hedrzak.awarefit.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** Karta z obrysem. W arkuszu dostaje jaśniejsze tło. */
@Composable
fun AwareCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    /** Ozdobne tło zamiast jednolitego. */
    background: Brush? = null,
    /** Tytuł z przyciskiem. Cel dotyku 48 dp wchodzi na margines, więc odstępy są takie jak przy samym tytule. */
    header: (@Composable () -> Unit)? = null,
    /** Karta, którą się rozwija: zmiana wysokości jest płynna. */
    isExpandable: Boolean = false,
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
        Column(
            Modifier
                .then(if (background == null) Modifier else Modifier.fillMaxWidth().background(background))
                .then(if (isExpandable) Modifier.animateHeight() else Modifier)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = if (header == null) 16.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy((-4).dp),
        ) {
            header?.invoke()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

/** Płynne rozwijanie i zwijanie treści, w tempie z motywu. */
@Composable
fun Modifier.animateHeight(): Modifier = animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())

/** Wyjaśnienie na końcu ekranu. */
@Composable
fun InfoCard(@DrawableRes icon: Int, text: String) {
    AwareCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
