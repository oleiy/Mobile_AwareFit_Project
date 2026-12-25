package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.format.formatStopwatch
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Stoper treningu (M1, M2). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerSheet(viewModel: SessionViewModel, isPaused: Boolean, onEditClick: (elapsed: Long) -> Unit, onDismiss: () -> Unit) {
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetHeader(stringResource(R.string.timer_title), onDismiss)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = colors.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = if (isPaused) colors.onSecondaryContainer else AwareColors.success
                    Icon(
                        painterResource(if (isPaused) R.drawable.ic_pause else R.drawable.ic_play),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        stringResource(if (isPaused) R.string.timer_paused else R.string.timer_running),
                        style = MaterialTheme.typography.labelLarge,
                        color = tint,
                    )
                }
            }
            val time = formatStopwatch(elapsed)
            TimeText(
                time,
                description = time,
                style = MaterialTheme.typography.displayMedium.copy(
                    color = if (isPaused) colors.onSurfaceVariant else colors.onSurface,
                ),
                modifier = Modifier.padding(vertical = 16.dp),
            )
            AwareButton(onClick = { viewModel.onTimerToggle(isRunning = isPaused) }, modifier = Modifier.fillMaxWidth()) {
                IconLabel(
                    if (isPaused) R.drawable.ic_play else R.drawable.ic_pause,
                    stringResource(if (isPaused) R.string.timer_resume else R.string.timer_pause),
                )
            }
            FilledTonalButton(
                onClick = { onEditClick(elapsed) },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                IconLabel(R.drawable.ic_edit, stringResource(R.string.timer_edit))
            }
        }
    }
}
