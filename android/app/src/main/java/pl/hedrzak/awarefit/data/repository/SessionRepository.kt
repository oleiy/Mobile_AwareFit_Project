package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.dao.ResultRow
import pl.hedrzak.awarefit.data.db.dao.SessionDao
import pl.hedrzak.awarefit.data.db.dao.SessionWithWorkout
import pl.hedrzak.awarefit.data.db.entity.ActiveSessionEntity
import pl.hedrzak.awarefit.data.db.entity.ExercisePreferenceEntity
import pl.hedrzak.awarefit.data.db.entity.PlanExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.PlanSetEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutSetEntity
import pl.hedrzak.awarefit.domain.calc.DEFAULT_REST_SECONDS
import pl.hedrzak.awarefit.domain.calc.REST_MAX_SECONDS
import pl.hedrzak.awarefit.domain.calc.REST_MIN_SECONDS
import pl.hedrzak.awarefit.domain.calc.bestsOf
import pl.hedrzak.awarefit.domain.calc.elapsedSeconds
import pl.hedrzak.awarefit.domain.calc.isExpired
import pl.hedrzak.awarefit.domain.calc.isFinished
import pl.hedrzak.awarefit.domain.calc.limited
import pl.hedrzak.awarefit.domain.calc.matchPrevious
import pl.hedrzak.awarefit.domain.calc.paused
import pl.hedrzak.awarefit.domain.calc.reordered
import pl.hedrzak.awarefit.domain.calc.resumed
import pl.hedrzak.awarefit.domain.calc.setHint
import pl.hedrzak.awarefit.domain.calc.shifted
import pl.hedrzak.awarefit.domain.calc.withHints
import pl.hedrzak.awarefit.domain.calc.workoutRecords
import pl.hedrzak.awarefit.domain.model.ActiveSession
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.PlanSet
import pl.hedrzak.awarefit.domain.model.Rest
import pl.hedrzak.awarefit.domain.model.SetField
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet
import pl.hedrzak.awarefit.domain.validation.firstMissingField

/** [CONFLICT] = inny trening już trwa i nie wolno go zastąpić, [PLAN_MISSING] = planu już nie ma. */
enum class StartResult { STARTED, CONFLICT, PLAN_MISSING }

/** Trwający trening. Każda zmiana od razu trafia do bazy, więc zamknięcie aplikacji niczego nie gubi. */
class SessionRepository(private val database: AppDatabase, private val users: UserRepository) {
    private val dao = database.sessionDao()
    private val planDao = database.planDao()

    // Zmiany idą po kolei: ✓ musi zobaczyć wartość wpisaną chwilę wcześniej.
    private val mutex = Mutex()

    /** Puste = żaden trening nie trwa albo nikt nie jest zalogowany. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSession(): Flow<ActiveSession?> =
        users.observeCurrentUser().flatMapLatest { user ->
            if (user == null) return@flatMapLatest flowOf(null)
            dao.observeSession(user.id).map { row ->
                row?.toModel(
                    bodyWeightKg = dao.getBodyWeightKg(user.id, row.workout.workout.startedAt),
                    cardioPatternId = dao.getCardioPatternId(),
                    groupNames = dao.getPrimaryGroups(row.workout.workout.id)
                        .groupBy({ it.exerciseId }, { it.groupName }),
                    previousSets = getPreviousSets(user.id, row.workout.workout.id),
                )?.withRecords(dao.getEarlierResults(user.id, row.workout.workout.id))
            }
        }.flowOn(Dispatchers.Default)

    /** Sama przerwa, bez reszty treningu; puste = nie ma przerwy. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeRest(): Flow<Rest?> =
        users.observeCurrentUser()
            .flatMapLatest { user -> if (user == null) flowOf(null) else dao.observeSessionRow(user.id) }
            .map { it?.rest }
            .distinctUntilChanged()

    /** Nazwa planu, w którym można zapisać zmiany z treningu (E6); puste = nie ma zmian albo planu już nie ma. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeChangedPlanName(): Flow<String?> =
        users.observeCurrentUser()
            .flatMapLatest { user -> if (user == null) flowOf(null) else dao.observeChangedPlanName(user.id) }
            .distinctUntilChanged()

    /** Serie z poprzedniego treningu według ćwiczeń, z podziałem na kolejne wystąpienia. */
    private suspend fun getPreviousSets(userId: Long, workoutId: Long): Map<Long, List<List<SetValues>>> =
        dao.getPreviousSets(userId, workoutId).groupBy { it.exerciseId }.mapValues { (_, rows) ->
            rows.groupBy { it.set.workoutExerciseId }.values.map { sets -> sets.map { it.set.values } }
        }

