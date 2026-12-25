package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.dao.SavedWorkoutRow
import pl.hedrzak.awarefit.data.db.entity.WorkoutExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutSetEntity
import pl.hedrzak.awarefit.domain.calc.DEFAULT_REST_SECONDS
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

/** Zapisane treningi i ich edycja; te same zmiany działają w trwającym treningu, w jego podsumowaniu. */
class WorkoutRepository(private val database: AppDatabase, private val users: UserRepository) {
    private val dao = database.workoutDao()
    private val sessionDao = database.sessionDao()

    /** Od najnowszego. */
    fun observeHistory(): Flow<List<Workout>> = observe { dao.observeWorkouts(it) }

    /** Tylko treningi, w których było to ćwiczenie. */
    fun observeHistoryOf(exerciseId: Long): Flow<List<Workout>> = observe { dao.observeWorkoutsWith(exerciseId, it) }

    suspend fun hasTrainedOn(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        dao.hasWorkoutBetween(getUserId(), day.startsAt(zone), day.plusDays(1).startsAt(zone))

    private fun LocalDate.startsAt(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()

    suspend fun deleteWorkout(id: Long) = dao.deleteWorkout(id, getUserId())

    /**
     * Trening do edycji; ma tylko zatwierdzone serie. Trwający ma czas naliczony do ostatniego wstrzymania.
     * Puste = użytkownik nie ma takiego treningu.
     */
    suspend fun getWorkout(id: Long): Workout? {
        val row = dao.getWorkout(id, getUserId()) ?: return null
        val workout = row.toModel(
            bodyWeightKg = sessionDao.getBodyWeightKg(row.workout.ownerUserId, row.workout.startedAt),
            cardioPatternId = sessionDao.getCardioPatternId(),
            groupNames = sessionDao.getPrimaryGroups(id).groupBy({ it.exerciseId }, { it.groupName }),
        )
        return workout.copy(exercises = workout.exercises.map { it.copy(sets = it.doneSets) }.filter { it.sets.isNotEmpty() })
    }

    /**
     * Zapisuje cały edytowany trening naraz (F-75–F-77), razem z notatkami ćwiczeń; planu nie rusza. Bez [durationSeconds] czas zostaje,
     * a stoper trwającego treningu liczy dalej. [exercises] to komplet ćwiczeń z seriami: te z numerem z bazy są
     * zmieniane (także na inne ćwiczenie), pozostałe dodawane na końcu, a brakujące usuwane. Ćwiczenia trwającego treningu bez zatwierdzonej
     * serii zostają, bo edycja ich nie pokazuje. Zwraca false i nic nie zmienia, gdy treningu już nie ma.
     */
    suspend fun updateWorkout(
        id: Long,
        title: String,
        note: String,
        startedAt: Long,
        durationSeconds: Long?,
        exercises: List<WorkoutExercise>,
    ): Boolean = write { userId ->
        require(exercises.isNotEmpty()) { "Trening musi mieć ćwiczenie." }
        if (dao.updateWorkout(id, userId, title.trim(), note.trim().ifEmpty { null }, startedAt) == 0) {
            return@write false
        }
        if (durationSeconds != null) {
            sessionDao.setDurationSeconds(id, durationSeconds)
            val session = sessionDao.getSession(userId)
            if (session?.workoutId == id && session.runningSince != null) {
                sessionDao.updateSession(session.copy(runningSince = System.currentTimeMillis()))
            }
        }
        val savedIds = sessionDao.getExerciseIds(id)
        val keptIds = exercises.map { it.id }.toSet()
        savedIds
            .filter { it !in keptIds && sessionDao.getSets(it).any { set -> set.isDone } }
            .forEach { sessionDao.deleteExercise(it) }
        sessionDao.getExerciseIds(id).forEachIndexed { position, left -> sessionDao.setExercisePosition(left, position) }
        exercises.forEach {
            if (it.id !in savedIds) {
                insertExercise(userId, id, it.exerciseId, it.sets, it.note)
                return@forEach
            }
            val row = sessionDao.getExercise(it.id)
            if (row != null && row.exerciseId != it.exerciseId) changeExercise(userId, row, it.exerciseId)
            replaceSets(it.id, it.sets)
            sessionDao.setExerciseNote(it.id, it.note?.trim()?.ifEmpty { null })
        }
        true
    }

    /**
     * Zastępuje zatwierdzone serie ćwiczenia (F-76). Serie z numerem z bazy są zmieniane, pozostałe dodawane
     * na końcu, a brakujące usuwane. Niezatwierdzone serie trwającego treningu zostają.
     * Zwraca false, gdy ćwiczenia już nie ma.
     */
    suspend fun saveSets(workoutExerciseId: Long, sets: List<WorkoutSet>): Boolean = write { userId ->
        dao.getExercise(workoutExerciseId, userId) ?: return@write false
        replaceSets(workoutExerciseId, sets)
        true
    }

    /**
     * Zamienia ćwiczenie na inne w tym samym miejscu, od razu z nowymi seriami (F-67). Dawne serie i notatka znikają.
     * Zwraca false, gdy ćwiczenia już nie ma.
     */
    suspend fun replaceExercise(workoutExerciseId: Long, exerciseId: Long, sets: List<WorkoutSet>): Boolean =
        write { userId ->
            val row = dao.getExercise(workoutExerciseId, userId) ?: return@write false
            changeExercise(userId, row, exerciseId)
            replaceSets(workoutExerciseId, sets)
            true
        }

    /** Usuwa też niezatwierdzone serie trwającego treningu, bo ich cele dotyczyły poprzedniego ćwiczenia. */
    private suspend fun changeExercise(userId: Long, row: WorkoutExerciseEntity, exerciseId: Long) {
        sessionDao.updateExercise(
            row.copy(
                exerciseId = exerciseId,
                restSeconds = sessionDao.getRestAfterSwap(userId, row, exerciseId),
                note = null,
                isSkipped = false,
            ),
        )
        sessionDao.getSets(row.id).forEach { sessionDao.deleteSet(it.id) }
    }

    private suspend fun replaceSets(workoutExerciseId: Long, sets: List<WorkoutSet>) {
        require(sets.isNotEmpty()) { "Ćwiczenie w treningu musi mieć serię." }
        val values = sets.associate { it.id to it.values }
        val saved = sessionDao.getSets(workoutExerciseId)
        val savedIds = saved.map { it.id }.toSet()
        val kept = saved.filter { !it.isDone || it.id in values }
        (saved - kept.toSet()).forEach { sessionDao.deleteSet(it.id) }
        kept.forEachIndexed { position, set ->
            val changed = if (set.isDone) set.withValues(values.getValue(set.id)) else set
            sessionDao.updateSet(changed.copy(position = position))
        }
        insertSets(workoutExerciseId, sets.filter { it.id !in savedIds }, firstPosition = kept.size)
    }

    /** Dodaje ćwiczenie na koniec treningu, od razu z seriami. Zwraca false, gdy treningu już nie ma. */
    suspend fun addExercise(workoutId: Long, exerciseId: Long, sets: List<WorkoutSet>): Boolean = write { userId ->
        dao.getWorkout(workoutId, userId) ?: return@write false
        insertExercise(userId, workoutId, exerciseId, sets)
        true
    }

    private suspend fun insertExercise(
        userId: Long,
        workoutId: Long,
        exerciseId: Long,
        sets: List<WorkoutSet>,
        note: String? = null,
    ) {
        require(sets.isNotEmpty()) { "Ćwiczenie w treningu musi mieć serię." }
        val id = sessionDao.insertExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                position = sessionDao.getNextExercisePosition(workoutId),
                restSeconds = sessionDao.getPreferredRestSeconds(userId, exerciseId) ?: DEFAULT_REST_SECONDS,
                note = note?.trim()?.ifEmpty { null },
            ),
        )
        insertSets(id, sets, firstPosition = 0)
    }

