package pl.hedrzak.awarefit.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import java.time.YearMonth
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.ui.account.AccountActions
import pl.hedrzak.awarefit.ui.account.AccountSheet
import pl.hedrzak.awarefit.ui.account.AccountViewModel
import pl.hedrzak.awarefit.ui.account.GuestDataScreen
import pl.hedrzak.awarefit.ui.account.LogOutDialog
import pl.hedrzak.awarefit.ui.account.LoginScreen
import pl.hedrzak.awarefit.ui.account.ProfileEditScreen
import pl.hedrzak.awarefit.ui.account.ProfileScreen
import pl.hedrzak.awarefit.ui.account.RegisterScreen
import pl.hedrzak.awarefit.ui.account.SignedIn
import pl.hedrzak.awarefit.ui.account.rememberGuestEntry
import pl.hedrzak.awarefit.ui.component.AwareScaffold
import pl.hedrzak.awarefit.ui.component.AwareTopBar
import pl.hedrzak.awarefit.ui.component.SaveErrorEffect
import pl.hedrzak.awarefit.ui.component.SavedMessageEffect
import pl.hedrzak.awarefit.ui.component.UserAvatar
import pl.hedrzak.awarefit.ui.component.userName
import pl.hedrzak.awarefit.ui.exercise.ExerciseEditScreen
import pl.hedrzak.awarefit.ui.exercise.ExerciseInfoHost
import pl.hedrzak.awarefit.ui.exercise.ExercisesScreen
import pl.hedrzak.awarefit.ui.exercise.SimilarExercisesScreen
import pl.hedrzak.awarefit.ui.history.HistoryScreen
import pl.hedrzak.awarefit.ui.measurement.MeasurementEditScreen
import pl.hedrzak.awarefit.ui.measurement.MeasurementHistoryScreen
import pl.hedrzak.awarefit.ui.notification.NotificationBell
import pl.hedrzak.awarefit.ui.notification.NotificationsScreen
import pl.hedrzak.awarefit.ui.plan.PlanEditScreen
import pl.hedrzak.awarefit.ui.plan.PlanEditViewModel
import pl.hedrzak.awarefit.ui.plan.SystemEditScreen
import pl.hedrzak.awarefit.ui.plan.SystemScreen
import pl.hedrzak.awarefit.ui.progress.MonthSummaryScreen
import pl.hedrzak.awarefit.ui.progress.ProgressScreen
import pl.hedrzak.awarefit.ui.progress.RecordsScreen
import pl.hedrzak.awarefit.ui.progress.ShareScreen
import pl.hedrzak.awarefit.ui.session.SessionScreen
import pl.hedrzak.awarefit.ui.session.SessionViewModel
import pl.hedrzak.awarefit.ui.session.SummaryScreen
import pl.hedrzak.awarefit.ui.session.SummaryViewModel
import pl.hedrzak.awarefit.ui.settings.AboutScreen
import pl.hedrzak.awarefit.ui.settings.PrivacyScreen
import pl.hedrzak.awarefit.ui.settings.SettingsScreen
import pl.hedrzak.awarefit.ui.settings.SourcesScreen
import pl.hedrzak.awarefit.ui.start.StartScreen
import pl.hedrzak.awarefit.ui.start.StartTopBar
import pl.hedrzak.awarefit.ui.start.StartViewModel
import pl.hedrzak.awarefit.ui.start.WelcomeActions
import pl.hedrzak.awarefit.ui.start.WelcomeScreen
import pl.hedrzak.awarefit.ui.theme.AwareColors
import pl.hedrzak.awarefit.ui.training.TrainingScreen
import pl.hedrzak.awarefit.ui.workout.SetsEditScreen
import pl.hedrzak.awarefit.ui.workout.WorkoutEditActions
import pl.hedrzak.awarefit.ui.workout.WorkoutEditScreen
import pl.hedrzak.awarefit.ui.workout.WorkoutEditViewModel

// Wyniki przekazywane do poprzedniego ekranu.
private const val PICKED_EXERCISES = "pickedExercises"
private const val PICKED_REPLACEMENT = "pickedReplacement"
private const val PICKED_FOR_CHART = "pickedForChart"
private const val WORKOUT_SAVED = "workoutSaved"
private const val EDITED_TITLE = "editedTitle"
private const val MEASUREMENT_SAVED = "measurementSaved"
private const val SAVED_EXERCISE = "savedExercise"
private const val OPENED_WORKOUT = "openedWorkout"
private const val OPENED_CALENDAR = "openedCalendar"

/** [isSignedIn] liczy się tylko przy starcie; potem o ekranie decyduje nawigacja. */
@Composable
fun AwareFitNavHost(isSignedIn: Boolean) {
    val startsInApp = rememberSaveable { isSignedIn }
    val navController = rememberNavController()
    ExerciseInfoHost { Screens(navController, startsInApp) }
}