    suspend fun startEmpty(replaceActive: Boolean = false): StartResult = write { userId ->
        val result = start(WorkoutEntity(ownerUserId = userId, startedAt = System.currentTimeMillis()), replaceActive)
        if (result == null) StartResult.CONFLICT else StartResult.STARTED
    }

    /** Trening dostaje kopię planu, więc późniejsza zmiana albo usunięcie planu go nie rusza (F-43). */
    suspend fun startPlan(planId: Long, replaceActive: Boolean = false): StartResult = write { userId ->
        val plan = planDao.getPlan(planId, userId) ?: return@write StartResult.PLAN_MISSING
        val workout = WorkoutEntity(
            ownerUserId = userId,
            planId = plan.id,
            planName = plan.name,
            systemName = planDao.getSystems(userId).find { it.id == plan.systemId }?.name,
            title = plan.name,
            startedAt = System.currentTimeMillis(),
        )
        val workoutId = start(workout, replaceActive) ?: return@write StartResult.CONFLICT
        val sets = planDao.getSets(planId).groupBy { it.planExerciseId }
        planDao.getExercises(planId).forEachIndexed { position, exercise ->
            val id = dao.insertExercise(
                WorkoutExerciseEntity(
                    workoutId = workoutId,
                    exerciseId = exercise.exerciseId,
                    planExerciseId = exercise.id,
                    plannedSetCount = sets[exercise.id].orEmpty().size,
                    position = position,
                    restSeconds = exercise.restSeconds
                        ?: dao.getPreferredRestSeconds(userId, exercise.exerciseId)
                        ?: DEFAULT_REST_SECONDS,
                    note = exercise.note,
                ),
            )
            // Ćwiczenie bez serii w planie zaczyna od jednej pustej, tak jak dodane w trakcie.
            val copies = sets[exercise.id].orEmpty().map { set ->
                WorkoutSetEntity(
                    workoutExerciseId = id,
                    position = 0,
                    targetRepsMin = set.repsMin,
                    targetRepsMax = set.repsMax,
                    targetRir = set.rir,
                    targetDurationSeconds = set.durationSeconds,
                    targetDistanceM = set.distanceM,
                )
            }
            copies.ifEmpty { listOf(WorkoutSetEntity(workoutExerciseId = id, position = 0)) }
                .forEachIndexed { index, set -> dao.insertSet(set.copy(position = index)) }
        }
        StartResult.STARTED
    }

