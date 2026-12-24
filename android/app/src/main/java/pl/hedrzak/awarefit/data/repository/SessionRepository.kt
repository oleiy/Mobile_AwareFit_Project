package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.dao.SessionWithWorkout
import pl.hedrzak.awarefit.data.db.entity.ActiveSessionEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutSetEntity
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.domain.validation.firstMissingField

private const val DEFAULT_REST_SECONDS = 180

/** Trwający trening. Każda zmiana od razu trafia do bazy, więc zamknięcie aplikacji niczego nie gubi. */
class SessionRepository(private val database: AppDatabase, private val users: UserRepository) {
    private val dao = database.sessionDao()

    // Zmiany idą po kolei: ✓ musi zobaczyć wartość wpisaną chwilę wcześniej.
    private val mutex = Mutex()

    /** Puste = żaden trening nie trwa. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSession(): Flow<ActiveSession?> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { user ->
            dao.observeSession(user.id).map { row ->
                row?.toModel(
                    bodyWeightKg = dao.getBodyWeightKg(user.id, row.workout.workout.startedAt),
                    cardioPatternId = dao.getCardioPatternId(),
                    groupNames = dao.getPrimaryGroups(row.workout.workout.id)
                        .groupBy({ it.exerciseId }, { it.groupName }),
                )
            }
        }

    /** Zwraca false, gdy inny trening już trwa i nie wolno go zastąpić. */
    suspend fun startEmpty(replaceActive: Boolean = false): Boolean = write { userId ->
        val activeId = dao.getActiveWorkoutId(userId)
        if (activeId != null) {
            if (!replaceActive) return@write false
            dao.deleteWorkout(activeId)
        }
        val now = System.currentTimeMillis()
        val workoutId = dao.insertWorkout(WorkoutEntity(ownerUserId = userId, startedAt = now))
        dao.insertSession(ActiveSessionEntity(userId = userId, workoutId = workoutId, runningSince = now))
        true
    }

