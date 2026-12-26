package pl.hedrzak.awarefit.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import pl.hedrzak.awarefit.R

/** Powitanie z wyborem konta albo trybu gościa; pierwszy ekran, gdy nikt nie jest zalogowany. */
@Serializable data object WelcomeRoute

@Serializable data object LoginRoute
@Serializable data object RegisterRoute
@Serializable data object GuestDataRoute
@Serializable data object ProfileRoute
@Serializable data object ProfileEditRoute

/** Cztery zakładki z dolnym paskiem. Pozostałe ekrany otwierają się nad nimi. */
@Serializable data object MainRoute

@Serializable data object StartRoute
@Serializable data object TrainingRoute
@Serializable data object ProgressRoute
@Serializable data object HistoryRoute

/** Do czego służy wybrane ćwiczenie. */
@Keep
enum class ExerciseTarget { DICTIONARY, SESSION, SWAP, PLAN, PROGRESS, WORKOUT }

@Serializable
data class ExercisesRoute(
    val target: ExerciseTarget = ExerciseTarget.DICTIONARY,
    /** Nazwa zamienianego ćwiczenia, tylko przy [ExerciseTarget.SWAP]. */
    val replacedName: String? = null,
    /** Zamieniane ćwiczenie, którego nie ma na liście. */
    val replacedId: Long = NEW_ID,
    /** Filtr ustawiony na początku; [NEW_ID] = bez filtra. */
    val groupId: Long = NEW_ID,
    val functionId: Long = NEW_ID,
    /** Trening, do którego od razu trafi ćwiczenie; [NEW_ID] = wybór wraca na poprzedni ekran. */
    val workoutId: Long = NEW_ID,
    /** Zamieniane ćwiczenie tego treningu, tylko przy [ExerciseTarget.SWAP]. */
    val workoutExerciseId: Long = NEW_ID,
)

/** Własne ćwiczenie. [name] wpisuje się od razu w nowym. */
@Serializable data class ExerciseEditRoute(val exerciseId: Long = NEW_ID, val name: String = "")

/** Podobne ćwiczenia do zamiany (N2). Numery treningu znaczą to samo, co w [ExercisesRoute]. */
@Serializable
data class SimilarRoute(
    val exerciseId: Long,
    val replacedName: String,
    val workoutId: Long = NEW_ID,
    val workoutExerciseId: Long = NEW_ID,
)

/** Edycja treningu z historii albo z podsumowania trwającego (L6). */
@Serializable
data class WorkoutEditRoute(
    val workoutId: Long,
    /** Czas, na którym stanął stoper w podsumowaniu; [SAVED_DURATION] = taki, jak w bazie. */
    val durationSeconds: Long = SAVED_DURATION,
)
const val SAVED_DURATION = -1L

/** Serie jednego ćwiczenia (L4). */
@Serializable
data class SetsEditRoute(
    val workoutId: Long,
    /** [NEW_ID] = ćwiczenia jeszcze nie ma w treningu, a [exerciseId] mówi, które dodać. */
    val workoutExerciseId: Long = NEW_ID,
    /** Razem z [workoutExerciseId] = na to ćwiczenie zostanie zamienione. */
    val exerciseId: Long = NEW_ID,
)
@Serializable data object SessionRoute

@Serializable
data class SummaryRoute(
    /** Zamienione i dodane ćwiczenia mają trafić też do planu (E6). */
    val updatesPlan: Boolean = false,
)

@Serializable data object MeasurementsRoute
@Serializable data object MeasurementEditRoute

/** Lista pod dzwonkiem na Starcie. */
@Serializable data object NotificationsRoute

@Serializable data object SettingsRoute
@Serializable data object AboutRoute
@Serializable data object PrivacyRoute
@Serializable data object SourcesRoute
@Serializable data object RecordsRoute
@Serializable data object ShareRoute

/** [month] w postaci „2026-12”. */
@Serializable data class MonthSummaryRoute(val month: String)

/** Numer w trasie, gdy rzecz dopiero powstaje; numery w bazie zaczynają się od 1. */
const val NEW_ID = 0L

@Serializable data class SystemRoute(val systemId: Long)
@Serializable data class SystemEditRoute(val systemId: Long = NEW_ID)

@Serializable
data class PlanEditRoute(
    val planId: Long = NEW_ID,
    /** System, w którym powstaje nowy plan; [NEW_ID] = bez systemu. */
    val systemId: Long = NEW_ID,
)

// Material ma osobną wersję wypełnioną tylko dla domu; pozostałe trzy ikony są kreskowe.
enum class MainTab(
    val route: Any,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int = icon,
) {
    START(StartRoute, R.string.tab_start, R.drawable.ic_nav_start, R.drawable.ic_nav_start_filled),
    TRAINING(TrainingRoute, R.string.tab_training, R.drawable.ic_nav_training),
    PROGRESS(ProgressRoute, R.string.tab_progress, R.drawable.ic_nav_progress),
    HISTORY(HistoryRoute, R.string.tab_history, R.drawable.ic_nav_history),
}
