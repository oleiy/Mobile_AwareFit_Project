package pl.hedrzak.awarefit.data.repository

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
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.Workout
import pl.hedrzak.awarefit.domain.model.WorkoutExercise
import pl.hedrzak.awarefit.domain.model.WorkoutSet

/** Zapisane treningi, od najnowszego. */
class WorkoutRepository(database: AppDatabase, private val users: UserRepository) {
    private val dao = database.workoutDao()
    private val sessionDao = database.sessionDao()

    fun observeHistory(): Flow<List<Workout>> = observe { dao.observeWorkouts(it) }

    /** Tylko treningi, w których było to ćwiczenie. */
    fun observeHistoryOf(exerciseId: Long): Flow<List<Workout>> = observe { dao.observeWorkoutsWith(exerciseId, it) }

    suspend fun deleteWorkout(id: Long) =
        dao.deleteWorkout(id, users.observeCurrentUser().filterNotNull().first().id)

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
            imagePath = row.images.minByOrNull { it.frameNo }?.path,
            restSeconds = row.workoutExercise.restSeconds,
            note = row.workoutExercise.note?.ifBlank { null },
        )
    },
    bodyWeightKg = bodyWeightKg,
)