    private suspend fun insertSets(workoutExerciseId: Long, sets: List<WorkoutSet>, firstPosition: Int) =
        sets.forEachIndexed { index, set ->
            sessionDao.insertSet(
                WorkoutSetEntity(workoutExerciseId = workoutExerciseId, position = firstPosition + index, isDone = true)
                    .withValues(set.values),
            )
        }

    /**
     * Usuwa ćwiczenie z zapisanego treningu (F-75). Trening bez ćwiczeń nie może zostać w historii,
     * więc ostatnie znika razem z nim. Trwającego treningu nie rusza: tam trzeba też sprawdzić przerwę.
     */
    suspend fun deleteExercise(workoutExerciseId: Long) = write { userId ->
        val workoutId = dao.getExercise(workoutExerciseId, userId)?.workoutId ?: return@write
        if (sessionDao.getActiveWorkoutId(userId) == workoutId) return@write
        sessionDao.deleteExercise(workoutExerciseId)
        val left = sessionDao.getExerciseIds(workoutId)
        left.forEachIndexed { position, id -> sessionDao.setExercisePosition(id, position) }
        if (left.isEmpty()) dao.deleteWorkout(workoutId, userId)
    }

    private suspend fun getUserId(): Long = users.observeCurrentUser().filterNotNull().first().id

    private suspend fun <T> write(block: suspend (userId: Long) -> T): T {
        val userId = getUserId()
        return database.withTransaction { block(userId) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observe(rows: (userId: Long) -> Flow<List<SavedWorkoutRow>>): Flow<List<Workout>> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { user ->
            combine(rows(user.id), dao.observeBodyWeights(user.id)) { workouts, weights ->
                val cardioPatternId = sessionDao.getCardioPatternId()
                val groupNames = dao.getPrimaryGroups(user.id).groupBy({ it.exerciseId }, { it.groupName })
                workouts.map { row ->
                    row.toModel(
                        bodyWeightKg = weights.find { it.measuredAt <= row.workout.startedAt }?.weightKg,
                        cardioPatternId = cardioPatternId,
                        groupNames = groupNames,
                    )
                }
            }
        }.flowOn(Dispatchers.Default)
}

private fun SavedWorkoutRow.toModel(
    bodyWeightKg: Double?,
    cardioPatternId: Long?,
    groupNames: Map<Long, List<String>>,
) = Workout(
    id = workout.id,
    title = workout.title.orEmpty(),
    planName = workout.planName,
    systemName = workout.systemName,
    note = workout.note?.ifBlank { null },
    startedAt = workout.startedAt,
    durationSeconds = workout.durationSeconds,
    exercises = exercises.sortedBy { it.workoutExercise.position }.map { row ->
        WorkoutExercise(
            id = row.workoutExercise.id,
            exerciseId = row.exercise.id,
            name = row.exercise.name,
            logType = LogType.of(row.exercise.logTypeId),
            sets = row.sets.sortedBy { it.position }.map { WorkoutSet(it.id, it.isDone, it.values) },
            isCardio = row.exercise.movementPatternId == cardioPatternId,
            groupNames = groupNames[row.exercise.id].orEmpty(),
            imagePath = row.images.minByOrNull { it.frameNo }?.path ?: row.exercise.photoPath,
            restSeconds = row.workoutExercise.restSeconds,
            note = row.workoutExercise.note?.ifBlank { null },
        )
    },
    bodyWeightKg = bodyWeightKg,
    planId = workout.planId,
)
