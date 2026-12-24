package pl.hedrzak.awarefit.domain.model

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
)

/** Słownik potrzebny ekranowi wyboru. */
data class ExerciseCatalog(
    val exercises: List<Exercise>,
    val groups: List<MuscleGroup>,
    /** Funkcje, które mogą być filtrem, w kolejności mięśni. */
    val functions: List<MuscleFunction>,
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
    val imagePaths: List<String>,
)

data class Attribution(
    val author: String,
    val license: String,
    val licenseUrl: String,
    val sourceUrl: String,
    val changes: String?,
)
