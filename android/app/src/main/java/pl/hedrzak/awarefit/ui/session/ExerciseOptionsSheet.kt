package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.SheetOption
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
        SheetOption(
            R.drawable.ic_timer,
            stringResource(R.string.rest_time_title),
            onRestTimeClick,
            value = formatCountdown(restSeconds),
        )
        SheetOption(R.drawable.ic_swap, stringResource(R.string.session_swap_exercise), onSwap)
        SheetOption(R.drawable.ic_delete, stringResource(R.string.session_delete_exercise), onDelete, colors.error)
        Spacer(Modifier.height(16.dp))
    }
}
