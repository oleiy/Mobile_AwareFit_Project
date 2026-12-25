package pl.hedrzak.awarefit.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.ActiveSessionEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseImageEntity
import pl.hedrzak.awarefit.data.db.entity.ExercisePreferenceEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.WorkoutSetEntity

data class ExerciseHead(
    val id: Long,
    @ColumnInfo(name = "name_pl") val name: String,
    @ColumnInfo(name = "log_type_id") val logTypeId: Long,
    @ColumnInfo(name = "movement_pattern_id") val movementPatternId: Long,
    /** Zdjęcie własnego ćwiczenia; zastępuje rysunek. */
    @ColumnInfo(name = "photo_path") val photoPath: String?,
)

data class WorkoutExerciseWithSets(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(
        parentColumn = "exercise_id",
        entityColumn = "id",
        entity = ExerciseEntity::class,
        projection = ["id", "name_pl", "log_type_id", "movement_pattern_id", "photo_path"],
    )
    val exercise: ExerciseHead,
    @Relation(parentColumn = "exercise_id", entityColumn = "exercise_id")
    val images: List<ExerciseImageEntity>,
    @Relation(parentColumn = "id", entityColumn = "workout_exercise_id")
    val sets: List<WorkoutSetEntity>,
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(parentColumn = "id", entityColumn = "workout_id", entity = WorkoutExerciseEntity::class)
    val exercises: List<WorkoutExerciseWithSets>,
)

data class SessionWithWorkout(
    @Embedded val session: ActiveSessionEntity,
    @Relation(parentColumn = "workout_id", entityColumn = "id", entity = WorkoutEntity::class)
    val workout: WorkoutWithExercises,
)

data class ExerciseGroupRow(val exerciseId: Long, val groupName: String)

data class PreviousSetRow(
    @ColumnInfo(name = "previous_exercise_id") val exerciseId: Long,
    @Embedded val set: WorkoutSetEntity,
)

data class ResultRow(
    val exerciseId: Long,
    val weightKg: Double?,
    val assistKg: Double?,
    val reps: Int?,
    val durationSeconds: Int?,
    val distanceM: Int?,
)

/**
 * Wykonane ćwiczenie jest dodane, gdy nie ma liczby serii z planu, a zamienione, gdy w jego miejscu planu stoi inne.
 * Samo puste `plan_exercise_id` nie wystarcza: tak wygląda też ćwiczenie usunięte z planu w trakcie treningu.
 */
private const val PLAN_CHANGES = """
    FROM workout_exercise we LEFT JOIN plan_exercise pe ON pe.id = we.plan_exercise_id
    WHERE (we.planned_set_count IS NULL OR pe.exercise_id != we.exercise_id)
        AND EXISTS (SELECT 1 FROM workout_set s WHERE s.workout_exercise_id = we.id AND s.is_done = 1)
"""

/** Zapytania trwającego treningu. */
@Dao
interface SessionDao {
    // Jedna transakcja, żeby ekran nigdy nie dostał ćwiczeń i serii z różnych chwil.
    @Transaction
    @Query("SELECT * FROM active_session WHERE user_id = :userId")
    fun observeSession(userId: Long): Flow<SessionWithWorkout?>

    @Query("SELECT * FROM active_session WHERE user_id = :userId")
    fun observeSessionRow(userId: Long): Flow<ActiveSessionEntity?>

    @Query("SELECT * FROM active_session WHERE user_id = :userId")
    suspend fun getSession(userId: Long): ActiveSessionEntity?

    @Update
    suspend fun updateSession(session: ActiveSessionEntity)

    @Query("SELECT duration_seconds FROM workout WHERE id = :workoutId")
    suspend fun getDurationSeconds(workoutId: Long): Long

    @Query("UPDATE workout SET duration_seconds = :durationSeconds WHERE id = :workoutId")
    suspend fun setDurationSeconds(workoutId: Long, durationSeconds: Long)

