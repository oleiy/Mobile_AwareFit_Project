package pl.hedrzak.awarefit.ui.dictionary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.CatalogExercise
import pl.hedrzak.awarefit.ui.theme.AwareColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(viewModel: DictionaryViewModel, onBack: () -> Unit, onSources: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickingGroups by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.dictionary)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                    }
                },
                actions = {
                    TextButton(onClick = onSources) { Text(stringResource(R.string.sources)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AwareColors.surfaceBar),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.filter.query,
                onValueChange = viewModel::search,
                placeholder = { Text(stringResource(R.string.search_exercise)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                trailingIcon = {
                    if (state.filter.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.search("") }) {
                            Icon(painterResource(R.drawable.ic_close), stringResource(R.string.clear_search))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            FilterRow(state, viewModel, onPickGroups = { pickingGroups = true })
            ExerciseList(state, viewModel)
        }
    }

    if (pickingGroups) {
        MuscleSheet(state, viewModel, onDismiss = { pickingGroups = false })
    }
    state.details?.let { DetailsSheet(it, onDismiss = viewModel::hideDetails) }
}

@Composable
private fun FilterRow(state: DictionaryState, viewModel: DictionaryViewModel, onPickGroups: () -> Unit) {
    var functionMenu by rememberSaveable { mutableStateOf(false) }
    val selected = state.catalog?.groups.orEmpty().filter { it.key in state.filter.groups }.map { it.name } +
        if (state.filter.cardio) listOf(stringResource(R.string.cardio)) else emptyList()

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selected.isNotEmpty(),
            onClick = onPickGroups,
            label = {
                Text(
                    when (selected.size) {
                        0 -> stringResource(R.string.muscle_group)
                        1 -> selected.first()
                        else -> stringResource(R.string.groups_selected, selected.size)
                    },
                )
            },
            trailingIcon = { Icon(painterResource(R.drawable.ic_dropdown), null) },
        )
        if (state.functions.isNotEmpty()) {
            Box {
                FilterChip(
                    selected = state.filter.function != null,
                    onClick = { functionMenu = true },
                    label = { Text(state.filter.function ?: stringResource(R.string.muscle_function)) },
                    trailingIcon = { Icon(painterResource(R.drawable.ic_dropdown), null) },
                )
                DropdownMenu(expanded = functionMenu, onDismissRequest = { functionMenu = false }) {
                    (listOf(null) + state.functions).forEach { name ->
                        DropdownMenuItem(
                            text = { Text(name ?: stringResource(R.string.all_functions)) },
                            onClick = {
                                viewModel.selectFunction(name)
                                functionMenu = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseList(state: DictionaryState, viewModel: DictionaryViewModel) {
    if (state.catalog == null) return
    // To samo ćwiczenie może być w dwóch sekcjach, więc liczymy je raz.
    val count = state.sections.flatMap { it.exercises }.distinctBy { it.id }.size

    if (count == 0) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.no_results_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.no_results_body), textAlign = TextAlign.Center)
            if (state.filter.query.isNotEmpty()) {
                TextButton(onClick = { viewModel.search("") }) { Text(stringResource(R.string.clear_search)) }
            }
            if (state.filter.active) {
                TextButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.clear_filters)) }
            }
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        if (state.recent.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.recently_used)) }
            items(state.recent, key = { "recent-${it.id}" }) { ExerciseRow(it, viewModel::showDetails) }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    pluralStringResource(R.plurals.exercise_count, count, count),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 14.dp),
                )
                if (state.filter.active) {
                    TextButton(onClick = viewModel::clearFilters) { Text(stringResource(R.string.clear_filters)) }
                }
            }
        }
        state.sections.forEach { section ->
            val prefix = section.group?.key ?: "all"
            if (state.sections.size > 1) {
                item(key = "header-$prefix") {
                    SectionHeader(section.group?.name ?: stringResource(R.string.cardio))
                }
            }
            items(section.exercises, key = { "$prefix-${it.id}" }) { ExerciseRow(it, viewModel::showDetails) }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun ExerciseRow(exercise: CatalogExercise, onClick: (CatalogExercise) -> Unit) {
    val subtitle = if (exercise.isCardio) {
        stringResource(R.string.cardio)
    } else {
        listOfNotNull(
            exercise.muscles.firstOrNull { it.primary }?.label,
            exercise.functions.firstOrNull { it.primary }?.name,
        ).joinToString(" · ")
    }
    Column(Modifier.clickable { onClick(exercise) }) {
        ListItem(
            headlineContent = { Text(exercise.name) },
            supportingContent = { Text(subtitle) },
            trailingContent = {
                IconButton(onClick = { onClick(exercise) }) {
                    Icon(
                        painterResource(R.drawable.ic_info),
                        stringResource(R.string.exercise_info, exercise.name),
                    )
                }
            },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
