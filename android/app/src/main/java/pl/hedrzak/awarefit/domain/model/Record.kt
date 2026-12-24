package pl.hedrzak.awarefit.domain.model

/** Rodzaje rekordów w kolejności pokazywania. */
enum class RecordType { WEIGHT, ONE_REP_MAX, VOLUME, REPS, TIME, DISTANCE }

/** Rekord ćwiczenia. Jednostka [value] wynika z rodzaju: kilogramy, powtórzenia, sekundy albo metry. */
data class PersonalRecord(
    val type: RecordType,
    val exerciseId: Long,
    val exerciseName: String,
    val logType: LogType,
    val value: Double,
    /** Najlepszy wynik sprzed tego treningu. */
    val previous: Double,
    /** Seria, w której padł rekord. */
    val setId: Long,
    val workoutId: Long,
    val startedAt: Long,
) {
    val gain: Double get() = value - previous
}
