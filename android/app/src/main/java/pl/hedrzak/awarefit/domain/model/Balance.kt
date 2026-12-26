package pl.hedrzak.awarefit.domain.model

/** Co wiemy o mięśniach ćwiczeń, także zarchiwizowanych. */
data class MuscleProfile(
    val groups: List<MuscleGroup> = emptyList(),
    val functions: List<MuscleFunction> = emptyList(),
    /** Ćwiczenie → partia → waga: główna 1, drugorzędna ½. */
    val groupWeights: Map<Long, Map<Long, Double>> = emptyMap(),
    /** Ćwiczenie → jego funkcje. */
    val functionIds: Map<Long, Set<Long>> = emptyMap(),
)

enum class BalanceStatus { BELOW, IN_RANGE, ABOVE }

/** Jak dużo serii miała partia, na mapie mięśni. */
enum class SetLevel { NONE, LOW, MEDIUM, HIGH }

/** Serie jednego ćwiczenia w planie. */
data class PlannedSets(
    val exerciseId: Long,
    val exerciseName: String,
    val planName: String,
    val setCount: Int,
)

/** Funkcja partii i to, co ją ćwiczy; puste = pominięta. */
data class FunctionCoverage(val function: MuscleFunction, val sources: List<String>)

data class GroupBalance(
    val group: MuscleGroup,
    /** Serie z wagami, więc bywają połówki. */
    val sets: Double,
    val status: BalanceStatus,
    val functions: List<FunctionCoverage>,
    /** Ćwiczenia, które angażują partię tylko pomocniczo; puste, gdy któreś ma ją jako główną. */
    val helperNames: List<String>,
) {
    val coveredCount: Int get() = functions.count { it.sources.isNotEmpty() }
}

/** Balans planu dnia albo całego systemu. Partie są w kolejności słownika. */
data class MuscleBalance(
    val setCount: Int,
    val target: IntRange,
    val trained: List<GroupBalance>,
    val skipped: List<GroupBalance>,
) {
    val coveredCount: Int get() = trained.sumOf { it.coveredCount }
    val functionCount: Int get() = trained.sumOf { it.functions.size }

    fun countOf(status: BalanceStatus): Int = trained.count { it.status == status }
}

/** Partia w zapisanych treningach z ostatnich dni. */
data class TrainedGroup(
    val group: MuscleGroup,
    val sets: Double,
    /** Udział w sumie serii wszystkich partii, od 0 do 1. */
    val share: Double,
    /** Średnio na tydzień, bo cel jest tygodniowy. */
    val weeklySets: Double,
    val status: BalanceStatus,
    /** Ostatni trening partii, także sprzed okresu; puste = nigdy. */
    val lastAt: Long?,
)

data class TrainedBalance(
    /** Od największego udziału. */
    val trained: List<TrainedGroup> = emptyList(),
    /** Od ostatnio ćwiczonej; „nigdy” na końcu. */
    val skipped: List<TrainedGroup> = emptyList(),
) {
    val setCount: Double get() = trained.sumOf { it.sets }
}
