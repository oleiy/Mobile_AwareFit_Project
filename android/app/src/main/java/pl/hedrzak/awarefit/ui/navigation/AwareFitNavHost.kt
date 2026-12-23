package pl.hedrzak.awarefit.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.EmptyState
import pl.hedrzak.awarefit.ui.exercise.ExercisesScreen
import pl.hedrzak.awarefit.ui.settings.SourcesScreen
import pl.hedrzak.awarefit.ui.start.StartScreen
import pl.hedrzak.awarefit.ui.theme.AwareColors

@Composable
fun AwareFitNavHost() {
    val navController = rememberNavController()
    NavHost(navController, startDestination = MainRoute) {
        composable<MainRoute> {
            MainTabs(onExercisesClick = { navController.navigate(ExercisesRoute) { launchSingleTop = true } })
        }
        composable<ExercisesRoute> {
            ExercisesScreen(
                onBack = { navController.popBackStack<ExercisesRoute>(inclusive = true) },
                onSourcesClick = { navController.navigate(SourcesRoute) { launchSingleTop = true } },
            )
        }
        composable<SourcesRoute> {
            SourcesScreen(onBack = { navController.popBackStack<SourcesRoute>(inclusive = true) })
        }
    }
}

@Composable
private fun MainTabs(onExercisesClick: () -> Unit) {
    val tabController = rememberNavController()
    val entry by tabController.currentBackStackEntryAsState()
    val current = entry?.destination.toTab()

    Scaffold(
        topBar = {
            AwareTopBar(
                title = stringResource(if (current == MainTab.START) R.string.app_name else current.label),
                showLogo = true,
            )
        },
        bottomBar = { MainBar(current, onTabClick = tabController::switchTo) },
    ) { padding ->
        NavHost(
            tabController,
            startDestination = StartRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable<StartRoute> { StartScreen(onExercisesClick) }
            composable<TrainingRoute> { ComingSoon(MainTab.TRAINING) }
            composable<ProgressRoute> { ComingSoon(MainTab.PROGRESS) }
            composable<HistoryRoute> { ComingSoon(MainTab.HISTORY) }
        }
    }
}

@Composable
private fun MainBar(current: MainTab, onTabClick: (MainTab) -> Unit) {
    ShortNavigationBar(containerColor = AwareColors.surfaceBar) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == current
            ShortNavigationBarItem(
                selected = isSelected,
                onClick = { onTabClick(tab) },
                icon = { Icon(painterResource(if (isSelected) tab.selectedIcon else tab.icon), null) },
                label = { TabLabel(stringResource(tab.label), isSelected) },
                // Wybrany napis jest jasny i grubszy zamiast niebieskiego (zasady_ui.md, 2.1).
                // Pasek ma ikonę nad napisem, więc liczy się kolor dla tego układu.
                colors = ShortNavigationBarItemDefaults.colors()
                    .copy(selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface),
            )
        }
    }
}

/** Przy dużym tekście na wąskim ekranie etykieta się zmniejsza, zamiast tracić ostatnie litery. */
@Composable
private fun TabLabel(text: String, isSelected: Boolean) {
    val maxSize = LocalTextStyle.current.fontSize
    Text(
        text,
        modifier = Modifier.padding(horizontal = 4.dp),
        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = maxSize * 0.6f, maxFontSize = maxSize),
    )
}

// Tymczasowa treść zakładki; zastąpią ją ekrany z etapów 5, 6 i 9.
@Composable
private fun ComingSoon(tab: MainTab) {
    EmptyState(
        icon = tab.icon,
        title = stringResource(R.string.coming_soon_title),
        body = stringResource(R.string.coming_soon_body),
    )
}

private fun NavDestination?.toTab(): MainTab =
    MainTab.entries.find { tab -> this?.hasRoute(tab.route::class) == true } ?: MainTab.START

/** Zakładki pamiętają swój stan, a „wstecz” z każdej wraca do Startu. */
private fun NavController.switchTo(tab: MainTab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
