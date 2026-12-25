package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.ExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseImageEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutSetEntity

data class SavedExerciseRow(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(
        parentColumn = "exercise_id",
        entityColumn = "id",
        entity = ExerciseEntity::class,
        projection = ["id", "name_pl", "log_type_id", "movement_pattern_id", "photo_path"],
    )
    val exercise: ExerciseHead,
    @Relation(parentColumn = "id", entityColumn = "workout_exercise_id")
    val sets: List<WorkoutSetEntity>,
    @Relation(parentColumn = "exercise_id", entityColumn = "exercise_id")
    val images: List<ExerciseImageEntity>,
)

data class SavedWorkoutRow(
    @Embedded val workout: WorkoutEntity,
    @Relation(parentColumn = "id", entityColumn = "workout_id", entity = WorkoutExerciseEntity::class)
    val exercises: List<SavedExerciseRow>,
)

data class BodyWeightRow(val measuredAt: Long, val weightKg: Double)

private const val SAVED =
    "w.owner_user_id = :userId AND NOT EXISTS (SELECT 1 FROM active_session a WHERE a.workout_id = w.id)"

/** Zapytania zapisanych treningów. Trwający trening do nich nie należy. */
@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT w.* FROM workout w WHERE $SAVED ORDER BY w.started_at DESC, w.id DESC")
    fun observeWorkouts(userId: Long): Flow<List<SavedWorkoutRow>>

    @Transaction
    @Query(
        """
        SELECT w.* FROM workout w WHERE $SAVED
            AND EXISTS (SELECT 1 FROM workout_exercise x WHERE x.workout_id = w.id AND x.exercise_id = :exerciseId)
        ORDER BY w.started_at DESC, w.id DESC
        """,
    )
    fun observeWorkoutsWith(exerciseId: Long, userId: Long): Flow<List<SavedWorkoutRow>>

    @Query("SELECT EXISTS (SELECT 1 FROM workout w WHERE $SAVED AND w.started_at >= :from AND w.started_at < :until)")
    suspend fun hasWorkoutBetween(userId: Long, from: Long, until: Long): Boolean

    /** Partie główne ćwiczeń, które użytkownik ma w treningach. */
    @Query(
        """
        SELECT em.exercise_id AS exerciseId, g.name_pl AS groupName
        FROM exercise_muscle em
        JOIN muscle m ON m.id = em.muscle_id
        JOIN muscle_group g ON g.id = m.group_id
        WHERE em.weight = 1 AND em.exercise_id IN (
            SELECT we.exercise_id FROM workout_exercise we
            JOIN workout w ON w.id = we.workout_id WHERE w.owner_user_id = :userId
        )
        GROUP BY em.exercise_id, g.id
        ORDER BY g.sort_order
        """,
    )
    suspend fun getPrimaryGroups(userId: Long): List<ExerciseGroupRow>

    /** Od najnowszego. */
    @Query(
        """
        SELECT measured_at AS measuredAt, weight_kg AS weightKg FROM measurement
        WHERE owner_user_id = :userId AND weight_kg IS NOT NULL ORDER BY measured_at DESC, id DESC
        """,
    )
    fun observeBodyWeights(userId: Long): Flow<List<BodyWeightRow>>

    /** Jeden trening użytkownika, także trwający. */
    @Transaction
    @Query("SELECT * FROM workout WHERE id = :workoutId AND owner_user_id = :userId")
    suspend fun getWorkout(workoutId: Long, userId: Long): SavedWorkoutRow?

    /** Ćwiczenie z dowolnego treningu użytkownika, także z trwającego. */
    @Query(
        """
        SELECT we.* FROM workout_exercise we JOIN workout w ON w.id = we.workout_id
        WHERE we.id = :workoutExerciseId AND w.owner_user_id = :userId
        """,
    )
    suspend fun getExercise(workoutExerciseId: Long, userId: Long): WorkoutExerciseEntity?

    /** Zwraca liczbę zmienionych wierszy; 0 = użytkownik nie ma takiego treningu. */
    @Query(
        """
        UPDATE workout SET title = :title, note = :note, started_at = :startedAt
        WHERE id = :workoutId AND owner_user_id = :userId
        """,
    )
    suspend fun updateWorkout(workoutId: Long, userId: Long, title: String, note: String?, startedAt: Long): Int

    /** Razem z treningiem baza usuwa jego ćwiczenia i serie. */
    @Query(
        """
        DELETE FROM workout WHERE id = :workoutId AND owner_user_id = :userId
            AND NOT EXISTS (SELECT 1 FROM active_session a WHERE a.workout_id = :workoutId)
        """,
    )
    suspend fun deleteWorkout(workoutId: Long, userId: Long)
}
