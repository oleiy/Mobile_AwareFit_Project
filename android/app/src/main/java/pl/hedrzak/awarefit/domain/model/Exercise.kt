package pl.hedrzak.awarefit.domain.model

import java.io.Serializable

/** Partia widoczna na kafelkach (14 pozycji). */
data class MuscleGroup(val id: Long, val name: String, val isLowerBody: Boolean, val imagePath: String)

/** Funkcja mięśniowa, np. „wyprost łokcia” tricepsa. */
data class MuscleFunction(val id: Long, val groupId: Long, val name: String)

/** Ćwiczenie na liście wyboru. */
data class Exercise(
    val id: Long,
    val name: String,
    val isCardio: Boolean,
    /** Tylko partie główne; po nich filtrujemy. */
    val primaryGroupIds: List<Long>,
    val functionIds: List<Long>,
    /** Pierwsza klatka rysunku albo puste. */
    val imagePath: String?,
    /** Typowo domowe: pompki, ćwiczenia na podłodze, gumy. */
    val isHome: Boolean = false,
) {
    val isOwn: Boolean get() = isOwnExercise(id)
}

/** Niższe numery są zarezerwowane dla ćwiczeń wbudowanych; pilnuje tego też baza. */
const val FIRST_OWN_EXERCISE_ID = 1_000_000L

fun isOwnExercise(id: Long): Boolean = id >= FIRST_OWN_EXERCISE_ID

/** Słownik potrzebny ekranowi wyboru. */
data class ExerciseCatalog(
    val exercises: List<Exercise>,
    val groups: List<MuscleGroup>,
    /** Funkcje, które mogą być filtrem, w kolejności mięśni. */
    val functions: List<MuscleFunction>,
    /** Usunięte ze słownika. Są jeszcze w planach i treningach, więc dla nich też szuka się podobnych. */
    val archived: List<Exercise> = emptyList(),
)

data class ExerciseDetails(
    val id: Long,
    val name: String,
    val logType: LogType,
    val isCardio: Boolean,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val instructionSteps: List<String>,
    val tip: String?,
    /** Rysunki, a przy własnym ćwiczeniu najwyżej jedno zdjęcie. */
    val imagePaths: List<String>,
) {
    val isOwn: Boolean get() = isOwnExercise(id)
}

/** Mięsień do wyboru we własnym ćwiczeniu; barki są podzielone na trzy części, jak w bazie. */
data class Muscle(
    val id: Long,
    val groupId: Long,
    val name: String,
    val functions: List<MuscleFunction>,
    val imagePath: String,
    val isLowerBody: Boolean,
)

/** Ćwiczenie dodane przez użytkownika. Formularz zapisuje się w stanie ekranu, stąd [Serializable]. */
data class OwnExercise(
    /** Puste = jeszcze nie zapisane. */
    val id: Long? = null,
    val name: String = "",
    val logType: LogType = LogType.WEIGHT_REPS,
    val isCardio: Boolean = false,
    /** Mięsień główny; puste przy cardio. */
    val muscleId: Long? = null,
    val secondaryMuscleIds: Set<Long> = emptySet(),
    /** Funkcje mięśnia głównego. */
    val functionIds: Set<Long> = emptySet(),
    val instruction: String = "",
    val tip: String = "",
    val photoPath: String? = null,
    /** Jest już w treningu albo w planie, więc trybu zapisu serii nie można zmienić. */
    val isUsed: Boolean = false,
) : Serializable

data class Attribution(
    val author: String,
    val license: String,
    val licenseUrl: String,
    val sourceUrl: String,
    val changes: String?,
)