    @Query("UPDATE workout_exercise SET rest_seconds = :restSeconds WHERE id = :workoutExerciseId")
    suspend fun setRestSeconds(workoutExerciseId: Long, restSeconds: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setPreference(preference: ExercisePreferenceEntity)

    /**
     * Serie każdego ćwiczenia z treningu, wzięte z ostatniego zapisanego treningu, w którym wystąpiło.
     * Ten ostatni trening szukany jest raz na ćwiczenie, a nie przy każdym jego dawnym wystąpieniu.
     */
    @Query(
        """
        SELECT we.exercise_id AS previous_exercise_id, s.*
        FROM (
            SELECT e.exercise_id, (
                SELECT w.id FROM workout w
                JOIN workout_exercise x ON x.workout_id = w.id
                WHERE x.exercise_id = e.exercise_id AND w.owner_user_id = :userId AND w.id != :workoutId
                ORDER BY w.started_at DESC, w.id DESC LIMIT 1
            ) AS workout_id
            FROM (SELECT DISTINCT exercise_id FROM workout_exercise WHERE workout_id = :workoutId) e
        ) latest
        JOIN workout_exercise we ON we.workout_id = latest.workout_id AND we.exercise_id = latest.exercise_id
        JOIN workout_set s ON s.workout_exercise_id = we.id AND s.is_done = 1
        ORDER BY we.position, s.position
        """,
    )
    suspend fun getPreviousSets(userId: Long, workoutId: Long): List<PreviousSetRow>

    /**
     * Różne wyniki ćwiczeń z treningu we wszystkich wcześniejszych treningach, do wykrywania rekordów.
     * Decyduje data, bo można ją zmienić, a historia też liczy rekordy według dat.
     * Bez powtórek, bo zapytanie idzie po każdej zmianie w sesji.
     */
    @Query(
        """
        SELECT DISTINCT we.exercise_id AS exerciseId, s.weight_kg AS weightKg, s.assist_kg AS assistKg, s.reps,
            s.duration_seconds AS durationSeconds, s.distance_m AS distanceM
        FROM workout_exercise we
        JOIN workout w ON w.id = we.workout_id
        JOIN workout_set s ON s.workout_exercise_id = we.id AND s.is_done = 1
        JOIN workout self ON self.id = :workoutId
        WHERE w.owner_user_id = :userId
            AND (w.started_at < self.started_at OR w.started_at = self.started_at AND w.id < self.id)
            AND we.exercise_id IN (SELECT exercise_id FROM workout_exercise WHERE workout_id = :workoutId)
        """,
    )
    suspend fun getEarlierResults(userId: Long, workoutId: Long): List<ResultRow>

    /** Partie główne ćwiczeń z treningu. */
    @Query(
        """
        SELECT we.exercise_id AS exerciseId, g.name_pl AS groupName
        FROM workout_exercise we
        JOIN exercise_muscle em ON em.exercise_id = we.exercise_id AND em.weight = 1
        JOIN muscle m ON m.id = em.muscle_id
        JOIN muscle_group g ON g.id = m.group_id
        WHERE we.workout_id = :workoutId
        GROUP BY we.exercise_id, g.id
        ORDER BY g.sort_order
        """,
    )
    suspend fun getPrimaryGroups(workoutId: Long): List<ExerciseGroupRow>

    @Query("SELECT id FROM movement_pattern WHERE code = 'cardio'")
    suspend fun getCardioPatternId(): Long?

    /** Trening z planu, w którym poza pominiętymi ćwiczeniami nie ma już niezatwierdzonych serii. */
    @Query(
        """
        SELECT w.plan_name IS NOT NULL AND NOT EXISTS (
            SELECT 1 FROM workout_set s JOIN workout_exercise we ON we.id = s.workout_exercise_id
            WHERE we.workout_id = w.id AND we.is_skipped = 0 AND s.is_done = 0
        ) FROM workout w WHERE w.id = :workoutId
        """,
    )
    suspend fun isPlanDone(workoutId: Long): Boolean

    /** Nazwa planu, w którym można zapisać zamienione i dodane ćwiczenia; puste = nie ma czego albo gdzie zapisać. */
    @Query(
        """
        SELECT p.name FROM active_session a JOIN workout w ON w.id = a.workout_id JOIN plan p ON p.id = w.plan_id
        WHERE a.user_id = :userId AND EXISTS (SELECT 1 $PLAN_CHANGES AND we.workout_id = w.id)
        """,
    )
    fun observeChangedPlanName(userId: Long): Flow<String?>

    /** Ćwiczenia zamienione i dodane w treningu względem planu, tylko te z zatwierdzoną serią. */
    @Query("SELECT we.* $PLAN_CHANGES AND we.workout_id = :workoutId ORDER BY we.position")
    suspend fun getPlanChanges(workoutId: Long): List<WorkoutExerciseEntity>

    @Query("SELECT plan_id FROM workout WHERE id = :workoutId")
    suspend fun getPlanId(workoutId: Long): Long?

    @Query("SELECT workout_id FROM active_session WHERE user_id = :userId")
    suspend fun getActiveWorkoutId(userId: Long): Long?

    @Query(
        """
        SELECT weight_kg FROM measurement
        WHERE owner_user_id = :userId AND weight_kg IS NOT NULL AND measured_at <= :before
        ORDER BY measured_at DESC, id DESC LIMIT 1
        """,
    )
    suspend fun getBodyWeightKg(userId: Long, before: Long): Double?

    @Query("SELECT rest_seconds FROM plan_exercise WHERE id = :planExerciseId")
    suspend fun getPlanRestSeconds(planExerciseId: Long): Int?

    @Query("SELECT rest_seconds FROM exercise_preference WHERE user_id = :userId AND exercise_id = :exerciseId")
    suspend fun getPreferredRestSeconds(userId: Long, exerciseId: Long): Int?

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert
    suspend fun insertSession(session: ActiveSessionEntity)

    @Insert
    suspend fun insertExercise(exercise: WorkoutExerciseEntity): Long

    @Insert
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_exercise WHERE workout_id = :workoutId")
    suspend fun getNextExercisePosition(workoutId: Long): Int

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM workout_set WHERE workout_exercise_id = :workoutExerciseId")
    suspend fun getNextSetPosition(workoutExerciseId: Long): Int

    /** Tylko seria z trwającego treningu tego użytkownika. */
    @Query(
        """
        SELECT s.* FROM workout_set s
        JOIN workout_exercise we ON we.id = s.workout_exercise_id
        JOIN active_session a ON a.workout_id = we.workout_id
        WHERE s.id = :setId AND a.user_id = :userId
        """,
    )
    suspend fun getSet(setId: Long, userId: Long): WorkoutSetEntity?

    @Query(
        """
        SELECT e.log_type_id FROM workout_exercise we JOIN exercise e ON e.id = we.exercise_id
        WHERE we.id = :workoutExerciseId
        """,
    )
    suspend fun getLogTypeId(workoutExerciseId: Long): Long

    @Query("SELECT * FROM workout_exercise WHERE workout_id = :workoutId ORDER BY position")
    suspend fun getExercises(workoutId: Long): List<WorkoutExerciseEntity>

    @Query("SELECT id FROM workout_exercise WHERE workout_id = :workoutId ORDER BY position")
    suspend fun getExerciseIds(workoutId: Long): List<Long>

    @Query("SELECT id FROM workout_set WHERE workout_exercise_id = :workoutExerciseId ORDER BY position")
    suspend fun getSetIds(workoutExerciseId: Long): List<Long>

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Query("SELECT * FROM workout_exercise WHERE id = :workoutExerciseId")
    suspend fun getExercise(workoutExerciseId: Long): WorkoutExerciseEntity?

    @Query("SELECT log_type_id FROM exercise WHERE id = :exerciseId")
    suspend fun getExerciseLogTypeId(exerciseId: Long): Long

    @Query("SELECT * FROM workout_set WHERE workout_exercise_id = :workoutExerciseId ORDER BY position")
    suspend fun getSets(workoutExerciseId: Long): List<WorkoutSetEntity>

    @Update
    suspend fun updateExercise(exercise: WorkoutExerciseEntity)

    /** Razem z seriami. */
    @Query("DELETE FROM workout_exercise WHERE id = :workoutExerciseId")
    suspend fun deleteExercise(workoutExerciseId: Long)

    @Query("DELETE FROM workout_set WHERE id = :setId")
    suspend fun deleteSet(setId: Long)

    @Query("UPDATE workout_set SET position = :position WHERE id = :setId")
    suspend fun setSetPosition(setId: Long, position: Int)

    @Query("UPDATE workout_exercise SET position = :position WHERE id = :workoutExerciseId")
    suspend fun setExercisePosition(workoutExerciseId: Long, position: Int)

    @Query("UPDATE workout_exercise SET note = :note WHERE id = :workoutExerciseId")
    suspend fun setExerciseNote(workoutExerciseId: Long, note: String?)

    @Query("UPDATE workout_exercise SET is_skipped = :isSkipped WHERE id = :workoutExerciseId")
    suspend fun setSkipped(workoutExerciseId: Long, isSkipped: Boolean)

    @Query("UPDATE workout SET note = :note WHERE id = :workoutId")
    suspend fun setNote(workoutId: Long, note: String?)

    @Query("UPDATE workout SET title = :title WHERE id = :workoutId")
    suspend fun setTitle(workoutId: Long, title: String?)

    @Query("UPDATE workout SET title = :title, duration_seconds = :durationSeconds WHERE id = :workoutId")
    suspend fun finishWorkout(workoutId: Long, title: String, durationSeconds: Long)

    @Query(
        """
        DELETE FROM workout_set WHERE is_done = 0
            AND workout_exercise_id IN (SELECT id FROM workout_exercise WHERE workout_id = :workoutId)
        """,
    )
    suspend fun deletePendingSets(workoutId: Long)

    @Query(
        """
        DELETE FROM workout_exercise WHERE workout_id = :workoutId
            AND NOT EXISTS (SELECT 1 FROM workout_set s WHERE s.workout_exercise_id = workout_exercise.id)
        """,
    )
    suspend fun deleteEmptyExercises(workoutId: Long)

    @Query(
        """
        SELECT COUNT(*) FROM workout_set s JOIN workout_exercise we ON we.id = s.workout_exercise_id
        WHERE we.workout_id = :workoutId AND s.is_done = 1
        """,
    )
    suspend fun countDoneSets(workoutId: Long): Int

    @Query("DELETE FROM active_session WHERE user_id = :userId")
    suspend fun deleteSession(userId: Long)

    /** Razem z treningiem baza usuwa jego ćwiczenia, serie i sesję. */
    @Query("DELETE FROM workout WHERE id = :workoutId")
    suspend fun deleteWorkout(workoutId: Long)
}
