package pl.hedrzak.awarefit.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.shownFunction
import pl.hedrzak.awarefit.domain.model.Exercise
import pl.hedrzak.awarefit.domain.model.MuscleGroup
import pl.hedrzak.awarefit.domain.validation.EXERCISE_NAME_MAX
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.BackButton
import pl.hedrzak.awarefit.ui.component.ConfirmDialog
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.component.ExerciseThumbnail
import pl.hedrzak.awarefit.ui.component.FilterButton
import pl.hedrzak.awarefit.ui.component.IconLabel
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.contentWidth
import pl.hedrzak.awarefit.ui.navigation.ExerciseTarget
import pl.hedrzak.awarefit.ui.theme.AwareColors


/** Słownik ćwiczeń, a z [onPicked] także wybór jednego lub kilku ćwiczeń. */
@Composable
fun ExercisesScreen(
    onBack: () -> Unit,
    /** Nowe własne ćwiczenie, od razu z wpisaną nazwą. */
    onCreateClick: (name: String) -> Unit,
    onEditClick: (exerciseId: Long) -> Unit,
    /** Ćwiczenie właśnie dodane albo zmienione w formularzu. */
    savedExerciseId: Long?,
    onSavedExerciseShown: () -> Unit,
    /** Puste = sam słownik, bez zaznaczania. */
    onPicked: ((List<Long>) -> Unit)? = null,
    /** Podane = zamiana tego ćwiczenia: można zaznaczyć tylko jedno. */
    replacedName: String? = null,
    /** Skąd otwarto wybór. Do wykresu i do edytowanego treningu wybiera samo dotknięcie, bez zaznaczania. */
    target: ExerciseTarget = ExerciseTarget.DICTIONARY,
    viewModel: ExercisesViewModel = viewModel(factory = ExercisesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query = viewModel.query
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val details by viewModel.info.details.collectAsStateWithLifecycle()
    var isMuscleSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isFunctionSheetOpen by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val isForChart = target == ExerciseTarget.PROGRESS
    val isInstant = isForChart || target == ExerciseTarget.WORKOUT

    LaunchedEffect(savedExerciseId) {
        if (savedExerciseId != null) {
            if (onPicked == null || isInstant) {
                viewModel.info.open(savedExerciseId)
            } else {
                viewModel.onCreated(savedExerciseId, isSingle = replacedName != null)
            }
            onSavedExerciseShown()
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val hasSaveError by viewModel.hasSaveError.collectAsStateWithLifecycle()
    SaveErrorEffect(hasSaveError, snackbar, onRetry = null, viewModel::onSaveErrorDismiss)

    // Po zmianie filtra lista zaczyna się od góry.
    var shownFilter by rememberSaveable { mutableStateOf(filter.toString()) }
    LaunchedEffect(filter) {
        if (shownFilter != filter.toString()) {
            shownFilter = filter.toString()
            listState.scrollToItem(0)
        }
    }

    AwareScaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(
                    when {
                        onPicked == null -> R.string.exercises_title
                        replacedName != null -> R.string.session_swap_exercise
                        target == ExerciseTarget.PLAN -> R.string.plan_add_to
                        isForChart -> R.string.progress_pick_exercise
                        else -> R.string.session_add_exercise
                    },
                ),
                navigationIcon = { BackButton(onBack) },
                actions = {
                    // Nowe ćwiczenie nie ma jeszcze wyników, więc do wykresu nie ma po co go dodawać.
                    if (!isForChart) {
                        IconButton({ onCreateClick("") }) {
                            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.exercise_create))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (onPicked != null && selectedIds.isNotEmpty()) {
                SelectionBar(
                    label = if (replacedName == null) {
                        pluralStringResource(R.plurals.exercises_add, selectedIds.size, selectedIds.size)
                    } else {
                        val name = state.allExercises.find { it.id == selectedIds.first() }?.name.orEmpty()
                        stringResource(R.string.exercises_swap_to, name)
                    },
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
                    onHomeToggle = viewModel::onHomeToggle,
                    onFunctionClick = {
                        focusManager.clearFocus()
                        isFunctionSheetOpen = true
                    },
                )
            }
            if (replacedName != null) {
                Text(
                    stringResource(R.string.exercises_swapping, replacedName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            // To samo ćwiczenie bywa w „Ostatnio używanych” i na pełnej liście, stąd osobne klucze.
            fun LazyListScope.exerciseRows(section: String, exercises: List<Exercise>) {
                itemsIndexed(exercises, key = { _, it -> "$section-${it.id}" }) { index, exercise ->
                    val openDetails = {
                        focusManager.clearFocus()
                        viewModel.info.open(exercise.id)
                    }
                    ExerciseRow(
                        exercise = exercise,
                        group = groupLabel(state.groups, exercise),
                        function = shownFunction(exercise, filter, state.functions)
                            ?.name?.replaceFirstChar { it.uppercase() },
                        index = index,
                        count = exercises.size,
                        isSelected = if (onPicked == null || isInstant) null else exercise.id in selectedIds,
                        onClick = {
                            if (onPicked == null) {
                                openDetails()
                            } else if (isInstant) {
                                onPicked(listOf(exercise.id))
                            } else {
                                viewModel.onSelectionToggle(exercise.id, isSingle = replacedName != null)
                            }
                        },
                        onInfoClick = openDetails,
                        // W samym słowniku szczegóły otwiera cały wiersz.
                        hasInfoButton = onPicked != null,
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
                            hiddenHomeCount = state.hiddenHomeCount,
                            onShowHome = viewModel::onHomeToggle,
                            onClearQuery = { viewModel.onQueryChange("") },
                            onClearFilters = viewModel::onClearFilters,
                            onCreate = if (isForChart) null else ({ onCreateClick(query.trim().take(EXERCISE_NAME_MAX)) }),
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
        val results by viewModel.info.results.collectAsStateWithLifecycle()
        ExerciseDetailsSheet(
            details = shown,
            results = results,
            onDismiss = viewModel.info::close,
            // Razem z ćwiczeniami zaznaczonymi wcześniej, żeby wybór nie przepadł.
            onAdd = onPicked?.let { pick ->
                {
                    val others = if (replacedName == null) selectedIds.toList() else emptyList()
                    pick((others + shown.id).distinct())
                }
            },
            addLabel = stringResource(
                when {
                    replacedName != null -> R.string.details_swap
                    target == ExerciseTarget.PLAN -> R.string.plan_add_to
                    isForChart -> R.string.progress_show_exercise
                    else -> R.string.details_add
                },
            ),
            ownActions = if (onPicked == null && shown.isOwn) {
                OwnExerciseActions(
                    onEdit = {
                        // Po powrocie arkusz otworzy się od nowa, już ze zmianami.
                        viewModel.info.close()
                        onEditClick(shown.id)
                    },
                    onDelete = { viewModel.onRemoveClick(shown) },
                )
            } else {
                null
            },
        )
    }
    viewModel.removal?.let {
        ConfirmDialog(
            title = stringResource(R.string.exercise_delete_title),
            body = stringResource(if (it.isUsed) R.string.exercise_delete_used else R.string.exercise_delete_unused, it.name),
            confirmLabel = stringResource(R.string.action_delete),
            icon = R.drawable.ic_delete,
            isDestructive = true,
            onConfirm = viewModel::onRemoveConfirm,
            onDismiss = viewModel::onRemoveDismiss,
        )
    }
}

/** Pasek zatwierdzenia wyboru; pojawia się po pierwszym zaznaczeniu. */
@Composable
internal fun SelectionBar(label: String, onClear: () -> Unit, onAdd: () -> Unit) {
    Surface(color = AwareColors.surfaceBar) {
        Row(
            Modifier
                .contentWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClear) { Text(stringResource(R.string.action_clear)) }
            AwareButton(onClick = onAdd, modifier = Modifier.weight(1f)) {
                Text(label, textAlign = TextAlign.Center)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Surface(
        shape = SearchBarDefaults.inputFieldShape,
        color = scheme.surfaceContainerHigh,
        // Obrys jak w `AwareTextField`: samo tło pola prawie nie różni się od tła ekranu.
        border = if (isFocused) BorderStroke(2.dp, scheme.primary) else BorderStroke(1.dp, scheme.outline),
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
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Dwa równe przyciski pod wyszukiwarką otwierają arkusze; obok przełącznik ćwiczeń domowych. */
@Composable
private fun Filters(
    state: ExercisesUiState,
    filter: ExerciseFilter,
    onMusclesClick: () -> Unit,
    onFunctionClick: () -> Unit,
    onHomeToggle: () -> Unit,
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
        HomeToggle(hidesHome = filter.hidesHome, onToggle = onHomeToggle)
    }
}

/** Włączony: domowe ukryte (przekreślony domek). Nazwę pokazuje przytrzymanie i czyta czytnik. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeToggle(hidesHome: Boolean, onToggle: () -> Unit) {
    val label = stringResource(R.string.exercises_hide_home)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        FilledTonalIconToggleButton(checked = hidesHome, onCheckedChange = { onToggle() }) {
            Icon(painterResource(if (hidesHome) R.drawable.ic_home_off else R.drawable.ic_home_house), label)
        }
    }
}

@Composable
private fun ResultHeader(text: String, hasFilters: Boolean, onClearFilters: () -> Unit) {
    // Przy dużym tekście przycisk schodzi pod licznik, zamiast go ściskać.
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 14.dp),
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
    hiddenHomeCount: Int,
    onShowHome: () -> Unit,
    onClearQuery: () -> Unit,
    onClearFilters: () -> Unit,
    /** Puste = z tego miejsca nie dodaje się własnych ćwiczeń. */
    onCreate: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hasQuery = query.isNotBlank()
    EmptyState(
        icon = R.drawable.ic_search,
        title = stringResource(R.string.exercises_empty_title),
        body = when {
            hiddenHomeCount > 0 -> stringResource(R.string.exercises_empty_home)
            hasQuery -> stringResource(R.string.exercises_empty_query, query.trim())
            else -> stringResource(R.string.exercises_empty_filters)
        },
        modifier = modifier,
        isScrollable = false,
        action = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasQuery && onCreate != null) {
                    FilledTonalButton(onCreate) { IconLabel(R.drawable.ic_add, stringResource(R.string.exercise_create)) }
                }
                when {
                    hiddenHomeCount > 0 -> TextButton(onShowHome) {
                        Text(stringResource(R.string.exercises_show_home, hiddenHomeCount))
                    }
                    hasQuery -> TextButton(onClearQuery) { Text(stringResource(R.string.exercises_clear_search)) }
                    else -> TextButton(onClearFilters) { Text(stringResource(R.string.exercises_clear_filters)) }
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExerciseRow(
    exercise: Exercise,
    group: String,
    function: String?,
    index: Int,
    count: Int,
    /** Puste = lista bez zaznaczania. */
    isSelected: Boolean?,
    onClick: () -> Unit,
    onInfoClick: () -> Unit,
    hasInfoButton: Boolean = true,
) {
    val shapes = ListItemDefaults.segmentedShapes(index, count)
    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    )
    val leading = @Composable {
        ExerciseThumbnail(
            exercise.imagePath,
            // Przy dużym tekście rysunek oddaje miejsce napisom.
            size = if (LocalDensity.current.fontScale >= 1.5f) 56.dp else 80.dp,
            name = exercise.name,
            onInfoClick = onInfoClick,
            isChecked = isSelected == true,
            // Na zaznaczonym wierszu inny niż tło.
            containerColor = with(MaterialTheme.colorScheme) {
                if (isSelected == true) surfaceContainer else secondaryContainer
            },
        )
    }
    val supporting = @Composable {
        Column {
            // Partia w kolorze i grubsza, funkcja zwykłym tekstem pomocniczym.
            Text(
                if (exercise.isOwn) stringResource(R.string.exercise_own_group, group) else group,
                // Długa nazwa partii dzieli się z łącznikiem, a nie w przypadkowym miejscu.
                style = MaterialTheme.typography.labelLarge.copy(hyphens = Hyphens.Auto),
                color = MaterialTheme.colorScheme.primary,
            )
            function?.let { Text(it) }
        }
    }
    val infoButton = @Composable {
        IconButton(onClick = onInfoClick) {
            Icon(painterResource(R.drawable.ic_info), stringResource(R.string.exercises_info, exercise.name))
        }
    }
    val trailing = infoButton.takeIf { hasInfoButton }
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
private fun selectionLabel(state: ExercisesUiState, filter: ExerciseFilter): String {
    val names = state.groups.filter { it.id in filter.groupIds }.map { it.name } +
        listOfNotNull(stringResource(R.string.exercises_cardio).takeIf { filter.isCardio })
    return if (names.isEmpty()) stringResource(R.string.exercises_all_groups) else names.joinToString()
}

/** Partia główna nad nazwą; cardio nie ma partii ani funkcji. */
@Composable
internal fun groupLabel(allGroups: List<MuscleGroup>, exercise: Exercise): String {
    if (exercise.isCardio) return stringResource(R.string.exercises_cardio)
    val groups = allGroups.filter { it.id in exercise.primaryGroupIds }.joinToString { it.name }
    return groups.ifEmpty { stringResource(R.string.value_missing) }
}
