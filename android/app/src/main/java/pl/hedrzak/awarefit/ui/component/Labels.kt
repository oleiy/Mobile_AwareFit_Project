package pl.hedrzak.awarefit.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Ikona z podpisem w przycisku. */
@Composable
fun RowScope.IconLabel(@DrawableRes icon: Int, text: String) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
    Text(text, Modifier.padding(start = ButtonDefaults.IconSpacing))
}

/** Błąd wspólny dla kilku pól obok siebie. */
@Composable
fun ErrorText(text: String) {
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val error = MaterialTheme.colorScheme.error
        Icon(painterResource(R.drawable.ic_error), contentDescription = null, Modifier.size(18.dp), tint = error)
        Text(text, style = MaterialTheme.typography.bodySmall, color = error)
    }
}

/** Partia główna pod nazwą, tak samo jak na liście ćwiczeń. */
@Composable
fun GroupLabel(isCardio: Boolean, groupNames: List<String>) {
    Text(
        if (isCardio) {
            stringResource(R.string.exercises_cardio)
        } else {
            groupNames.joinToString().ifEmpty { stringResource(R.string.value_missing) }
        },
        style = MaterialTheme.typography.labelLarge.copy(hyphens = Hyphens.Auto),
        color = MaterialTheme.colorScheme.primary,
    )
}
