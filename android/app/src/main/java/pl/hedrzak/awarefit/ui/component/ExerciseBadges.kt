package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Numer ćwiczenia, które czeka na swoją kolej. */
@Composable
fun NumberBadge(number: Int) {
    val description = stringResource(R.string.plan_exercise_number, number)
    // Rośnie razem z tekstem, żeby zostało kołem; wiersz Poppins jest wyższy niż w skali Material 3.
    val lineHeight = MaterialTheme.typography.labelLarge.lineHeight
    val size = with(LocalDensity.current) { lineHeight.toDp() * 1.4f }.coerceAtLeast(32.dp)
    Box(
        Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape).size(size),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            number.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(4.dp).clearAndSetSemantics { contentDescription = description },
        )
    }
}

/** Ukończone ćwiczenie. */
@Composable
fun CheckBadge(contentDescription: String?) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(32.dp).background(colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Pominięte ćwiczenie; mówi o tym też tekst obok. */
@Composable
fun SkipBadge() {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.border(BorderStroke(1.dp, colors.outline), CircleShape).size(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_skip),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