/** Po zmianie użytkownika zamyka wszystkie ekrany, żeby nie został na nich stan poprzedniego. */
private fun NavController.startOver(route: Any) = navigate(route) {
    popUpTo(graph.id) { inclusive = true }
    launchSingleTop = true
}

private fun NavController.onSignedIn(result: SignedIn) = startOver(if (result.hasGuestData) GuestDataRoute else MainRoute)

private fun NavController.openAddExercise(workoutId: Long) =
    navigate(ExercisesRoute(ExerciseTarget.WORKOUT, workoutId = workoutId)) { launchSingleTop = true }

private fun NavController.openSets(workoutId: Long, workoutExerciseId: Long) =
    navigate(SetsEditRoute(workoutId, workoutExerciseId)) { launchSingleTop = true }

/** Bez [workoutId] wybrany zamiennik wraca na poprzedni ekran, a z nim prowadzi do wpisania serii. */
private fun NavController.openSwap(exercise: WorkoutExercise, isSimilar: Boolean, workoutId: Long = NEW_ID) {
    val workoutExerciseId = if (workoutId == NEW_ID) NEW_ID else exercise.id
    if (isSimilar) {
        navigate(SimilarRoute(exercise.exerciseId, exercise.name, workoutId, workoutExerciseId)) { launchSingleTop = true }
    } else {
        openAllReplacements(exercise.exerciseId, exercise.name, workoutId, workoutExerciseId)
    }
}

private fun NavController.openAllReplacements(
    exerciseId: Long,
    name: String,
    workoutId: Long,
    workoutExerciseId: Long,
    options: NavOptionsBuilder.() -> Unit = {},
) = navigate(
    ExercisesRoute(ExerciseTarget.SWAP, name, exerciseId, workoutId = workoutId, workoutExerciseId = workoutExerciseId),
) {
    launchSingleTop = true
    options()
}

/** Zamyka ekran wyboru [T] i oddaje zamiennik tam, gdzie go potrzeba. */
private inline fun <reified T : Any> NavController.onReplacementPicked(
    exerciseId: Long,
    workoutId: Long,
    workoutExerciseId: Long,
) {
    if (workoutId == NEW_ID) {
        previousBackStackEntry?.savedStateHandle?.set(PICKED_REPLACEMENT, exerciseId)
        popBackStack<T>(inclusive = true)
    } else {
        navigate(SetsEditRoute(workoutId, workoutExerciseId, exerciseId)) {
            popUpTo<T> { inclusive = true }
            launchSingleTop = true
        }
    }
}

private fun NavController.openAddMeasurement() = navigate(MeasurementEditRoute) { launchSingleTop = true }

private fun NavController.openMeasurements() = navigate(MeasurementsRoute) { launchSingleTop = true }

/** Po wylogowaniu i po usunięciu konta. */
private fun NavController.onAccountLeft() = startOver(WelcomeRoute)

