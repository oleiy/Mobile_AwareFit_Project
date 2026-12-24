package pl.hedrzak.awarefit.domain.model

import java.io.Serializable

/** Cele serii w planie. Które pola mają sens, zależy od trybu ćwiczenia; puste = bez celu. */
data class PlanSet(
    val id: Long = 0,
    val repsMin: Int? = null,
    val repsMax: Int? = null,
    val rir: Int? = null,
    val durationSeconds: Int? = null,
    val distanceM: Int? = null,
) : Serializable

data class PlanExercise(
    val id: Long,
    val exerciseId: Long,
    val name: String,
    val logType: LogType,
    val isCardio: Boolean,
    /** Partie główne; cardio ich nie ma. */
    val groupNames: List<String>,
    val imagePath: String?,
    /** Puste = [defaultRestSeconds]. */
    val restSeconds: Int?,
    /** Przerwa użytkownika dla tego ćwiczenia, a bez niej 3:00. */
    val defaultRestSeconds: Int,
    val note: String?,
    val sets: List<PlanSet>,
) : Serializable {
    val shownRestSeconds: Int get() = restSeconds ?: defaultRestSeconds
}

/**
 * Plan dnia w edytorze. Nowe wiersze mają numery zerowe lub ujemne, więc przy zapisie wiadomo,
 * co dodać, a co zmienić. Zapisuje się w stanie ekranu, stąd [Serializable].
 */
data class Plan(
    val id: Long = 0,
    /** Puste = „Bez systemu”. */
    val systemId: Long? = null,
    val name: String = "",
    /** 1 = poniedziałek; kilka dni albo żadnego. */
    val weekdays: Set<Int> = emptySet(),
    val exercises: List<PlanExercise> = emptyList(),
) : Serializable

/** Plan na liście. */
data class PlanSummary(
    val id: Long,
    val systemId: Long?,
    val name: String,
    val weekdays: List<Int>,
    val groupNames: List<String>,
    val exerciseCount: Int,
    val setCount: Int,
    val exercises: List<PlanSummaryExercise> = emptyList(),
)

/** Ćwiczenie na karcie planu. */
data class PlanSummaryExercise(
    val exerciseId: Long,
    val name: String,
    val logType: LogType,
    val sets: List<PlanSet>,
    /** Z planu, a bez niej domyślna użytkownika dla ćwiczenia. */
    val restSeconds: Int,
)

data class TrainingSystem(
    val id: Long,
    val name: String,
    val description: String?,
    val plans: List<PlanSummary> = emptyList(),
)
