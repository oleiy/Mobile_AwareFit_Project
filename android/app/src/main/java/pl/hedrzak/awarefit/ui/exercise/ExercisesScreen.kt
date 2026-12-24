package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.shownFunction
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.TrimTransformation
import pl.hedrzak.awarefit.ui.component.assetUri
import pl.hedrzak.awarefit.ui.theme.AwareColors

private val THUMBNAIL_SIZE = 80.dp
private val THUMBNAIL_PADDING = 4.dp

/** Słownik ćwiczeń, a z [onPicked] także wybór jednego lub kilku ćwiczeń. */
@Composable
fun ExercisesScreen(
    onBack: () -> Unit,
    onSourcesClick: () -> Unit,
    /** Puste = sam słownik, bez zaznaczania. */
    onPicked: ((List<Long>) -> Unit)? = null,
    viewModel: ExercisesViewModel = viewModel(factory = ExercisesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query = viewModel.query
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    var isMuscleSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isFunctionSheetOpen by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    // Po zmianie filtra lista zaczyna się od góry.
    var shownFilter by rememberSaveable { mutableStateOf(filter.toString()) }
    LaunchedEffect(filter) {
        if (shownFilter != filter.toString()) {
            shownFilter = filter.toString()
            listState.scrollToItem(0)
        }
    }

    Scaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(if (onPicked == null) R.string.exercises_title else R.string.session_add_exercise),
                navigationIcon = { BackButton(onBack) },
                actions = { if (onPicked == null) MoreMenu(onSourcesClick) },
            )
        },
        bottomBar = {
            if (onPicked != null && selectedIds.isNotEmpty()) {
                SelectionBar(
                    count = selectedIds.size,
                    onClear = viewModel::onSelectionClear,
                    onAdd = { onPicked(selectedIds.toList()) },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            SearchField(query, viewModel::onQueryChange, onDone = { focusManager.clearFocus() })
            if (!state.isLoading) {
                Filters(
                    state = state,
                    filter = filter,
                    onMusclesClick = {
                        focusManager.clearFocus()
                        isMuscleSheetOpen = true
                    },
                    onFunctionClick = {
                        focusManager.clearFocus()
                        isFunctionSheetOpen = true
                    },
                )
            }
            // To samo ćwiczenie bywa w „Ostatnio używanych” i na pełnej liście, stąd osobne klucze.
            fun LazyListScope.exerciseRows(section: String, exercises: List<Exercise>) {
                itemsIndexed(exercises, key = { _, it -> "$section-${it.id}" }) { index, exercise ->
                    val openDetails = {
                        focusManager.clearFocus()
                        viewModel.onExerciseClick(exercise.id)
                    }
                    ExerciseRow(
                        exercise = exercise,
                        group = groupLabel(state, exercise),
                        function = shownFunction(exercise, filter, state.functions)
                            ?.name?.replaceFirstChar { it.uppercase() },
                        index = index,
                        count = exercises.size,
                        isSelected = if (onPicked == null) null else exercise.id in selectedIds,
                        onClick = { if (onPicked == null) openDetails() else viewModel.onSelectionToggle(exercise.id) },
                        onInfoClick = openDetails,
                    )
                }
            }
            if (!state.isLoading) LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (state.recentExercises.isNotEmpty()) {
                    item(key = "recent-header") {
                        ResultHeader(stringResource(R.string.exercises_recent), hasFilters = false, onClearFilters = {})
                    }
                    exerciseRows("recent", state.recentExercises)
                }
                item(key = "header") {
                    ResultHeader(headerText(state, filter), filter.hasSelection, viewModel::onClearFilters)
                }
                if (state.exercises.isEmpty()) {
                    item(key = "empty") {
                        NoResults(
                            query = query,
                            onClearQuery = { viewModel.onQueryChange("") },
                            onClearFilters = viewModel::onClearFilters,
                            modifier = Modifier.fillParentMaxWidth().padding(top = 32.dp),
                        )
                    }
                }
                exerciseRows("all", state.exercises)
            }
        }
    }

    if (isMuscleSheetOpen) {
        MuscleSheet(
            groups = state.groups,
            exercises = state.allExercises,
            filter = filter,
            functions = state.functions,
            onConfirm = { groupIds, isCardio ->
                viewModel.onMusclesSelected(groupIds, isCardio)
                isMuscleSheetOpen = false
            },
            onDismiss = { isMuscleSheetOpen = false },
        )
    }
    if (isFunctionSheetOpen) {
        FunctionSheet(
            options = state.functionOptions,
            selectedId = filter.functionId,
            groupNames = if (filter.groupIds.size > 1) {
                state.groups.associate { it.id to it.name }
            } else {
                emptyMap()
            },
            onSelect = {
                viewModel.onFunctionSelected(it)
                isFunctionSheetOpen = false
            },
            onDismiss = { isFunctionSheetOpen = false },
        )
    }
    details?.let { shown ->
        ExerciseDetailsSheet(
            details = shown,
            onDismiss = viewModel::onDetailsDismiss,
            // Razem z ćwiczeniami zaznaczonymi wcześniej, żeby wybór nie przepadł.
            onAdd = onPicked?.let { pick -> { pick((selectedIds.toList() + shown.id).distinct()) } },
        )
    }
}