@Composable
private fun Screens(navController: NavHostController, startsInApp: Boolean) {
    val transitions = screenTransitions()
    NavHost(
        navController,
        startDestination = if (startsInApp) MainRoute else WelcomeRoute,
        enterTransition = { transitions.enter },
        exitTransition = { transitions.exit },
        popEnterTransition = { transitions.popEnter },
        popExitTransition = { transitions.popExit },
    ) {
        composable<WelcomeRoute> {
            val snackbar = remember { SnackbarHostState() }
            val onGuestClick = rememberGuestEntry(snackbar) { navController.startOver(MainRoute) }
            Box {
                WelcomeScreen(
                    WelcomeActions(
                        onLoginClick = { navController.navigate(LoginRoute) { launchSingleTop = true } },
                        onRegisterClick = { navController.navigate(RegisterRoute) { launchSingleTop = true } },
                        onGuestClick = onGuestClick,
                    ),
                )
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
            }
        }
        composable<LoginRoute> {
            val snackbar = remember { SnackbarHostState() }
            LoginScreen(
                onBack = { navController.popBackStack<LoginRoute>(inclusive = true) },
                onSignedIn = navController::onSignedIn,
                // Logowanie i rejestracja zastępują się nawzajem, więc „wstecz” z obu prowadzi w to samo miejsce.
                onRegisterClick = {
                    navController.navigate(RegisterRoute) {
                        popUpTo<LoginRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onGuestClick = rememberGuestEntry(snackbar) { navController.startOver(MainRoute) },
                snackbar = snackbar,
            )
        }
        composable<RegisterRoute> {
            RegisterScreen(
                onBack = { navController.popBackStack<RegisterRoute>(inclusive = true) },
                onSignedIn = navController::onSignedIn,
                onLoginClick = {
                    navController.navigate(LoginRoute) {
                        popUpTo<RegisterRoute> { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable<GuestDataRoute> {
            // Po zalogowaniu to jedyny ekran, a z panelu „Konto” leży na zakładkach.
            val isAfterSignIn = remember { navController.previousBackStackEntry == null }
            GuestDataScreen(
                onDone = {
                    if (isAfterSignIn) {
                        navController.startOver(MainRoute)
                    } else {
                        navController.popBackStack<GuestDataRoute>(inclusive = true)
                    }
                },
                asksBeforeLeaving = isAfterSignIn,
            )
        }
        composable<ProfileRoute> { entry ->
            val isMeasurementSaved by entry.savedStateHandle.getStateFlow(MEASUREMENT_SAVED, false)
                .collectAsStateWithLifecycle()
            ProfileScreen(
                onBack = { navController.popBackStack<ProfileRoute>(inclusive = true) },
                onEditClick = { navController.navigate(ProfileEditRoute) { launchSingleTop = true } },
                onLoginClick = { navController.navigate(LoginRoute) { launchSingleTop = true } },
                onRegisterClick = { navController.navigate(RegisterRoute) { launchSingleTop = true } },
                onAccountLeft = navController::onAccountLeft,
                onAddMeasurementClick = navController::openAddMeasurement,
                onMeasurementsClick = navController::openMeasurements,
                isMeasurementSaved = isMeasurementSaved,
                onMeasurementSavedShown = { entry.savedStateHandle[MEASUREMENT_SAVED] = false },
            )
        }
        composable<ProfileEditRoute> {
            ProfileEditScreen(onBack = { navController.popBackStack<ProfileEditRoute>(inclusive = true) })
        }
        composable<MainRoute> { entry ->
            val isWorkoutSaved by entry.savedStateHandle.getStateFlow(WORKOUT_SAVED, false).collectAsStateWithLifecycle()
            val isMeasurementSaved by entry.savedStateHandle.getStateFlow(MEASUREMENT_SAVED, false)
                .collectAsStateWithLifecycle()
            val pickedForChart by entry.savedStateHandle.getStateFlow<Long?>(PICKED_FOR_CHART, null)
                .collectAsStateWithLifecycle()
            val openedWorkoutId by entry.savedStateHandle.getStateFlow<Long?>(OPENED_WORKOUT, null)
                .collectAsStateWithLifecycle()
            val isCalendarOpened by entry.savedStateHandle.getStateFlow(OPENED_CALENDAR, false)
                .collectAsStateWithLifecycle()
            MainTabs(
                onNotificationsClick = { navController.navigate(NotificationsRoute) { launchSingleTop = true } },
                openedWorkoutId = openedWorkoutId,
                isCalendarOpened = isCalendarOpened,
                onNotificationOpened = {
                    entry.savedStateHandle[OPENED_WORKOUT] = null
                    entry.savedStateHandle[OPENED_CALENDAR] = false
                },
                pickedForChart = pickedForChart,
                onPickedForChartShown = { entry.savedStateHandle[PICKED_FOR_CHART] = null },
                onPickForChartClick = {
                    navController.navigate(ExercisesRoute(ExerciseTarget.PROGRESS)) { launchSingleTop = true }
                },
                isWorkoutSaved = isWorkoutSaved,
                onWorkoutSavedShown = { entry.savedStateHandle[WORKOUT_SAVED] = false },
                isMeasurementSaved = isMeasurementSaved,
                onMeasurementSavedShown = { entry.savedStateHandle[MEASUREMENT_SAVED] = false },
                onAddMeasurementClick = navController::openAddMeasurement,
                onExercisesClick = { navController.navigate(ExercisesRoute()) { launchSingleTop = true } },
                onOpenSession = { navController.navigate(SessionRoute) { launchSingleTop = true } },
                onSystemClick = { navController.navigate(SystemRoute(it)) { launchSingleTop = true } },
                onNewSystemClick = { navController.navigate(SystemEditRoute()) { launchSingleTop = true } },
                onPlanClick = { navController.navigate(PlanEditRoute(it)) { launchSingleTop = true } },
                onNewPlanClick = { systemId ->
                    navController.navigate(PlanEditRoute(systemId = systemId ?: NEW_ID)) { launchSingleTop = true }
                },
                onRecordsClick = { navController.navigate(RecordsRoute) { launchSingleTop = true } },
                onShareClick = { navController.navigate(ShareRoute) { launchSingleTop = true } },
                onMonthClick = { navController.navigate(MonthSummaryRoute(it.toString())) { launchSingleTop = true } },
                accountActions = AccountActions(
                    onProfileClick = { navController.navigate(ProfileRoute) { launchSingleTop = true } },
                    onLoginClick = { navController.navigate(LoginRoute) { launchSingleTop = true } },
                    onRegisterClick = { navController.navigate(RegisterRoute) { launchSingleTop = true } },
                    onGuestDataClick = { navController.navigate(GuestDataRoute) { launchSingleTop = true } },
                    onMeasurementsClick = navController::openMeasurements,
                    onSettingsClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                ),
                onAccountLeft = navController::onAccountLeft,
                workoutEditActions = WorkoutEditActions(
                    onEdit = { navController.navigate(WorkoutEditRoute(it)) { launchSingleTop = true } },
                    onAddExercise = navController::openAddExercise,
                    onEditSets = navController::openSets,
                    onSwap = { workoutId, exercise, isSimilar -> navController.openSwap(exercise, isSimilar, workoutId) },
                ),
            )
        }
        composable<SessionRoute> { entry ->
            val viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory)
            val picked by entry.savedStateHandle.getStateFlow(PICKED_EXERCISES, LongArray(0)).collectAsStateWithLifecycle()
            LaunchedEffect(picked) {
                if (picked.isNotEmpty()) {
                    entry.savedStateHandle[PICKED_EXERCISES] = LongArray(0)
                    viewModel.onExercisesPicked(picked.toList())
                }
            }
            val replacement by entry.savedStateHandle.getStateFlow<Long?>(PICKED_REPLACEMENT, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(replacement) {
                replacement?.let {
                    entry.savedStateHandle[PICKED_REPLACEMENT] = null
                    viewModel.onReplacementPicked(it)
                }
            }
            SessionScreen(
                onClose = { navController.popBackStack<SessionRoute>(inclusive = true) },
                onAddExerciseClick = {
                    navController.navigate(ExercisesRoute(ExerciseTarget.SESSION)) { launchSingleTop = true }
                },
                onSwapExerciseClick = navController::openSwap,
                onFinish = { navController.navigate(SummaryRoute(it)) { launchSingleTop = true } },
                viewModel = viewModel,
            )
        }
        composable<SummaryRoute> { entry ->
            val viewModel: SummaryViewModel = viewModel(factory = SummaryViewModel.Factory)
            val editedTitle by entry.savedStateHandle.getStateFlow<String?>(EDITED_TITLE, null).collectAsStateWithLifecycle()
            LaunchedEffect(editedTitle) {
                editedTitle?.let(viewModel::onTitleEdited)
                entry.savedStateHandle[EDITED_TITLE] = null
            }
            SummaryScreen(
                onBack = { navController.popBackStack<SummaryRoute>(inclusive = true) },
                onSaved = {
                    navController.getBackStackEntry<MainRoute>().savedStateHandle[WORKOUT_SAVED] = true
                    navController.popBackStack<MainRoute>(inclusive = false)
                },
                onEditClick = { workoutId, durationSeconds ->
                    navController.navigate(WorkoutEditRoute(workoutId, durationSeconds)) { launchSingleTop = true }
                },
                onAddExerciseClick = navController::openAddExercise,
                onEditSetsClick = navController::openSets,
                onSwapClick = { workoutId, exercise, isSimilar -> navController.openSwap(exercise, isSimilar, workoutId) },
                viewModel = viewModel,
            )
        }
        composable<WorkoutEditRoute> { entry ->
            val viewModel: WorkoutEditViewModel = viewModel(factory = WorkoutEditViewModel.Factory)
            val picked by entry.savedStateHandle.getStateFlow(PICKED_EXERCISES, LongArray(0)).collectAsStateWithLifecycle()
            LaunchedEffect(picked) {
                if (picked.isNotEmpty()) {
                    entry.savedStateHandle[PICKED_EXERCISES] = LongArray(0)
                    viewModel.onExercisesPicked(picked.toList())
                }
            }
            val replacement by entry.savedStateHandle.getStateFlow<Long?>(PICKED_REPLACEMENT, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(replacement) {
                replacement?.let {
                    entry.savedStateHandle[PICKED_REPLACEMENT] = null
                    viewModel.onReplacementPicked(it)
                }
            }
            WorkoutEditScreen(
                onBack = { navController.popBackStack<WorkoutEditRoute>(inclusive = true) },
                onSaved = { title ->
                    // Historia czyta nazwę z bazy, a podsumowanie trzyma własną.
                    val previous = navController.previousBackStackEntry
                    if (previous?.destination?.hasRoute<SummaryRoute>() == true) previous.savedStateHandle[EDITED_TITLE] = title
                    navController.popBackStack<WorkoutEditRoute>(inclusive = true)
                },
                // Jak w trwającym treningu: wybór kilku ćwiczeń naraz wraca na ten ekran.
                onAddExerciseClick = {
                    navController.navigate(ExercisesRoute(ExerciseTarget.SESSION)) { launchSingleTop = true }
                },
                onSwapExerciseClick = navController::openSwap,
                viewModel = viewModel,
            )
        }
        composable<SetsEditRoute> {
            SetsEditScreen(onClose = { navController.popBackStack<SetsEditRoute>(inclusive = true) })
        }
        composable<SimilarRoute> { entry ->
            val route = entry.toRoute<SimilarRoute>()
            SimilarExercisesScreen(
                exerciseId = route.exerciseId,
                replacedName = route.replacedName,
                onBack = { navController.popBackStack<SimilarRoute>(inclusive = true) },
                onPicked = {
                    navController.onReplacementPicked<SimilarRoute>(it, route.workoutId, route.workoutExerciseId)
                },
                // Pełna lista zastępuje podobne, więc wybór z niej trafia w to samo miejsce.
                onShowAllClick = {
                    navController.openAllReplacements(
                        route.exerciseId,
                        route.replacedName,
                        route.workoutId,
                        route.workoutExerciseId,
                    ) {
                        popUpTo<SimilarRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<ExercisesRoute> { entry ->
            val route = entry.toRoute<ExercisesRoute>()
            val savedExerciseId by entry.savedStateHandle.getStateFlow<Long?>(SAVED_EXERCISE, null)
                .collectAsStateWithLifecycle()
            ExercisesScreen(
                onPicked = when (route.target) {
                    ExerciseTarget.DICTIONARY -> null
                    // Ćwiczenie trafi do treningu dopiero razem z wpisanymi seriami.
                    ExerciseTarget.WORKOUT -> { ids ->
                        navController.navigate(SetsEditRoute(route.workoutId, exerciseId = ids.first())) {
                            popUpTo<ExercisesRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    ExerciseTarget.SWAP -> { ids ->
                        navController.onReplacementPicked<ExercisesRoute>(ids.first(), route.workoutId, route.workoutExerciseId)
                    }
                    else -> { ids ->
                        navController.previousBackStackEntry?.savedStateHandle?.let {
                            when (route.target) {
                                ExerciseTarget.PROGRESS -> it[PICKED_FOR_CHART] = ids.first()
                                else -> it[PICKED_EXERCISES] = ids.toLongArray()
                            }
                        }
                        navController.popBackStack<ExercisesRoute>(inclusive = true)
                    }
                },
                replacedName = route.replacedName,
                target = route.target,
                onBack = { navController.popBackStack<ExercisesRoute>(inclusive = true) },
                onCreateClick = { name -> navController.navigate(ExerciseEditRoute(name = name)) { launchSingleTop = true } },
                onEditClick = { navController.navigate(ExerciseEditRoute(it)) { launchSingleTop = true } },
                savedExerciseId = savedExerciseId,
                onSavedExerciseShown = { entry.savedStateHandle[SAVED_EXERCISE] = null },
            )
        }
        composable<ExerciseEditRoute> {
            ExerciseEditScreen(
                onBack = { navController.popBackStack<ExerciseEditRoute>(inclusive = true) },
                onSaved = { exerciseId ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(SAVED_EXERCISE, exerciseId)
                    navController.popBackStack<ExerciseEditRoute>(inclusive = true)
                },
            )
        }
        composable<SystemRoute> { entry ->
            val systemId = entry.toRoute<SystemRoute>().systemId
            SystemScreen(
                onBack = { navController.popBackStack<SystemRoute>(inclusive = true) },
                onEditClick = { navController.navigate(SystemEditRoute(systemId)) { launchSingleTop = true } },
                onAddPlanClick = {
                    navController.navigate(PlanEditRoute(systemId = systemId)) { launchSingleTop = true }
                },
                onPlanClick = { navController.navigate(PlanEditRoute(it)) { launchSingleTop = true } },
            )
        }
        composable<SystemEditRoute> {
            SystemEditScreen(
                onBack = { navController.popBackStack<SystemEditRoute>(inclusive = true) },
                onSaved = { systemId, isNew ->
                    navController.popBackStack<SystemEditRoute>(inclusive = true)
                    if (isNew) navController.navigate(SystemRoute(systemId)) { launchSingleTop = true }
                },
            )
        }
        composable<PlanEditRoute> { entry ->
            val viewModel: PlanEditViewModel = viewModel(factory = PlanEditViewModel.Factory)
            val picked by entry.savedStateHandle.getStateFlow(PICKED_EXERCISES, LongArray(0)).collectAsStateWithLifecycle()
            LaunchedEffect(picked) {
                if (picked.isNotEmpty()) {
                    entry.savedStateHandle[PICKED_EXERCISES] = LongArray(0)
                    viewModel.onExercisesPicked(picked.toList())
                }
            }
            PlanEditScreen(
                onClose = { navController.popBackStack<PlanEditRoute>(inclusive = true) },
                onAddExerciseClick = { missing ->
                    val route = ExercisesRoute(
                        ExerciseTarget.PLAN,
                        groupId = missing?.groupId ?: NEW_ID,
                        functionId = missing?.id ?: NEW_ID,
                    )
                    navController.navigate(route) { launchSingleTop = true }
                },
                viewModel = viewModel,
            )
        }
        composable<RecordsRoute> {
            RecordsScreen(onBack = { navController.popBackStack<RecordsRoute>(inclusive = true) })
        }
        composable<ShareRoute> {
            ShareScreen(onBack = { navController.popBackStack<ShareRoute>(inclusive = true) })
        }
        composable<MonthSummaryRoute> {
            MonthSummaryScreen(onBack = { navController.popBackStack<MonthSummaryRoute>(inclusive = true) })
        }
        composable<MeasurementsRoute> { entry ->
            val isMeasurementSaved by entry.savedStateHandle.getStateFlow(MEASUREMENT_SAVED, false)
                .collectAsStateWithLifecycle()
            MeasurementHistoryScreen(
                onBack = { navController.popBackStack<MeasurementsRoute>(inclusive = true) },
                onAddClick = navController::openAddMeasurement,
                isMeasurementSaved = isMeasurementSaved,
                onSavedShown = { entry.savedStateHandle[MEASUREMENT_SAVED] = false },
            )
        }
        composable<MeasurementEditRoute> {
            MeasurementEditScreen(
                onBack = { navController.popBackStack<MeasurementEditRoute>(inclusive = true) },
                onSaved = {
                    navController.previousBackStackEntry?.savedStateHandle?.set(MEASUREMENT_SAVED, true)
                    navController.popBackStack<MeasurementEditRoute>(inclusive = true)
                },
            )
        }
        composable<NotificationsRoute> {
            NotificationsScreen(
                onBack = { navController.popBackStack<NotificationsRoute>(inclusive = true) },
                // Podgląd treningu i kalendarz są w zakładkach, więc pozycja tylko mówi im, co pokazać.
                onWorkoutClick = {
                    navController.previousBackStackEntry?.savedStateHandle?.set(OPENED_WORKOUT, it)
                    navController.popBackStack<NotificationsRoute>(inclusive = true)
                },
                onCalendarClick = {
                    navController.previousBackStackEntry?.savedStateHandle?.set(OPENED_CALENDAR, true)
                    navController.popBackStack<NotificationsRoute>(inclusive = true)
                },
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onBack = { navController.popBackStack<SettingsRoute>(inclusive = true) },
                onAboutClick = { navController.navigate(AboutRoute) { launchSingleTop = true } },
            )
        }
        composable<AboutRoute> {
            AboutScreen(
                onBack = { navController.popBackStack<AboutRoute>(inclusive = true) },
                onPrivacyClick = { navController.navigate(PrivacyRoute) { launchSingleTop = true } },
                onSourcesClick = { navController.navigate(SourcesRoute) { launchSingleTop = true } },
            )
        }
        composable<PrivacyRoute> {
            PrivacyScreen(onBack = { navController.popBackStack<PrivacyRoute>(inclusive = true) })
        }
        composable<SourcesRoute> {
            SourcesScreen(onBack = { navController.popBackStack<SourcesRoute>(inclusive = true) })
        }
    }
}

@Composable
private fun MainTabs(
    onNotificationsClick: () -> Unit,
    /** Trening i kalendarz wybrane na liście powiadomień. */
    openedWorkoutId: Long?,
    isCalendarOpened: Boolean,
    onNotificationOpened: () -> Unit,
    pickedForChart: Long?,
    onPickedForChartShown: () -> Unit,
    onPickForChartClick: () -> Unit,
    isWorkoutSaved: Boolean,
    onWorkoutSavedShown: () -> Unit,
    isMeasurementSaved: Boolean,
    onMeasurementSavedShown: () -> Unit,
    onAddMeasurementClick: () -> Unit,
    onExercisesClick: () -> Unit,
    onOpenSession: () -> Unit,
    onSystemClick: (Long) -> Unit,
    onNewSystemClick: () -> Unit,
    onPlanClick: (Long) -> Unit,
    onNewPlanClick: (systemId: Long?) -> Unit,
    onRecordsClick: () -> Unit,
    onShareClick: () -> Unit,
    onMonthClick: (YearMonth) -> Unit,
    accountActions: AccountActions,
    onAccountLeft: () -> Unit,
    workoutEditActions: WorkoutEditActions,
) {
    val snackbar = remember { SnackbarHostState() }
    var focusedWorkoutId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isCalendarRequested by rememberSaveable { mutableStateOf(false) }
    SavedMessageEffect(isWorkoutSaved, stringResource(R.string.workout_saved), snackbar, onWorkoutSavedShown)
    SavedMessageEffect(isMeasurementSaved, stringResource(R.string.measurement_saved), snackbar, onMeasurementSavedShown)
    val tabController = rememberNavController()
    val entry by tabController.currentBackStackEntryAsState()
    val current = entry?.destination.toTab()
    val banner: SessionBannerViewModel = viewModel(factory = SessionBannerViewModel.Factory)
    val bannerState by banner.uiState.collectAsStateWithLifecycle()
    SaveErrorEffect(bannerState.hasSaveError, snackbar, banner::onSaveRetry, banner::onSaveErrorDismiss)

    // Tutaj, a nie w zakładce, bo powitanie jest w górnym pasku.
    val start: StartViewModel = viewModel(factory = StartViewModel.Factory)

    val account: AccountViewModel = viewModel(factory = AccountViewModel.Factory)
    val accountState by account.uiState.collectAsStateWithLifecycle()
    var isAccountOpen by rememberSaveable { mutableStateOf(false) }
    var isLogOutOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(accountState.hasLeft) { if (accountState.hasLeft) onAccountLeft() }
    SaveErrorEffect(accountState.hasSaveError, snackbar, account::onLogOut, account::onSaveErrorDismiss)
    accountState.user?.takeIf { isAccountOpen }?.let {
        val totals by account.totals.collectAsStateWithLifecycle()
        val hasGuestData by account.hasGuestData.collectAsStateWithLifecycle()
        AccountSheet(it, totals, hasGuestData, accountActions, onExercisesClick, { isLogOutOpen = true }) { isAccountOpen = false }
    }
    if (isLogOutOpen) {
        LogOutDialog(
            accountState.hasActiveSession,
            onConfirm = {
                isLogOutOpen = false
                account.onLogOut()
            },
            onDismiss = { isLogOutOpen = false },
        )
    }

    // Osobno dla każdej zakładki, bo przy zmianie przez chwilę widać dwie naraz.
    var scrolledTabs by rememberSaveable { mutableStateOf(emptySet<MainTab>()) }
    fun onScrolledChange(tab: MainTab): (Boolean) -> Unit = { isScrolled ->
        scrolledTabs = if (isScrolled) scrolledTabs + tab else scrolledTabs - tab
    }

    // Tablet i telefon w poziomie: menu z boku nie rozciąga się i nie zabiera treści wysokości.
    val hasRail = LocalWindowInfo.current.containerDpSize.width >= RAIL_MIN_WIDTH
    val railInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Row {
        if (hasRail) MainRail(current, railInsets, onTabClick = tabController::switchTo)
        AwareScaffold(
            modifier = if (hasRail) Modifier.weight(1f).consumeWindowInsets(railInsets.only(WindowInsetsSides.Start)) else Modifier,
            topBar = {
                // Avatar i dzwonek stoją w każdej zakładce w tym samym miejscu, zmienia się tylko tekst.
                val avatar = @Composable {
                    // Równo z krawędzią kart i 12 dp od tytułu; zanim się wczyta, miejsce już na niego czeka.
                    Box(Modifier.padding(start = 8.dp, end = 4.dp).size(48.dp)) {
                        accountState.user?.let { AccountButton(it) { isAccountOpen = true } }
                    }
                }
                val bell: @Composable RowScope.() -> Unit = { NotificationBell(onNotificationsClick) }
                val isSolid = current in scrolledTabs
                if (current == MainTab.START) {
                    StartTopBar(start, isSolid, avatar, bell)
                } else {
                    AwareTopBar(
                        stringResource(current.label),
                        isTab = true,
                        isSolid = isSolid,
                        navigationIcon = avatar,
                        actions = bell,
                    )
                }
            },
            bottomBar = {
                // Bez dolnego menu miejsce na pasek systemu trzeba zostawić samemu.
                Column(if (hasRail) Modifier.navigationBarsPadding() else Modifier) {
                    // Na Starcie to samo pokazuje karta „Trwa trening”.
                    bannerState.session?.takeIf { current != MainTab.START }?.let { SessionBanner(it, banner, onOpenSession) }
                    if (!hasRail) MainBar(current, onTabClick = tabController::switchTo)
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            val transitions = tabTransitions()
            NavHost(
                tabController,
                startDestination = StartRoute,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding).fadedBottom(),
                enterTransition = { transitions.enter },
                exitTransition = { transitions.exit },
            ) {
                composable<StartRoute> {
                    val onCalendarClick = {
                        isCalendarRequested = true
                        tabController.switchTo(MainTab.PROGRESS)
                    }
                    StartScreen(
                        onAddMeasurementClick = onAddMeasurementClick,
                        onMeasurementsClick = accountActions.onMeasurementsClick,
                        onPlanClick = onPlanClick,
                        onWorkoutClick = {
                            focusedWorkoutId = it
                            tabController.switchTo(MainTab.HISTORY)
                        },
                        onOpenSession = onOpenSession,
                        onVolumeClick = { tabController.switchTo(MainTab.PROGRESS) },
                        onRecordsClick = onRecordsClick,
                        onCalendarClick = onCalendarClick,
                        onScrolledChange = onScrolledChange(MainTab.START),
                        snackbar = snackbar,
                        viewModel = start,
                        session = banner,
                    )
                }
                composable<TrainingRoute> {
                    TrainingScreen(
                        onOpenSession,
                        onSystemClick,
                        onNewSystemClick,
                        onPlanClick,
                        onNewPlanClick,
                        onScrolledChange(MainTab.TRAINING),
                        snackbar,
                    )
                }
                composable<ProgressRoute> {
                    ProgressScreen(
                        onRecordsClick = onRecordsClick,
                        onBalanceClick = onShareClick,
                        onMonthClick = onMonthClick,
                        onStartClick = { tabController.switchTo(MainTab.TRAINING) },
                        onHistoryClick = {
                            focusedWorkoutId = it
                            tabController.switchTo(MainTab.HISTORY)
                        },
                        onPickExerciseClick = onPickForChartClick,
                        onMeasurementsClick = accountActions.onMeasurementsClick,
                        onAddMeasurementClick = onAddMeasurementClick,
                        pickedExerciseId = pickedForChart,
                        onPickedExerciseShown = onPickedForChartShown,
                        shouldShowCalendar = isCalendarRequested,
                        onCalendarShown = { isCalendarRequested = false },
                        onScrolledChange = onScrolledChange(MainTab.PROGRESS),
                    )
                }
                composable<HistoryRoute> {
                    HistoryScreen(
                        onStartClick = { tabController.switchTo(MainTab.TRAINING) },
                        snackbar = snackbar,
                        editActions = workoutEditActions,
                        onScrolledChange = onScrolledChange(MainTab.HISTORY),
                        focusedWorkoutId = focusedWorkoutId,
                        onFocused = { focusedWorkoutId = null },
                    )
                }
            }
            // Za NavHost, bo wcześniej zakładki nie mają jeszcze tras.
            LaunchedEffect(openedWorkoutId, isCalendarOpened) {
                if (openedWorkoutId != null) {
                    focusedWorkoutId = openedWorkoutId
                    tabController.switchTo(MainTab.HISTORY)
                } else if (isCalendarOpened) {
                    isCalendarRequested = true
                    tabController.switchTo(MainTab.PROGRESS)
                } else {
                    return@LaunchedEffect
                }
                onNotificationOpened()
            }
        }
    }
}

/** Avatar w pasku; bez obrazka nie byłoby widać, na czyim koncie zapisują się dane. */
@Composable
private fun AccountButton(user: User, onClick: () -> Unit) {
    val description = stringResource(R.string.account_open, userName(user))
    IconButton(onClick, Modifier.semantics { contentDescription = description }) {
        UserAvatar(user, 44.dp, MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun MainBar(current: MainTab, onTabClick: (MainTab) -> Unit) {
    // Bez własnego koloru i linii: pasek leży na tle aplikacji, a treść nad nim zanika.
    ShortNavigationBar(containerColor = Color.Transparent) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == current
            ShortNavigationBarItem(
                selected = isSelected,
                onClick = { onTabClick(tab) },
                icon = { Icon(painterResource(if (isSelected) tab.selectedIcon else tab.icon), null) },
                label = { TabLabel(stringResource(tab.label), isSelected) },
                colors = tabColors(ShortNavigationBarItemDefaults.colors()),
            )
        }
    }
}

/** Tyle co dolny margines treści, więc na końcu listy nic nie jest przygaszone. */
private val FADE_HEIGHT = 16.dp

/** Dolny brzeg treści przechodzi w tło zamiast uciąć się nad menu. */
private fun Modifier.fadedBottom(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val fade = Brush.verticalGradient(
            listOf(Color.Black, Color.Transparent),
            startY = size.height - FADE_HEIGHT.toPx(),
            endY = size.height,
        )
        drawRect(fade, blendMode = BlendMode.DstIn)
    }

/** Od tej szerokości Material 3 zaleca menu z boku zamiast na dole. */
private val RAIL_MIN_WIDTH = 600.dp

@Composable
private fun MainRail(current: MainTab, insets: WindowInsets, onTabClick: (MainTab) -> Unit) {
    WideNavigationRail(
        colors = WideNavigationRailDefaults.colors(containerColor = AwareColors.surfaceBar),
        windowInsets = insets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
        arrangement = Arrangement.Center,
    ) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == current
            WideNavigationRailItem(
                selected = isSelected,
                onClick = { onTabClick(tab) },
                icon = { Icon(painterResource(if (isSelected) tab.selectedIcon else tab.icon), null) },
                label = { TabLabel(stringResource(tab.label), isSelected) },
                railExpanded = false,
                colors = tabColors(WideNavigationRailItemDefaults.colors()),
            )
        }
    }
    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Wskaźnik w kolorze przewodnim, a napis pod nim w jaśniejszym primary; oba menu mają ikonę nad napisem. */
@Composable
private fun tabColors(default: NavigationItemColors) = default.copy(
    selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.primary,
)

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

private fun NavDestination?.toTab(): MainTab =
    MainTab.entries.find { tab -> this?.hasRoute(tab.route::class) == true } ?: MainTab.START

/** Zakładki pamiętają swój stan, a „wstecz” z każdej wraca do Startu. */
private fun NavController.switchTo(tab: MainTab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
