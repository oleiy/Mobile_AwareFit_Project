package pl.hedrzak.awarefit.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.moved
import pl.hedrzak.awarefit.domain.calc.reordered

/** Ćwiczenie na liście do ustawienia. [isLocked] = ukończone, stoi na górze i się nie przesuwa. */
data class ReorderItem(val id: Long, val name: String, val text: String, val isLocked: Boolean = false)

/**
 * Kolejność ćwiczeń (F1–F3, I12): przeciąganie za uchwyt albo „Przesuń w górę” i „Przesuń w dół” w menu.
 * Zastępuje treść ekranu, z którego się otwiera; [onDone] dostaje numery w nowej kolejności.
 */
@Composable
fun ReorderScreen(items: List<ReorderItem>, onDone: (List<Long>) -> Unit, onClose: () -> Unit) {
    val initial = rememberSaveable { items.map { it.id }.toLongArray() }
    var order by rememberSaveable { mutableStateOf(initial) }
    val hasChanges = !order.contentEquals(initial)
    val onGuardedBack = rememberGuardedBack(hasChanges, onClose)
    // To nie jest osobne miejsce w nawigacji, więc bez zmian „wstecz” też trzeba obsłużyć tutaj.
    BackHandler(enabled = !hasChanges, onBack = onClose)

    val byId = items.associateBy { it.id }
    val shown = reordered(items.map { it.id }, order.toList()).mapNotNull { byId[it] }
    val lockedCount = shown.count { it.isLocked }
    val move by rememberUpdatedState { from: Int, to: Int ->
        if (minOf(from, to) >= lockedCount) order = shown.map { it.id }.moved(from, to).toLongArray()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val drag = remember(listState, scope) { DragState(listState, scope, motion) { from, to -> move(from, to) } }
    drag.order = shown.map { it.id }
    drag.lockedCount = lockedCount
    LaunchedEffect(drag.draggedId) { if (drag.draggedId != null) drag.scrollAtEdges() }

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(R.string.reorder_title),
                navigationIcon = {
                    IconButton(onClick = onGuardedBack) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close))
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            // Także bez zmian: ukończone stoją tu na górze, a w treningu mogły być niżej.
                            onDone(shown.map { it.id })
                            onClose()
                        },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) { Text(stringResource(R.string.reorder_done), maxLines = 1) }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                stringResource(if (lockedCount > 0) R.string.reorder_hint_locked else R.string.reorder_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(shown, key = { _, it -> it.id }) { index, item ->
                    val isDragged = item.id == drag.draggedId
                    val isLifted = isDragged || item.id == drag.settlingId
                    ItemRow(
                        item = item,
                        number = index + 1,
                        isDragged = isDragged,
                        onMoveUp = { move(index, index - 1) }.takeIf { index > lockedCount },
                        onMoveDown = { move(index, index + 1) }.takeIf { index < shown.lastIndex },
                        handle = Modifier.pointerInput(item.id) {
                            detectDragGestures(
                                onDragStart = { drag.start(item.id) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    drag.dragBy(amount.y)
                                },
                                onDragEnd = drag::stop,
                                onDragCancel = drag::stop,
                            )
                        },
                        modifier = if (isLifted) {
                            Modifier.zIndex(1f).graphicsLayer { translationY = drag.offsetOf(item.id) }
                        } else {
                            Modifier.animateItem()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemRow(
    item: ReorderItem,
    number: Int,
    isDragged: Boolean,
    /** Puste = wyżej już się nie da. */
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    handle: Modifier,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val up = stringResource(R.string.reorder_up)
    val down = stringResource(R.string.reorder_down)
    val actions = if (item.isLocked) {
        emptyList()
    } else {
        listOfNotNull(onMoveUp?.let { up to it }, onMoveDown?.let { down to it }).map { (label, action) ->
            CustomAccessibilityAction(label) {
                action()
                true
            }
        }
    }
    OutlinedCard(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { customActions = actions },
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isDragged) colors.surfaceContainerHigh else colors.surfaceContainer,
            contentColor = colors.onSurface,
        ),
        border = BorderStroke(1.dp, if (isDragged) colors.primary else colors.outlineVariant),
    ) {
        Row(
            Modifier.heightIn(min = 72.dp).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Przy dużym tekście numer oddaje miejsce nazwie; o kolejności mówi sama lista.
            if (item.isLocked) {
                CheckBadge(stringResource(R.string.session_completed))
            } else if (LocalDensity.current.fontScale < 1.5f) {
                NumberBadge(number)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.isLocked) colors.onSurfaceVariant else colors.onSurface,
                )
                Text(item.text, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (item.isLocked) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    // Że jest ukończone, mówi już znak po lewej.
                    Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = colors.onSurfaceVariant)
                }
            } else {
                Row {
                    OptionsMenu(
                        description = stringResource(R.string.session_exercise_options, item.name),
                        options = listOf(
                            MenuOption(R.drawable.ic_arrow_up, up, isEnabled = onMoveUp != null) { onMoveUp?.invoke() },
                            MenuOption(R.drawable.ic_arrow_down, down, isEnabled = onMoveDown != null) { onMoveDown?.invoke() },
                        ),
                        delete = null,
                    )
                    Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
                        // Czytnik ekranu nie przeciąga; ma to samo w menu i w akcjach wiersza.
                        Icon(painterResource(R.drawable.ic_drag), contentDescription = null, tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Przeciągany wiersz: gdzie jest pod palcem i kiedy zamienia się miejscem z sąsiadem. */
private class DragState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val motion: FiniteAnimationSpec<Float>,
    private val onMove: (from: Int, to: Int) -> Unit,
) {
    var order: List<Long> = emptyList()
    var lockedCount = 0

    var draggedId by mutableStateOf<Long?>(null)
        private set

    /** Wiersz puszczony, który jeszcze dojeżdża na swoje miejsce. */
    var settlingId by mutableStateOf<Long?>(null)
        private set
    private val settling = Animatable(0f)

    /** Góra wiersza pod palcem, liczona w oknie listy, więc przewijanie jej nie zmienia. */
    private var startOffset by mutableIntStateOf(0)
    private var distance by mutableFloatStateOf(0f)
    private val top: Float get() = startOffset + distance

    private fun find(id: Long?): LazyListItemInfo? = listState.layoutInfo.visibleItemsInfo.find { it.key == id }

    fun offsetOf(id: Long): Float = when (id) {
        draggedId -> find(id)?.let { top - it.offset } ?: 0f
        settlingId -> settling.value
        else -> 0f
    }

    fun start(id: Long) {
        val item = find(id) ?: return
        settlingId = null
        startOffset = item.offset
        distance = 0f
        draggedId = id
    }

    fun dragBy(amount: Float) {
        if (draggedId == null) return
        distance += amount
        swapWithNeighbour()
    }

    fun stop() {
        val id = draggedId ?: return
        val left = offsetOf(id)
        draggedId = null
        settlingId = id
        scope.launch {
            settling.snapTo(left)
            settling.animateTo(0f, motion)
            if (settlingId == id) settlingId = null
        }
    }

    /** Zamiana dopiero za środkiem sąsiada, żeby wiersze o różnej wysokości nie skakały tam i z powrotem. */
    private fun swapWithNeighbour() {
        val id = draggedId ?: return
        val dragged = find(id) ?: return
        val from = order.indexOf(id)
        val target = listState.layoutInfo.visibleItemsInfo.filter { item ->
            val center = item.offset + item.size / 2
            when {
                item.key == id -> false
                item.offset > dragged.offset -> top + dragged.size > center
                else -> top < center
            }
        }.maxByOrNull { kotlin.math.abs(it.offset - dragged.offset) } ?: return
        val to = order.indexOf(target.key)
        // Układ listy bywa o klatkę starszy niż kolejność; wtedy ta sama zamiana cofnęłaby się od razu.
        if (to < lockedCount || (target.offset > dragged.offset) != (to > from)) return
        // Lista pilnuje pierwszego widocznego wiersza, więc bez tego pojechałaby razem z nim.
        val first = listState.firstVisibleItemIndex
        if (from == first || to == first) listState.requestScrollToItem(first, listState.firstVisibleItemScrollOffset)
        onMove(from, to)
    }

    /** Przewija listę, gdy wiersz jest trzymany przy jej krawędzi. */
    suspend fun scrollAtEdges() {
        val id = draggedId
        while (scope.isActive && id != null && draggedId == id) {
            withFrameNanos {}
            val item = find(id) ?: continue
            val index = order.indexOf(id)
            val layout = listState.layoutInfo
            val above = layout.viewportStartOffset - top
            val below = top + item.size - layout.viewportEndOffset
            val step = when {
                above > 0 && index > lockedCount -> -above
                below > 0 && index < order.lastIndex -> below
                else -> continue
            }
            // Im dalej za krawędzią, tym szybciej, ale tak, żeby dało się nadążyć wzrokiem.
            listState.scrollBy((step * 0.1f).coerceIn(-item.size / 6f, item.size / 6f))
            swapWithNeighbour()
        }
    }
}
