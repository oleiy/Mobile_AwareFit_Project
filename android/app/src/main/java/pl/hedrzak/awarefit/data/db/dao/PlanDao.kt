package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.PlanDayEntity
import pl.hedrzak.awarefit.data.db.entity.PlanEntity
import pl.hedrzak.awarefit.data.db.entity.PlanExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.PlanSetEntity
import pl.hedrzak.awarefit.data.db.entity.TrainingSystemEntity

data class PlanRow(
    val id: Long,
    val systemId: Long?,
    val name: String,
    val exerciseCount: Int,
    val setCount: Int,
)

data class PlanGroupRow(val planId: Long, val groupName: String)

data class PlanSummaryExerciseRow(
    val id: Long,
    val planId: Long,
    val exerciseId: Long,
    val name: String,
    val logTypeId: Long,
    /** Z planu albo domyślna użytkownika; puste = żadnej nie ustawiono. */
    val restSeconds: Int?,
)

/** Dane ćwiczenia potrzebne w edytorze planu. */
data class PlannedExerciseRow(
    val id: Long,
    val name: String,
    val logTypeId: Long,
    val isCardio: Boolean,
    val imagePath: String?,
    /** Domyślna przerwa użytkownika dla ćwiczenia. */
    val restSeconds: Int?,
)

@Dao
interface PlanDao {
    @Query("SELECT * FROM training_system WHERE owner_user_id = :userId ORDER BY created_at, id")
    fun observeSystems(userId: Long): Flow<List<TrainingSystemEntity>>

    @Query(
        """
        SELECT p.id, p.system_id AS systemId, p.name,
            (SELECT COUNT(*) FROM plan_exercise pe WHERE pe.plan_id = p.id) AS exerciseCount,
            (SELECT COUNT(*) FROM plan_set s JOIN plan_exercise pe ON pe.id = s.plan_exercise_id
                WHERE pe.plan_id = p.id) AS setCount
        FROM plan p WHERE p.owner_user_id = :userId ORDER BY p.position, p.id
        """,
    )
    fun observePlans(userId: Long): Flow<List<PlanRow>>

    @Query(
        """
        SELECT d.* FROM plan_day d JOIN plan p ON p.id = d.plan_id
        WHERE p.owner_user_id = :userId ORDER BY d.plan_id, d.weekday
        """,
    )
    fun observeDays(userId: Long): Flow<List<PlanDayEntity>>

    /** Partie główne planów, w kolejności ćwiczeń. */
    @Query(
        """
        SELECT pe.plan_id AS planId, g.name_pl AS groupName
        FROM plan_exercise pe
        JOIN plan p ON p.id = pe.plan_id
        JOIN exercise_muscle em ON em.exercise_id = pe.exercise_id AND em.weight = 1
        JOIN muscle m ON m.id = em.muscle_id
        JOIN muscle_group g ON g.id = m.group_id
        WHERE p.owner_user_id = :userId
        GROUP BY pe.plan_id, g.id
        ORDER BY MIN(pe.position), g.sort_order
        """,
    )
    fun observeGroups(userId: Long): Flow<List<PlanGroupRow>>

    @Query(
        """
        SELECT pe.id, pe.plan_id AS planId, pe.exercise_id AS exerciseId, e.name_pl AS name, e.log_type_id AS logTypeId,
            COALESCE(pe.rest_seconds, x.rest_seconds) AS restSeconds
        FROM plan_exercise pe
        JOIN plan p ON p.id = pe.plan_id
        JOIN exercise e ON e.id = pe.exercise_id
        LEFT JOIN exercise_preference x ON x.exercise_id = pe.exercise_id AND x.user_id = :userId
        WHERE p.owner_user_id = :userId ORDER BY pe.plan_id, pe.position
        """,
    )
    fun observeExercises(userId: Long): Flow<List<PlanSummaryExerciseRow>>

    @Query(
        """
        SELECT s.* FROM plan_set s
        JOIN plan_exercise pe ON pe.id = s.plan_exercise_id
        JOIN plan p ON p.id = pe.plan_id
        WHERE p.owner_user_id = :userId ORDER BY s.plan_exercise_id, s.position
        """,
    )
    fun observeSets(userId: Long): Flow<List<PlanSetEntity>>