    /** Dodaje ćwiczenia na koniec, każde z jedną pustą serią. Zwraca numer pierwszego dodanego wiersza. */
    suspend fun addExercises(exerciseIds: List<Long>): Long? = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId) ?: return@write null
        val firstPosition = dao.getNextExercisePosition(workoutId)
        exerciseIds.mapIndexed { index, exerciseId ->
            val id = dao.insertExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = exerciseId,
                    position = firstPosition + index,
                    restSeconds = dao.getPreferredRestSeconds(userId, exerciseId) ?: DEFAULT_REST_SECONDS,
                ),
            )
            dao.insertSet(WorkoutSetEntity(workoutExerciseId = id, position = 0))
            id
        }.firstOrNull()
    }

    /** Usuwa ćwiczenie z trwającego treningu razem z seriami. */
    suspend fun deleteExercise(workoutExerciseId: Long) = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId)
        if (workoutId != null && workoutExerciseId in dao.getExerciseIds(workoutId)) {
            dao.deleteExercise(workoutExerciseId)
            dao.getExerciseIds(workoutId).forEachIndexed { position, id -> dao.setExercisePosition(id, position) }
        }
    }

    /**
     * Zamienia ćwiczenie na inne w tym samym miejscu. Nowe dostaje tyle samo pustych serii,
     * a cele tylko przy tym samym trybie zapisu. Zwraca false i nic nie zmienia, gdy są zatwierdzone
     * serie, a [dropDoneSets] na ich usunięcie nie pozwala.
     */
    suspend fun replaceExercise(
        workoutExerciseId: Long,
        exerciseId: Long,
        dropDoneSets: Boolean = false,
    ): Boolean = write { userId ->
        val current = dao.getExercise(workoutExerciseId)
        if (current == null || current.workoutId != dao.getActiveWorkoutId(userId) || current.exerciseId == exerciseId) {
            return@write true
        }
        val sets = dao.getSets(workoutExerciseId)
        if (!dropDoneSets && sets.any { it.isDone }) return@write false

        val keepsTargets = dao.getLogTypeId(workoutExerciseId) == dao.getExerciseLogTypeId(exerciseId)
        dao.updateExercise(
            current.copy(
                exerciseId = exerciseId,
                // Przerwa z planu dotyczy miejsca w planie, więc zostaje.
                restSeconds = if (current.planExerciseId != null) {
                    current.restSeconds
                } else {
                    dao.getPreferredRestSeconds(userId, exerciseId) ?: DEFAULT_REST_SECONDS
                },
                note = null,
                isSkipped = false,
            ),
        )
        sets.forEach { dao.deleteSet(it.id) }
        val empty = WorkoutSetEntity(workoutExerciseId = workoutExerciseId, position = 0)
        sets.ifEmpty { listOf(empty) }.forEachIndexed { position, set ->
            val blank = if (keepsTargets) set.copy(id = 0, isDone = false).withValues(SetValues()) else empty
            dao.insertSet(blank.copy(position = position))
        }
        true
    }

    suspend fun addSet(workoutExerciseId: Long) = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId)
        if (workoutId != null && workoutExerciseId in dao.getExerciseIds(workoutId)) {
            dao.insertSet(
                WorkoutSetEntity(
                    workoutExerciseId = workoutExerciseId,
                    position = dao.getNextSetPosition(workoutExerciseId),
                ),
            )
        }
    }

    /** Zatwierdzonej serii nie zmienia: najpierw trzeba cofnąć ✓. */
    suspend fun updateSet(setId: Long, change: (SetValues) -> SetValues) = write { userId ->
        val set = dao.getSet(setId, userId)
        if (set != null && !set.isDone) dao.updateSet(set.withValues(change(set.values)))
    }

    /** Zatwierdza serię albo zwraca pole, którego w niej brakuje. */
    suspend fun confirmSet(setId: Long): SetField? = write { userId ->
        val set = dao.getSet(setId, userId) ?: return@write null
        val missing = firstMissingField(LogType.of(dao.getLogTypeId(set.workoutExerciseId)), set.values)
        if (missing == null) dao.updateSet(set.copy(isDone = true))
        missing
    }

    suspend fun reopenSet(setId: Long) = write { userId ->
        dao.getSet(setId, userId)?.let { dao.updateSet(it.copy(isDone = false)) }
        Unit
    }

    /** Usuwa jedną serię, także zatwierdzoną; numery pozostałych idą dalej po kolei. */
    suspend fun deleteSet(setId: Long) = write { userId ->
        dao.getSet(setId, userId)?.let {
            dao.deleteSet(setId)
            renumberSets(it.workoutExerciseId)
        }
        Unit
    }

    private suspend fun renumberSets(workoutExerciseId: Long) =
        dao.getSetIds(workoutExerciseId).forEachIndexed { position, id -> dao.setSetPosition(id, position) }

    suspend fun setTitle(title: String) = write { userId ->
        dao.getActiveWorkoutId(userId)?.let { dao.setTitle(it, title.ifBlank { null }) }
        Unit
    }

    suspend fun discard() = write { userId ->
        dao.getActiveWorkoutId(userId)?.let { dao.deleteWorkout(it) }
        Unit
    }

    /**
     * Zapis do historii (F-53): zostają tylko zatwierdzone serie i ćwiczenia, które je mają.
     * Zwraca false i nic nie zmienia, gdy nie ma czego zapisać.
     */
    suspend fun save(title: String, durationSeconds: Long): Boolean = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId) ?: return@write false
        if (dao.countDoneSets(workoutId) == 0) return@write false
        dao.deletePendingSets(workoutId)
        dao.deleteEmptyExercises(workoutId)
        // Po usunięciu luk numery serii znów idą po kolei, bo według nich działa „Poprzednio”.
        dao.getExerciseIds(workoutId).forEachIndexed { position, id ->
            dao.setExercisePosition(id, position)
            renumberSets(id)
        }
        dao.finishWorkout(workoutId, title.trim(), durationSeconds)
        dao.deleteSession(userId)
        true
    }

    private suspend fun <T> write(block: suspend (userId: Long) -> T): T = mutex.withLock {
        val userId = users.observeCurrentUser().filterNotNull().first().id
        database.withTransaction { block(userId) }
    }
}

private val WorkoutSetEntity.values: SetValues
    get() = SetValues(weightKg, assistKg, reps, durationSeconds, distanceM, rir)

private fun WorkoutSetEntity.withValues(values: SetValues) = copy(
    weightKg = values.weightKg,
    assistKg = values.assistKg,
    reps = values.reps,
    durationSeconds = values.durationSeconds,
    distanceM = values.distanceM,
    rir = values.rir,
)

private fun SessionWithWorkout.toModel(
    bodyWeightKg: Double?,
    cardioPatternId: Long?,
    groupNames: Map<Long, List<String>>,
) = ActiveSession(
    workoutId = workout.workout.id,
    title = workout.workout.title,
    startedAt = workout.workout.startedAt,
    durationSeconds = workout.workout.durationSeconds,
    runningSince = session.runningSince,
    exercises = workout.exercises.sortedBy { it.workoutExercise.position }.map { row ->
        WorkoutExercise(
            id = row.workoutExercise.id,
            exerciseId = row.exercise.id,
            name = row.exercise.name,
            logType = LogType.of(row.exercise.logTypeId),
            sets = row.sets.sortedBy { it.position }.map { WorkoutSet(it.id, it.isDone, it.values) },
            isCardio = row.exercise.movementPatternId == cardioPatternId,
            groupNames = groupNames[row.exercise.id].orEmpty(),
            imagePath = row.images.minByOrNull { it.frameNo }?.path,
        )
    },
    bodyWeightKg = bodyWeightKg,
)
