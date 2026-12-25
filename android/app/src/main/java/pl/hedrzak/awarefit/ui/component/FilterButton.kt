package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** Przycisk filtra nad listą: z obrysem, a po wybraniu tonalny z nazwą wyboru. */
@Composable
fun FilterButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val content: @Composable RowScope.() -> Unit = {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Icon(
            painterResource(R.drawable.ic_expand),
            contentDescription = null,
            modifier = Modifier.padding(start = 4.dp).size(ButtonDefaults.IconSize),
        )
    }
    val padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    if (isSelected) {
        FilledTonalButton(onClick, modifier, isEnabled, contentPadding = padding, content = content)
    } else {
        OutlinedButton(onClick, modifier, isEnabled, contentPadding = padding, content = content)
    }
}
