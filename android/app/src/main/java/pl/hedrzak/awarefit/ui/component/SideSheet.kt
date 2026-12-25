package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val MAX_WIDTH = 400.dp

/** Widoczny pasek ekranu pod spodem; dotknięcie go zamyka arkusz. */
private val VISIBLE_EDGE = 48.dp
private const val SCRIM_ALPHA = 0.32f

/**
 * Boczny arkusz Material 3: `material3` 1.5.0 nie ma takiego komponentu. Zamyka go przycisk, gest
 * w prawo, dotknięcie obok i wstecz. [content] dostaje funkcję, która zamyka z animacją.
 */
@Composable
fun SideSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = remember { AnchoredDraggableState(initialValue = false) }
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val close: () -> Unit = {
        scope.launch {
            state.animateTo(false, motion)
            currentOnDismiss()
        }
    }

    // Okno ma własny rejestr stanu, który ginie po przejściu na inny ekran; ten z ekranu zostaje.
    val savedState = LocalSaveableStateRegistry.current

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = dialogWindow()
        // Przyciemnienie i ruch rysuje arkusz, razem z gestem.
        SideEffect {
            window?.setDimAmount(0f)
            window?.setWindowAnimations(0)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = minOf(MAX_WIDTH, maxWidth - VISIBLE_EDGE)
            val widthPx = with(LocalDensity.current) { width.toPx() }
            val anchors = remember(widthPx) {
                DraggableAnchors {
                    true at 0f
                    false at widthPx
                }
            }
            SideEffect { state.updateAnchors(anchors, state.targetValue) }
            LaunchedEffect(Unit) { state.animateTo(true, motion) }
            // Osobno, bo zamknięcie w trakcie wysuwania przerywa tamtą animację; bez tego zostałoby
            // niewidoczne okno, które blokuje ekran.
            LaunchedEffect(Unit) {
                snapshotFlow { state.offset < state.anchors.maxPosition() }.dropWhile { !it }.first { !it }
                currentOnDismiss()
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1 - state.offsetOr(widthPx) / widthPx).coerceIn(0f, 1f) }
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
                    // Bez roli przycisku: czytnik ma przycisk zamknięcia w nagłówku.
                    .pointerInput(Unit) { detectTapGestures { close() } },
            )
            Surface(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset { IntOffset(state.offsetOr(widthPx).roundToInt(), 0) }
                    .width(width)
                    .fillMaxHeight()
                    .anchoredDraggable(
                        state,
                        Orientation.Horizontal,
                        flingBehavior = AnchoredDraggableDefaults.flingBehavior(state, animationSpec = motion),
                    )
                    .semantics { paneTitle = title },
                shape = MaterialTheme.shapes.large.copy(topEnd = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.safeDrawingPadding()) {
                    SheetHeader(title, close)
                    CompositionLocalProvider(LocalSaveableStateRegistry provides savedState) { content(close) }
                }
            }
        }
    }
}

/** Zanim arkusz pozna swoją szerokość, jest schowany; sprężysty ruch nie odsłania pustego brzegu. */
private fun AnchoredDraggableState<Boolean>.offsetOr(hidden: Float) =
    if (offset.isNaN()) hidden else offset.coerceAtLeast(0f)
