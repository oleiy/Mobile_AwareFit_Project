package pl.hedrzak.awarefit.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.dictionary.DictionaryScreen
import pl.hedrzak.awarefit.ui.dictionary.DictionaryViewModel
import pl.hedrzak.awarefit.ui.dictionary.SourcesScreen
import pl.hedrzak.awarefit.ui.theme.AwareColors

enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    START("start", R.string.tab_start, R.drawable.ic_nav_start),
    TRAINING("training", R.string.tab_training, R.drawable.ic_nav_training),
    PROGRESS("progress", R.string.tab_progress, R.drawable.ic_nav_progress),
    HISTORY("history", R.string.tab_history, R.drawable.ic_nav_history),
}

@Composable
fun AwareFitNavigation() {
    val rootController = rememberNavController()
    val dictionary: DictionaryViewModel = viewModel(factory = DictionaryViewModel.Factory)

    NavHost(rootController, startDestination = "tabs") {
        composable("tabs") { Tabs(onOpenDictionary = { rootController.navigate("dictionary") }) }
        composable("dictionary") {
            DictionaryScreen(
                dictionary,
                onBack = { rootController.popBackStack() },
                onSources = { rootController.navigate("sources") },
            )
        }
        composable("sources") { SourcesScreen(dictionary, onBack = { rootController.popBackStack() }) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Tabs(onOpenDictionary: () -> Unit) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = Tab.entries.find { it.route == entry?.destination?.route } ?: Tab.START

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(stringResource(if (current == Tab.START) R.string.app_name else current.label))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AwareColors.surfaceBar),
                )
                Box(Modifier.fillMaxWidth().height(2.dp).background(AwareColors.brandGradient))
            }
        },
        bottomBar = {
            NavigationBar(containerColor = AwareColors.surfaceBar) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == current,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = Tab.START.route, modifier = Modifier.padding(padding)) {
            Tab.entries.forEach { tab ->
                composable(tab.route) {
                    PlaceholderScreen(onOpenDictionary.takeIf { tab == Tab.START })
                }
            }
        }
    }
}

// Treść zakładek powstaje w kolejnych etapach.
@Composable
private fun PlaceholderScreen(onOpenDictionary: (() -> Unit)?) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.in_progress),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            onOpenDictionary?.let { FilledTonalButton(onClick = it) { Text(stringResource(R.string.dictionary)) } }
        }
    }
}