/** Pasek zatwierdzenia wyboru; pojawia się po pierwszym zaznaczeniu. */
@Composable
private fun SelectionBar(count: Int, onClear: () -> Unit, onAdd: () -> Unit) {
    Surface(color = AwareColors.surfaceBar) {
        Row(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClear) { Text(stringResource(R.string.action_clear)) }
            Button(onClick = onAdd, modifier = Modifier.weight(1f)) {
                Text(pluralStringResource(R.plurals.exercises_add, count, count), textAlign = TextAlign.Center)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MoreMenu(onSourcesClick: () -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(painterResource(R.drawable.ic_more), stringResource(R.string.action_more))
        }
        DropdownMenuPopup(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShapes()) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sources_title)) },
                    onClick = {
                        isOpen = false
                        onSourcesClick()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onDone: () -> Unit) {
    Surface(
        shape = SearchBarDefaults.inputFieldShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        // Widać po 12 dp nad i pod polem: niżej 4 dp dokłada cel dotyku przycisków.
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
    ) {
        SearchBarDefaults.InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = { onDone() },
            expanded = false,
            onExpandedChange = {},
            placeholder = { Text(stringResource(R.string.exercises_search)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = if (query.isEmpty()) {
                null
            } else {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Dwa równe przyciski pod wyszukiwarką; każdy otwiera arkusz z wyborem. */
@Composable
private fun Filters(
    state: ExercisesUiState,
    filter: ExerciseFilter,
    onMusclesClick: () -> Unit,
    onFunctionClick: () -> Unit,
) {
    val selected = filter.groupIds.size + if (filter.isCardio) 1 else 0
    val function = state.functions[filter.functionId]
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterButton(
            text = when (selected) {
                0 -> stringResource(R.string.exercises_filter_muscle)
                1 -> selectionLabel(state, filter)
                else -> stringResource(R.string.exercises_groups_selected, selected)
            },
            isSelected = selected > 0,
            onClick = onMusclesClick,
            modifier = Modifier.weight(1f),
        )
        FilterButton(
            text = function?.name?.replaceFirstChar { it.uppercase() }
                ?: stringResource(R.string.exercises_filter_function),
            isSelected = function != null,
            // Cardio nie ma funkcji, a bez partii nie ma z czego wybierać.
            isEnabled = state.functionOptions.isNotEmpty(),
            onClick = onFunctionClick,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Wybrany filtr ma wypełnienie i nazwę wyboru; długa nazwa kończy się wielokropkiem. */
@Composable
private fun FilterButton(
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

@Composable
private fun ResultHeader(text: String, hasFilters: Boolean, onClearFilters: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(vertical = 14.dp),
        )
        if (hasFilters) {
            TextButton(onClick = onClearFilters) { Text(stringResource(R.string.exercises_clear_filters)) }
        }
    }
}

/** Co widać na liście i ile tego jest. */
@Composable
private fun headerText(state: ExercisesUiState, filter: ExerciseFilter): String {
    val count = state.exercises.size
    if (filter.query.isNotBlank()) {
        return pluralStringResource(R.plurals.exercises_results, count, count, filter.query.trim())
    }
    val function = state.functions[filter.functionId]?.name?.replaceFirstChar { it.uppercase() }
    val shown = function
        ?: if (filter.hasSelection) selectionLabel(state, filter) else stringResource(R.string.exercises_all)
    return stringResource(R.string.exercises_header, shown, pluralStringResource(R.plurals.exercises_count, count, count))
}

@Composable
private fun NoResults(
    query: String,
    onClearQuery: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasQuery = query.isNotBlank()
    EmptyState(
        icon = R.drawable.ic_search,
        title = stringResource(R.string.exercises_empty_title),
        body = if (hasQuery) {
            stringResource(R.string.exercises_empty_query, query.trim())
        } else {
            stringResource(R.string.exercises_empty_filters)
        },
        modifier = modifier,
        isScrollable = false,
        action = {
            TextButton(onClick = if (hasQuery) onClearQuery else onClearFilters) {
                Text(
                    stringResource(
                        if (hasQuery) R.string.exercises_clear_search else R.string.exercises_clear_filters,
                    ),
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExerciseRow(
    exercise: Exercise,
    group: String,
    function: String?,
    index: Int,
    count: Int,
    /** Puste = lista bez zaznaczania. */
    isSelected: Boolean?,
    onClick: () -> Unit,
    onInfoClick: () -> Unit,
) {
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    )
    val leading = @Composable { ExerciseImage(exercise.imagePath, isSelected == true) }
    val supporting = @Composable {
        Column {
            // Partia w kolorze i grubsza, funkcja zwykłym tekstem pomocniczym.
            Text(
                group,
                // Długa nazwa partii dzieli się z łącznikiem, a nie w przypadkowym miejscu.
                style = MaterialTheme.typography.labelLarge.copy(hyphens = Hyphens.Auto),
                color = MaterialTheme.colorScheme.primary,
            )
            function?.let { Text(it) }
        }
    }
    val trailing = @Composable {
        IconButton(onClick = onInfoClick) {
            Icon(painterResource(R.drawable.ic_info), stringResource(R.string.exercises_info, exercise.name))
        }
    }
    val name = @Composable { Text(exercise.name, style = MaterialTheme.typography.titleMedium) }
    // Domyślnie wysoki wiersz trzyma treść u góry, przez co dół wygląda na pusty.
    val alignment = Alignment.CenterVertically
    if (isSelected == null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            colors = colors,
            verticalAlignment = alignment,
            leadingContent = leading,
            supportingContent = supporting,
            trailingContent = trailing,
            content = name,
        )
    } else {
        SegmentedListItem(
            checked = isSelected,
            onCheckedChange = { onClick() },
            shapes = shapes,
            colors = colors,
            verticalAlignment = alignment,
            leadingContent = leading,
            supportingContent = supporting,
            trailingContent = trailing,
            content = name,
        )
    }
}

@Composable
private fun ExerciseImage(path: String?, isSelected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box {
        // Rysunek jest biały, więc kwadrat pod nim musi być ciemny; na zaznaczonym wierszu inny niż tło.
        Box(
            Modifier
                .size(thumbnailSize())
                .background(
                    if (isSelected) colors.surfaceContainer else colors.secondaryContainer,
                    MaterialTheme.shapes.medium,
                )
                .padding(THUMBNAIL_PADDING),
            contentAlignment = Alignment.Center,
        ) {
            if (path == null) {
                Icon(painterResource(R.drawable.ic_nav_training), contentDescription = null)
            } else {
                Thumbnail(path)
            }
        }
        // Zaznaczenie to nie tylko kolor; stan czytnik zna z samego wiersza.
        if (isSelected) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .background(colors.primary, CircleShape)
                    .padding(4.dp),
            )
        }
    }
}

/** Przy dużym tekście rysunek oddaje miejsce napisom. */
@Composable
private fun thumbnailSize() = if (LocalDensity.current.fontScale >= 1.5f) 56.dp else THUMBNAIL_SIZE

@Composable
private fun Thumbnail(path: String) {
    val context = LocalContext.current
    val size = thumbnailSize()
    val sidePx = with(LocalDensity.current) { (size - THUMBNAIL_PADDING * 2).roundToPx() }
    val request = remember(path, sidePx) {
        ImageRequest.Builder(context)
            .data(assetUri(path))
            // Zapas rozdzielczości na przycięcie marginesów.
            .size(sidePx * 2)
            .transformations(TrimTransformation(sidePx))
            .build()
    }
    AsyncImage(request, contentDescription = null, Modifier.fillMaxSize())
}

@Composable
private fun selectionLabel(state: ExercisesUiState, filter: ExerciseFilter): String {
    val names = state.groups.filter { it.id in filter.groupIds }.map { it.name } +
        listOfNotNull(stringResource(R.string.exercises_cardio).takeIf { filter.isCardio })
    return if (names.isEmpty()) stringResource(R.string.exercises_all_groups) else names.joinToString()
}

/** Partia główna nad nazwą; cardio nie ma partii ani funkcji. */
@Composable
private fun groupLabel(state: ExercisesUiState, exercise: Exercise): String {
    if (exercise.isCardio) return stringResource(R.string.exercises_cardio)
    val groups = state.groups.filter { it.id in exercise.primaryGroupIds }.joinToString { it.name }
    return groups.ifEmpty { stringResource(R.string.value_missing) }
}
