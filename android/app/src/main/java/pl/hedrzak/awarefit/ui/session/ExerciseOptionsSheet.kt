package pl.hedrzak.awarefit.ui.session

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.format.formatCountdown

/** Opcje ćwiczenia w trwającym treningu (E5). Kolejne dojdą w etapie 12. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseOptionsSheet(
    name: String,
    restSeconds: Int,
    onRestTimeClick: () -> Unit,
    onSwap: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        SheetHeader(stringResource(R.string.session_options_title), onDismiss)
        Text(
            name,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        )
        Option(
            R.drawable.ic_timer,
            stringResource(R.string.rest_time_title),
            colors.onSurface,
            onRestTimeClick,
            value = formatCountdown(restSeconds),
        )
        Option(R.drawable.ic_swap, stringResource(R.string.session_swap_exercise), colors.onSurface, onSwap)
        Option(R.drawable.ic_delete, stringResource(R.string.session_delete_exercise), colors.error, onDelete)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Option(@DrawableRes icon: Int, text: String, color: Color, onClick: () -> Unit, value: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