    /** Zwraca numer treningu; puste = inny już trwa i nie wolno go zastąpić. */
    private suspend fun start(workout: WorkoutEntity, replaceActive: Boolean): Long? {
        val activeId = dao.getActiveWorkoutId(workout.ownerUserId)
        if (activeId != null) {
            if (!replaceActive) return null
            dao.deleteWorkout(activeId)
        }
        val workoutId = dao.insertWorkout(workout)
        dao.insertSession(
            ActiveSessionEntity(userId = workout.ownerUserId, workoutId = workoutId, runningSince = workout.startedAt),
        )
        return workoutId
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
            // Bez ćwiczenia przerwa nie miałaby gdzie się pokazać.
            updateRest(userId) { rest -> rest?.takeIf { it.workoutExerciseId != workoutExerciseId } }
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
                restSeconds = dao.getRestAfterSwap(userId, current, exerciseId),
                note = null,
                isSkipped = false,
            ),
        )
        sets.forEach { dao.deleteSet(it.id) }
        // Przerwa po serii, której już nie ma, nie ma czego odliczać.
        updateRest(userId) { rest -> rest?.takeIf { it.workoutExerciseId != workoutExerciseId } }
        val empty = WorkoutSetEntity(workoutExerciseId = workoutExerciseId, position = 0)
        sets.ifEmpty { listOf(empty) }.forEachIndexed { position, set ->
            val blank = if (keepsTargets) set.copy(id = 0, isDone = false).withValues(SetValues()) else empty
            dao.insertSet(blank.copy(position = position))
        }
        true
    }

    /** Pomija ćwiczenie albo do niego wraca. Serie zostają, a zatwierdzone trafią do historii (W-9). */
    suspend fun setSkipped(workoutExerciseId: Long, isSkipped: Boolean) = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId)
        if (workoutId != null && workoutExerciseId in dao.getExerciseIds(workoutId)) {
            dao.setSkipped(workoutExerciseId, isSkipped)
            // Po całym planie nie ma już na co odpoczywać.
            if (dao.isPlanDone(workoutId)) updateRest(userId) { null }
        }
    }

    /** Ustawia ćwiczenia w podanej kolejności. */
    suspend fun reorderExercises(workoutExerciseIds: List<Long>) = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId)
        if (workoutId != null) {
            reordered(dao.getExerciseIds(workoutId), workoutExerciseIds)
                .forEachIndexed { position, id -> dao.setExercisePosition(id, position) }
        }
    }

    /** Pusty tekst usuwa notatkę. */
    suspend fun setExerciseNote(workoutExerciseId: Long, note: String) = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId)
        if (workoutId != null && workoutExerciseId in dao.getExerciseIds(workoutId)) {
            dao.setExerciseNote(workoutExerciseId, note.trim().ifEmpty { null })
        }
    }

    /** Notatka do całego treningu; pusty tekst ją usuwa. */
    suspend fun setNote(note: String) = write { userId ->
        dao.getActiveWorkoutId(userId)?.let { dao.setNote(it, note.trim().ifEmpty { null }) }
        Unit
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

    /**
     * Zatwierdza serię i zaczyna przerwę albo zwraca pole, którego w serii brakuje.
     * Puste pola przyjmują podpowiedź z planu albo z poprzedniego treningu, bo użytkownik ją w nich widzi.
     */
    suspend fun confirmSet(setId: Long): SetField? = write { userId ->
        val set = dao.getSet(setId, userId) ?: return@write null
        if (set.isDone) return@write null
        val exercise = dao.getExercise(set.workoutExerciseId) ?: return@write null
        val exercises = dao.getExercises(exercise.workoutId)
        val previous = matchPrevious(exercises.map { it.exerciseId }, getPreviousSets(userId, exercise.workoutId))
        val previousSet = previous[exercises.indexOfFirst { it.id == exercise.id }]
            .getOrNull(dao.getSetIds(exercise.id).indexOf(setId))
        val values = set.values.withHints(setHint(previousSet, set.target))
        val missing = firstMissingField(LogType.of(dao.getLogTypeId(exercise.id)), values)
        if (missing == null) {
            dao.updateSet(set.withValues(values).copy(isDone = true))
            val now = System.currentTimeMillis()
            val isCorrection = dao.getSets(exercise.id).any { it.isDone && it.position > set.position }
            val isPlanDone = dao.isPlanDone(exercise.workoutId)
            updateRest(userId) { rest ->
                // Po całym planie nie ma już na co odpoczywać.
                if (isPlanDone) return@updateRest null
                // Poprawka wcześniejszej serii nie zaczyna od nowa przerwy po ostatniej.
                if (isCorrection && rest?.workoutExerciseId == exercise.id && !rest.isFinished(now)) {
                    rest
                } else {
                    Rest(exercise.id, exercise.restSeconds, endsAt = now + exercise.restSeconds * 1000L)
                }
            }
        }
        missing
    }

    suspend fun reopenSet(setId: Long) = write { userId ->
        dao.getSet(setId, userId)?.let {
            cancelRestAfter(it, userId)
            dao.updateSet(it.copy(isDone = false))
        }
        Unit
    }

    /** Przerwa ruszyła po ostatniej zatwierdzonej serii, więc znika razem z jej ✓. */
    private suspend fun cancelRestAfter(set: WorkoutSetEntity, userId: Long) {
        if (dao.getSets(set.workoutExerciseId).lastOrNull { it.isDone }?.id == set.id) {
            updateRest(userId) { rest -> rest?.takeIf { it.workoutExerciseId != set.workoutExerciseId } }
        }
    }

    /** Usuwa jedną serię, także zatwierdzoną; numery pozostałych idą dalej po kolei. */
    suspend fun deleteSet(setId: Long) = write { userId ->
        dao.getSet(setId, userId)?.let {
            cancelRestAfter(it, userId)
            dao.deleteSet(setId)
            renumberSets(it.workoutExerciseId)
        }
        Unit
    }

    private suspend fun renumberSets(workoutExerciseId: Long) =
        dao.getSetIds(workoutExerciseId).forEachIndexed { position, id -> dao.setSetPosition(id, position) }

    /** Wstrzymuje albo wznawia stoper treningu. Przerwa ma własne wstrzymanie. */
    suspend fun setRunning(isRunning: Boolean) = write { userId ->
        val session = dao.getSession(userId)
        if (!isRunning) {
            dao.pauseTimer(userId)
        } else if (session != null && session.runningSince == null) {
            dao.updateSession(session.copy(runningSince = System.currentTimeMillis()))
        }
    }

    /** Ręczna korekta czasu treningu; działający stoper liczy dalej od nowej wartości. */
    suspend fun setDuration(seconds: Long) = write { userId ->
        val session = dao.getSession(userId)
        if (session != null) {
            dao.setDurationSeconds(session.workoutId, seconds)
            if (session.runningSince != null) dao.updateSession(session.copy(runningSince = System.currentTimeMillis()))
        }
    }

    suspend fun pauseRest() = write { userId -> updateRest(userId) { it?.paused(System.currentTimeMillis()) } }

    suspend fun resumeRest() = write { userId -> updateRest(userId) { it?.resumed(System.currentTimeMillis()) } }

    suspend fun shiftRest(seconds: Int) = write { userId ->
        updateRest(userId) { it?.shifted(seconds, System.currentTimeMillis()) }
    }

    suspend fun endRest() = write { userId -> updateRest(userId) { null } }

    /** Usuwa przerwę, która skończyła się dawno temu. */
    suspend fun endExpiredRest() = write { userId ->
        updateRest(userId) { rest -> rest?.takeUnless { it.isExpired(System.currentTimeMillis()) } }
    }

    /** Po cofnięciu zegara telefonu przerwa trwałaby dłużej, niż ustawiono. */
    suspend fun limitRest() = write { userId -> updateRest(userId) { it?.limited(System.currentTimeMillis()) } }

    private suspend fun updateRest(userId: Long, change: (Rest?) -> Rest?) {
        val session = dao.getSession(userId) ?: return
        val rest = change(session.rest)
        if (rest != session.rest) {
            dao.updateSession(
                session.copy(
                    restExerciseId = rest?.workoutExerciseId,
                    restTotalSeconds = rest?.totalSeconds,
                    restEndsAt = rest?.endsAt,
                    restLeftSeconds = rest?.leftSeconds,
                ),
            )
        }
    }

    /** Czas przerwy w tym treningu i domyślny na przyszłość. Planu nie zmienia, a trwająca przerwa liczy po staremu. */
    suspend fun setRestSeconds(workoutExerciseId: Long, seconds: Int) = write { userId ->
        val exercise = dao.getExercise(workoutExerciseId)
        if (exercise != null && exercise.workoutId == dao.getActiveWorkoutId(userId)) {
            val rest = seconds.coerceIn(REST_MIN_SECONDS, REST_MAX_SECONDS)
            dao.setRestSeconds(workoutExerciseId, rest)
            dao.setPreference(ExercisePreferenceEntity(userId, exercise.exerciseId, rest))
        }
    }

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
     * Z [updatesPlan] zamienione i dodane ćwiczenia trafiają też do planu.
     * Zwraca false i nic nie zmienia, gdy nie ma czego zapisać.
     */
    suspend fun save(title: String, durationSeconds: Long, updatesPlan: Boolean = false): Boolean = write { userId ->
        val workoutId = dao.getActiveWorkoutId(userId) ?: return@write false
        if (dao.countDoneSets(workoutId) == 0) return@write false
        if (updatesPlan) dao.getPlanId(workoutId)?.let { updatePlan(it, workoutId) }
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

    /**
     * Zamienione ćwiczenie wchodzi w planie na miejsce poprzedniego, a dodane na koniec. Notatki planu dotyczyły
     * dawnego ćwiczenia, a te z treningu tylko tego dnia, więc nowe zaczyna bez notatki.
     */
    private suspend fun updatePlan(planId: Long, workoutId: Long) {
        val planned = planDao.getExercises(planId).associateBy { it.id }
        val sets = planDao.getSets(planId).groupBy { it.planExerciseId }
        var nextPosition = (planned.values.maxOfOrNull { it.position } ?: -1) + 1
        dao.getPlanChanges(workoutId).forEach { exercise ->
            val replaced = planned[exercise.planExerciseId]
            if (replaced != null) {
                planDao.updateExercise(replaced.copy(exerciseId = exercise.exerciseId, note = null))
                val keepsTargets =
                    dao.getExerciseLogTypeId(replaced.exerciseId) == dao.getExerciseLogTypeId(exercise.exerciseId)
                if (!keepsTargets) {
                    sets[replaced.id].orEmpty().forEach {
                        planDao.updateSet(PlanSetEntity(it.id, it.planExerciseId, it.position))
                    }
                }
            } else {
                val id = planDao.insertExercise(
                    PlanExerciseEntity(planId = planId, exerciseId = exercise.exerciseId, position = nextPosition++),
                )
                repeat(dao.getSets(exercise.id).count { it.isDone }) { position ->
                    planDao.insertSet(PlanSetEntity(planExerciseId = id, position = position))
                }
            }
        }
    }

    private suspend fun <T> write(block: suspend (userId: Long) -> T): T = mutex.withLock {
        val userId = users.observeCurrentUser().filterNotNull().first().id
        database.withTransaction { block(userId) }
    }
}

private val ActiveSessionEntity.rest: Rest?
    get() = restTotalSeconds?.let { Rest(restExerciseId, it, restEndsAt, restLeftSeconds) }

internal val WorkoutSetEntity.values: SetValues
    get() = SetValues(weightKg, assistKg, reps, durationSeconds, distanceM, rir)

private val WorkoutSetEntity.target: PlanSet?
    get() = PlanSet(
        repsMin = targetRepsMin,
        repsMax = targetRepsMax,
        rir = targetRir,
        durationSeconds = targetDurationSeconds,
        distanceM = targetDistanceM,
    ).takeIf { it != PlanSet() }

internal fun WorkoutSetEntity.withValues(values: SetValues) = copy(
    weightKg = values.weightKg,
    assistKg = values.assistKg,
    reps = values.reps,
    durationSeconds = values.durationSeconds,
    distanceM = values.distanceM,
    rir = values.rir,
)

private fun ActiveSession.withRecords(earlier: List<ResultRow>): ActiveSession {
    val results = earlier.groupBy({ it.exerciseId }) {
        SetValues(it.weightKg, it.assistKg, it.reps, it.durationSeconds, it.distanceM)
    }
    // Wyniki są czytane po treningu, więc mogą już mieć ćwiczenie, którego ten odczyt jeszcze nie zna.
    val bests = exercises.associate { it.exerciseId to bestsOf(it.logType, results[it.exerciseId].orEmpty()) }
    return copy(records = workoutRecords(workoutId, startedAt, exercises, bests))
}

private fun SessionWithWorkout.toModel(
    bodyWeightKg: Double?,
    cardioPatternId: Long?,
    groupNames: Map<Long, List<String>>,
    previousSets: Map<Long, List<List<SetValues>>>,
) = ActiveSession(
    workoutId = workout.workout.id,
    title = workout.workout.title,
    planName = workout.workout.planName,
    systemName = workout.workout.systemName,
    note = workout.workout.note?.ifBlank { null },
    startedAt = workout.workout.startedAt,
    durationSeconds = workout.workout.durationSeconds,
    runningSince = session.runningSince,
    exercises = workout.exercises.sortedBy { it.workoutExercise.position }.let { rows ->
        rows.zip(matchPrevious(rows.map { it.exercise.id }, previousSets))
    }.map { (row, previous) ->
        WorkoutExercise(
            id = row.workoutExercise.id,
            exerciseId = row.exercise.id,
            name = row.exercise.name,
            logType = LogType.of(row.exercise.logTypeId),
            sets = row.sets.sortedBy { it.position }.mapIndexed { index, set ->
                WorkoutSet(set.id, set.isDone, set.values, previous.getOrNull(index), set.target)
            },
            isCardio = row.exercise.movementPatternId == cardioPatternId,
            groupNames = groupNames[row.exercise.id].orEmpty(),
            imagePath = row.images.minByOrNull { it.frameNo }?.path ?: row.exercise.photoPath,
            restSeconds = row.workoutExercise.restSeconds,
            plannedSetCount = row.workoutExercise.plannedSetCount ?: 0,
            note = row.workoutExercise.note?.ifBlank { null },
            isSkipped = row.workoutExercise.isSkipped,
        )
    },
    bodyWeightKg = bodyWeightKg,
    rest = session.rest,
)

/** Zapisuje dotychczasowy czas i zatrzymuje stoper trwającego treningu. */
internal suspend fun SessionDao.pauseTimer(userId: Long) {
    val session = getSession(userId) ?: return
    if (session.runningSince == null) return
    val counted = getDurationSeconds(session.workoutId)
    setDurationSeconds(session.workoutId, elapsedSeconds(counted, session.runningSince, System.currentTimeMillis()))
    updateSession(session.copy(runningSince = null))
}

/** Przerwa ustawiona w planie dotyczy miejsca w planie, więc zostaje; domyślna należy do ćwiczenia. */
internal suspend fun SessionDao.getRestAfterSwap(userId: Long, row: WorkoutExerciseEntity, exerciseId: Long): Int =
    if (row.planExerciseId?.let { getPlanRestSeconds(it) } != null) {
        row.restSeconds
    } else {
        getPreferredRestSeconds(userId, exerciseId) ?: DEFAULT_REST_SECONDS
    }
