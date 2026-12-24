package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.REST_STEP_SECONDS
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SheetHeader
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.format.formatCountdown

private val RING_SIZE = 200.dp
private val RING_WIDTH = 12.dp

/** Minutnik przerwy (M4), a po odliczeniu komunikat o jej końcu (M5). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestTimerSheet(rest: RestUi, viewModel: SessionViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(
        // Zamknięcie komunikatu o końcu przerwy kończy też samą przerwę.
        onDismissRequest = {
            if (rest.isFinished) viewModel.onRestEnd()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        SheetHeader(stringResource(R.string.rest_title)) {
            if (rest.isFinished) viewModel.onRestEnd()
            onDismiss()
        }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            rest.exerciseName?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Ring(rest)
            if (rest.isFinished) {
                Column {
                    AwareButton(
                        onClick = {
                            viewModel.onRestEnd()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.action_close)) }
                    FilledTonalButton(
                        onClick = { viewModel.onRestShift(REST_STEP_SECONDS) },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) { IconLabel(R.drawable.ic_add, stringResource(R.string.rest_add)) }
                }
            } else {
                Controls(rest, viewModel)
                TextButton(
                    onClick = {
                        viewModel.onRestEnd()
                        onDismiss()
                    },
                ) { IconLabel(R.drawable.ic_skip, stringResource(R.string.rest_skip)) }
            }
        }
    }
}

@Composable
private fun Ring(rest: RestUi) {
    val colors = MaterialTheme.colorScheme
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { if (rest.isFinished) 1f else rest.leftSeconds.toFloat() / rest.rest.totalSeconds },
            strokeWidth = RING_WIDTH,
            color = colors.primary,
            trackColor = colors.secondaryContainer,
            // Czas czyta tekst w środku.
            modifier = Modifier.size(RING_SIZE).clearAndSetSemantics {},
        )
        Column(
            Modifier.size(RING_SIZE).padding(RING_WIDTH * 2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (rest.isFinished) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.primary)
                Column(
                    Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RingText(stringResource(R.string.rest_done_title), MaterialTheme.typography.titleMedium, colors.onSurface)
                    RingText(
                        stringResource(R.string.rest_done_body),
                        MaterialTheme.typography.bodyMedium,
                        colors.onSurfaceVariant,
                    )
                }
            } else {
                val left = formatCountdown(rest.leftSeconds)
                val total = formatCountdown(rest.rest.totalSeconds)
                TimeText(
                    left,
                    description = restDescription(rest),
                    style = MaterialTheme.typography.displayMedium.copy(
                        color = if (rest.rest.isPaused) colors.onSurfaceVariant else colors.onSurface,
                    ),
                )
                RingText(
                    if (rest.rest.isPaused) {
                        stringResource(R.string.rest_paused)
                    } else {
                        stringResource(R.string.rest_total, total)
                    },
                    MaterialTheme.typography.bodyMedium,
                    colors.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

/** Pierścień ma stały rozmiar, więc duży tekst się w nim zmniejsza. */
@Composable
private fun RingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.5f, maxFontSize = style.fontSize),
    )
}

@Composable
fun restDescription(rest: RestUi): String = stringResource(
    if (rest.rest.isPaused) R.string.rest_paused_description else R.string.rest_running_description,
    formatCountdown(rest.leftSeconds),
    formatCountdown(rest.rest.totalSeconds),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Controls(rest: RestUi, viewModel: SessionViewModel) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        ShiftButton(
            stringResource(R.string.rest_minus),
            stringResource(R.string.rest_minus_description),
            Modifier.weight(1f),
        ) { viewModel.onRestShift(-REST_STEP_SECONDS) }
        FilledIconButton(
            onClick = { viewModel.onRestToggle(isRunning = rest.rest.isPaused) },
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            ),
            modifier = Modifier.size(IconButtonDefaults.mediumContainerSize()),
        ) {
            Icon(
                painterResource(if (rest.rest.isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                stringResource(if (rest.rest.isPaused) R.string.rest_resume else R.string.rest_pause),
            )
        }
        ShiftButton(
            stringResource(R.string.rest_plus),
            stringResource(R.string.rest_plus_description),
            Modifier.weight(1f),
        ) { viewModel.onRestShift(REST_STEP_SECONDS) }
    }
}

@Composable
private fun ShiftButton(text: String, description: String, modifier: Modifier, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = modifier) {
        Text(text, maxLines = 1, softWrap = false, modifier = Modifier.semantics { contentDescription = description })
    }
}
