package pl.hedrzak.awarefit.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.TimeText
import pl.hedrzak.awarefit.ui.component.contentWidth
import pl.hedrzak.awarefit.ui.format.formatCountdown
import pl.hedrzak.awarefit.ui.format.formatDuration
import pl.hedrzak.awarefit.ui.session.RestUi
import pl.hedrzak.awarefit.ui.session.restDescription

/** Trwający trening nad dolnym paskiem (B3). Dotknięcie wraca do treningu. */
@Composable
fun SessionBanner(session: SessionBannerUi, viewModel: SessionBannerViewModel, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val openLabel = stringResource(R.string.session_return)
    OutlinedCard(
        onClick = onClick,
        colors = CardDefaults.outlinedCardColors(
            containerColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
        ),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .contentWidth()
            // Odstęp u góry oddziela pasek od przewijanej treści.
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .semantics { onClick(openLabel, null) },
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProgressRing(session)
            // Przy dużym tekście czas schodzi pod nazwę, bo inaczej nie zostałoby na nią miejsca.
            val isStacked = LocalDensity.current.fontScale >= 1.3f
            Column(Modifier.weight(1f)) {
                val title = session.title?.ifBlank { null } ?: stringResource(R.string.banner_untitled)
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ProgressText(session, viewModel)
                if (isStacked) ElapsedText(session.isPaused, viewModel)
            }
            if (!isStacked) ElapsedText(session.isPaused, viewModel)
            FilledIconButton(
                onClick = { viewModel.onTimerToggle(isRunning = session.isPaused) },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ),
            ) { PauseIcon(session.isPaused) }
        }
    }
}

@Composable
internal fun PauseIcon(isPaused: Boolean) = Icon(
    painterResource(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause),
    stringResource(if (isPaused) R.string.banner_resume else R.string.banner_pause),
)

/** Czas treningu, a obok trwająca przerwa; na karcie Startu, gdzie paska nie ma. */
@Composable
internal fun SessionTime(viewModel: SessionBannerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val session = state.session ?: return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        ElapsedText(isPaused = false, viewModel)
        rest?.let { RestText(it, session) }
    }
}

@Composable
private fun ElapsedText(isPaused: Boolean, viewModel: SessionBannerViewModel) {
    val elapsed by viewModel.elapsed.collectAsStateWithLifecycle()
    val time = formatDuration(elapsed)
    val colors = MaterialTheme.colorScheme
    Column {
        TimeText(
            time,
            description = time,
            style = MaterialTheme.typography.titleLarge.copy(
                color = if (isPaused) colors.onSurfaceVariant else colors.onSurface,
            ),
        )
        if (isPaused) SecondLine(stringResource(R.string.timer_paused))
    }
}

/** Postęp mówi też tekst obok, więc czytnik pomija pierścień. */
@Composable
private fun ProgressRing(session: SessionBannerUi) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = {
                if (session.exerciseCount == 0) 0f else session.exerciseNumber.toFloat() / session.exerciseCount
            },
            color = colors.primary,
            trackColor = colors.outlineVariant,
            strokeWidth = 3.dp,
            modifier = Modifier.size(40.dp),
        )
        Icon(
            painterResource(R.drawable.ic_nav_training),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ProgressText(session: SessionBannerUi, viewModel: SessionBannerViewModel) {
    val rest by viewModel.rest.collectAsStateWithLifecycle()
    val current = rest
    when {
        current != null -> RestText(current, session)
        session.exerciseCount == 0 -> SecondLine(stringResource(R.string.banner_no_exercises))
        else -> SecondLine(stringResource(R.string.banner_exercise, session.exerciseNumber, session.exerciseCount))
    }
}

@Composable
private fun SecondLine(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** „Przerwa 01:12, seria 2 z 4”, z samą przerwą w kolorze akcentu. */
@Composable
private fun RestText(rest: RestUi, session: SessionBannerUi) {
    val accent = MaterialTheme.colorScheme.primary
    val style = MaterialTheme.typography.bodySmall.copy(color = accent)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (rest.isFinished) {
            Text(stringResource(R.string.rest_done_title), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            if (rest.rest.isPaused) {
                Icon(
                    painterResource(R.drawable.ic_pause),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(end = 4.dp).size(14.dp),
                )
            }
            TimeText(
                stringResource(R.string.rest_idle, formatCountdown(rest.leftSeconds)),
                description = restDescription(rest),
                style = style,
            )
        }
        if (session.nextSetNumber != null) {
            SecondLine(
                stringResource(R.string.banner_rest_set, session.nextSetNumber, session.restSetCount),
                Modifier.weight(1f, fill = false),
            )
        }
    }
}