    @Query("SELECT selected_system_id FROM user_settings WHERE user_id = :userId")
    fun observeSelectedSystemId(userId: Long): Flow<Long?>

    @Query("UPDATE user_settings SET selected_system_id = :systemId WHERE user_id = :userId")
    suspend fun setSelectedSystemId(userId: Long, systemId: Long?)

    @Query("SELECT * FROM training_system WHERE owner_user_id = :userId")
    suspend fun getSystems(userId: Long): List<TrainingSystemEntity>

    @Insert
    suspend fun insertSystem(system: TrainingSystemEntity): Long

    @Update
    suspend fun updateSystem(system: TrainingSystemEntity)

    @Query("DELETE FROM training_system WHERE id = :id AND owner_user_id = :userId")
    suspend fun deleteSystem(id: Long, userId: Long)

    @Query("SELECT * FROM plan WHERE id = :id AND owner_user_id = :userId")
    suspend fun getPlan(id: Long, userId: Long): PlanEntity?

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM plan WHERE owner_user_id = :userId")
    suspend fun getNextPlanPosition(userId: Long): Int

    @Insert
    suspend fun insertPlan(plan: PlanEntity): Long

    @Update
    suspend fun updatePlan(plan: PlanEntity)

    @Query("DELETE FROM plan WHERE id = :id AND owner_user_id = :userId")
    suspend fun deletePlan(id: Long, userId: Long)

    @Query("SELECT weekday FROM plan_day WHERE plan_id = :planId ORDER BY weekday")
    suspend fun getDays(planId: Long): List<Int>

    @Query("DELETE FROM plan_day WHERE plan_id = :planId")
    suspend fun deleteDays(planId: Long)

    @Insert
    suspend fun insertDays(days: List<PlanDayEntity>)

    @Query("SELECT * FROM plan_exercise WHERE plan_id = :planId ORDER BY position")
    suspend fun getExercises(planId: Long): List<PlanExerciseEntity>

    @Insert
    suspend fun insertExercise(exercise: PlanExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: PlanExerciseEntity)

    @Query("DELETE FROM plan_exercise WHERE id = :id")
    suspend fun deleteExercise(id: Long)

    @Query(
        """
        SELECT s.* FROM plan_set s JOIN plan_exercise pe ON pe.id = s.plan_exercise_id
        WHERE pe.plan_id = :planId ORDER BY s.position
        """,
    )
    suspend fun getSets(planId: Long): List<PlanSetEntity>

    @Insert
    suspend fun insertSet(set: PlanSetEntity): Long

    @Update
    suspend fun updateSet(set: PlanSetEntity)

    @Query("DELETE FROM plan_set WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query(
        """
        SELECT e.id, e.name_pl AS name, e.log_type_id AS logTypeId, p.code = 'cardio' AS isCardio,
            COALESCE(
                (SELECT i.path FROM exercise_image i WHERE i.exercise_id = e.id ORDER BY i.frame_no LIMIT 1),
                e.photo_path
            ) AS imagePath,
            (SELECT x.rest_seconds FROM exercise_preference x
                WHERE x.user_id = :userId AND x.exercise_id = e.id) AS restSeconds
        FROM exercise e JOIN movement_pattern p ON p.id = e.movement_pattern_id
        WHERE e.id IN (:ids) AND (e.owner_user_id IS NULL OR e.owner_user_id = :userId)
        """,
    )
    suspend fun getExerciseInfo(ids: List<Long>, userId: Long): List<PlannedExerciseRow>

    @Query(
        """
        SELECT em.exercise_id AS exerciseId, g.name_pl AS groupName
        FROM exercise_muscle em
        JOIN muscle m ON m.id = em.muscle_id
        JOIN muscle_group g ON g.id = m.group_id
        WHERE em.weight = 1 AND em.exercise_id IN (:ids)
        GROUP BY em.exercise_id, g.id
        ORDER BY g.sort_order
        """,
    )
    suspend fun getPrimaryGroups(ids: List<Long>): List<ExerciseGroupRow>
}
