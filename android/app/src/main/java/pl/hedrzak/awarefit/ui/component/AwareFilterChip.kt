package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import pl.hedrzak.awarefit.R

/** Chip z ✓ po zaznaczeniu i obrysem kontrolki (domyślny w Material 3 jest za słaby na czerni). */
@Composable
fun AwareFilterChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    /** Pełna nazwa dla czytnika, gdy tekst jest skrótem. */
    description: String = text,
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(text, Modifier.clearAndSetSemantics { contentDescription = description }) },
        leadingIcon = if (isSelected) {
            { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}
