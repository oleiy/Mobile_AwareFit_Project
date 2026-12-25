package pl.hedrzak.awarefit.ui.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.format.formatStopwatch
import pl.hedrzak.awarefit.ui.theme.AwareColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SessionTopBar(
    viewModel: SessionViewModel,
    isPaused: Boolean,
    onTimerClick: () -> Unit,
    hasNote: Boolean,
    onNoteClick: () -> Unit,
    isFinishPrimary: Boolean,
    onMinimize: () -> Unit,
    onFinishClick: () -> Unit,
) {
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    // Dwa wiersze tekstu (16 + 28 sp) muszą się zmieścić także przy dużej czcionce.
    val textHeight = with(LocalDensity.current) { 44.sp.toDp() } + 12.dp
    Column {
        TopAppBar(
            title = {
                Column(
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            onClickLabel = stringResource(R.string.timer_title),
                            role = Role.Button,
                            onClick = onTimerClick,
                        )
                        .heightIn(min = 48.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Odstęp liter w em maleje razem z tekstem, gdy brakuje miejsca.
                    val label = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.04.em)
                    val muted = MaterialTheme.colorScheme.onSurfaceVariant
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isPaused) Icon(painterResource(R.drawable.ic_pause), null, Modifier.size(14.dp), tint = muted)
                        Text(
                            stringResource(if (isPaused) R.string.timer_paused else R.string.session_time),
                            style = label,
                            color = muted,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = label.fontSize * 0.35f, maxFontSize = label.fontSize),
                        )
                    }
                    val time = formatStopwatch(elapsed)
                    TimeText(
                        time,
                        description = time,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = with(MaterialTheme.colorScheme) { if (isPaused) onSurfaceVariant else onSurface },
                        ),
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onMinimize) {
                    Icon(painterResource(R.drawable.ic_chevron_down), stringResource(R.string.session_minimize))
                }
            },
            actions = {
                IconButton(onClick = onNoteClick) {
                    BadgedBox(badge = { if (hasNote) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
                        Icon(
                            painterResource(R.drawable.ic_note),
                            stringResource(if (hasNote) R.string.session_note_added else R.string.session_note),
                        )
                    }
                }
                // W treningu bez ćwiczeń głównym przyciskiem jest „Dodaj ćwiczenie”.
                val modifier = Modifier.padding(horizontal = 8.dp)
                val label = @Composable { Text(stringResource(R.string.session_finish), maxLines = 1) }
                if (isFinishPrimary) {
                    // Jasne primary, żeby w pasku był najmocniejszym elementem ekranu.
                    Button(onFinishClick, modifier) { label() }
                } else {
                    FilledTonalButton(onFinishClick, modifier) { label() }
                }
            },
            expandedHeight = max(TopAppBarDefaults.TopAppBarExpandedHeight, textHeight),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AwareColors.surfaceBar),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
