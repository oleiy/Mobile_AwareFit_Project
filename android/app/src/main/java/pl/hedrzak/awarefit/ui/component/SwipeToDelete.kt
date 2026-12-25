package pl.hedrzak.awarefit.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.R
import kotlin.math.roundToInt

/** Przycisk 48 dp i odstęp od wiersza. */
private val REVEAL_WIDTH = 56.dp
private val FLING_VELOCITY = 400.dp

/**
 * Wiersz, który po przesunięciu w lewo odsłania kosz. Samo przesunięcie niczego nie usuwa,
 * dopiero dotknięcie kosza. Ta sama akcja musi być też dostępna bez gestu.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SwipeToDelete(
    isOpen: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    deleteLabel: String,
    /** Gdzie stoi kosz; [Alignment.TopEnd], gdy pod wierszem z polami jest jeszcze tekst. */
    buttonAlignment: Alignment = Alignment.CenterEnd,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val width = with(density) { REVEAL_WIDTH.toPx() }
    val flingVelocity = with(density) { FLING_VELOCITY.toPx() }
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val offset = remember { Animatable(0f) }
    val isRevealed by remember { derivedStateOf { offset.value < 0f } }

    LaunchedEffect(isOpen, width) { offset.animateTo(if (isOpen) -width else 0f, motion) }

    Box(
        Modifier
            .fillMaxWidth()
            .clipToBounds()
            .draggable(
                state = rememberDraggableState { delta ->
                    scope.launch { offset.snapTo((offset.value + delta).coerceIn(-width, 0f)) }
                },
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val opens = when {
                        velocity < -flingVelocity -> true
                        velocity > flingVelocity -> false
                        else -> offset.value < -width / 2
                    }
                    onOpenChange(opens)
                    // Stan mógł się nie zmienić, więc wiersz trzeba domknąć tutaj.
                    scope.launch { offset.animateTo(if (opens) -width else 0f, motion) }
                },
            ),
    ) {
        Box(Modifier.offset { IntOffset(offset.value.roundToInt(), 0) }) { content() }
        if (isRevealed) {
            FilledIconButton(
                onClick = onDelete,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier
                    .align(buttonAlignment)
                    .offset { IntOffset((width + offset.value).roundToInt(), 0) },
            ) {
                Icon(painterResource(R.drawable.ic_delete), deleteLabel)
            }
        }
    }
}
