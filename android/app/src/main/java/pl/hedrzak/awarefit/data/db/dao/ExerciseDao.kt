package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.AttributionEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseFunctionEntity
import pl.hedrzak.awarefit.data.db.entity.ExerciseMuscleEntity
import pl.hedrzak.awarefit.data.db.entity.MuscleGroupEntity

data class ExerciseRow(
    val id: Long,
    val name: String,
    val pattern: String,
    val isHome: Boolean,
    val isArchived: Boolean,
    val imagePath: String?,
)

data class ExerciseMuscleRow(
    val exerciseId: Long,
    val groupId: Long,
    val groupName: String,
    val muscleName: String,
    val weight: Double,
    /** Ile mięśni ma partia: przy jednym wystarczy nazwa partii. */
    val musclesInGroup: Int,
)

/** Waga partii w ćwiczeniu; z kilku mięśni partii (barki) liczy się największa (W-6). */
data class GroupWeightRow(val exerciseId: Long, val groupId: Long, val weight: Double)

data class ExerciseFunctionRow(val exerciseId: Long, val functionId: Long)

/** Mięsień do wyboru we własnym ćwiczeniu. */
data class MuscleRow(
    val id: Long,
    val groupId: Long,
    val groupName: String,
    val muscleName: String,
    val musclesInGroup: Int,
    val code: String,
    val isLowerBody: Boolean,
)

data class OwnFunctionRow(val id: Long, val muscleId: Long, val groupId: Long, val name: String)

data class MuscleFunctionRow(val id: Long, val groupId: Long, val name: String)

data class ExerciseTextRow(
    val name: String,
    val logTypeId: Long,
    val pattern: String,
    val instruction: String?,
    val tip: String?,
    val photoPath: String?,
)

private const val VISIBLE = "(e.owner_user_id IS NULL OR e.owner_user_id = :userId)"

@Dao
interface ExerciseDao {
    @Query(
        """
        SELECT e.id, e.name_pl AS name, p.code AS pattern, e.is_home AS isHome, e.is_archived AS isArchived,
            COALESCE(
                (SELECT i.path FROM exercise_image i WHERE i.exercise_id = e.id ORDER BY i.frame_no LIMIT 1),
                e.photo_path
            ) AS imagePath
        FROM exercise e JOIN movement_pattern p ON p.id = e.movement_pattern_id
        WHERE $VISIBLE
        """,
    )
    fun observeExercises(userId: Long): Flow<List<ExerciseRow>>

    @Query(
        """
        SELECT em.exercise_id AS exerciseId, g.id AS groupId, g.name_pl AS groupName, m.name_pl AS muscleName,
            em.weight, (SELECT COUNT(*) FROM muscle x WHERE x.group_id = g.id) AS musclesInGroup
        FROM exercise_muscle em
        JOIN muscle m ON m.id = em.muscle_id
        JOIN muscle_group g ON g.id = m.group_id
        JOIN exercise e ON e.id = em.exercise_id
        WHERE $VISIBLE
        ORDER BY m.sort_order
        """,
    )
    fun observeExerciseMuscles(userId: Long): Flow<List<ExerciseMuscleRow>>

    @Query(
        """
        SELECT ef.exercise_id AS exerciseId, ef.muscle_function_id AS functionId
        FROM exercise_function ef JOIN exercise e ON e.id = ef.exercise_id
        WHERE $VISIBLE
        ORDER BY ef.is_primary DESC, ef.muscle_function_id
        """,
    )
    fun observeExerciseFunctions(userId: Long): Flow<List<ExerciseFunctionRow>>

    /** Także zarchiwizowane ćwiczenia, bo zostają w historii. */
    @Query(
        """
        SELECT em.exercise_id AS exerciseId, m.group_id AS groupId, MAX(em.weight) AS weight
        FROM exercise_muscle em JOIN muscle m ON m.id = em.muscle_id
        GROUP BY em.exercise_id, m.group_id
        """,
    )
    fun observeGroupWeights(): Flow<List<GroupWeightRow>>

    @Query("SELECT exercise_id AS exerciseId, muscle_function_id AS functionId FROM exercise_function")
    fun observeAllExerciseFunctions(): Flow<List<ExerciseFunctionRow>>

    /** Ćwiczenia z zatwierdzoną serią, od ostatnio wykonywanego. */
    @Query(
        """
        SELECT we.exercise_id FROM workout_exercise we JOIN workout w ON w.id = we.workout_id
        WHERE w.owner_user_id = :userId
            AND EXISTS (SELECT 1 FROM workout_set s WHERE s.workout_exercise_id = we.id AND s.is_done = 1)
        GROUP BY we.exercise_id
        ORDER BY MAX(w.started_at) DESC, MIN(we.position)
        LIMIT :limit
        """,
    )
    fun observeRecentIds(userId: Long, limit: Int): Flow<List<Long>>

    @Query("SELECT * FROM muscle_group ORDER BY sort_order")
    fun observeGroups(): Flow<List<MuscleGroupEntity>>

    @Query(
        """
        SELECT f.id, m.group_id AS groupId, mv.name_pl AS name
        FROM muscle_function f
        JOIN muscle m ON m.id = f.muscle_id
        JOIN movement mv ON mv.id = f.movement_id
        WHERE f.in_awarefit = 1
        ORDER BY m.sort_order, f.id
        """,
    )
    fun observeFunctions(): Flow<List<MuscleFunctionRow>>

    @Query(
        """
        SELECT e.name_pl AS name, e.log_type_id AS logTypeId, p.code AS pattern, e.instruction, e.tip,
            e.photo_path AS photoPath
        FROM exercise e JOIN movement_pattern p ON p.id = e.movement_pattern_id
        WHERE e.id = :id AND (e.owner_user_id IS NULL OR e.owner_user_id = :userId)
        """,
    )
    suspend fun getText(id: Long, userId: Long): ExerciseTextRow?

    @Query(
        """
        SELECT em.exercise_id AS exerciseId, g.id AS groupId, g.name_pl AS groupName, m.name_pl AS muscleName,
            em.weight, (SELECT COUNT(*) FROM muscle x WHERE x.group_id = g.id) AS musclesInGroup
        FROM exercise_muscle em
        JOIN muscle m ON m.id = em.muscle_id
        JOIN muscle_group g ON g.id = m.group_id
        WHERE em.exercise_id = :id
        ORDER BY m.sort_order
        """,
    )
    suspend fun getMuscles(id: Long): List<ExerciseMuscleRow>

    @Query("SELECT path FROM exercise_image WHERE exercise_id = :id ORDER BY frame_no")
    suspend fun getImagePaths(id: Long): List<String>

    @Query(
        """
        SELECT m.id, g.id AS groupId, g.name_pl AS groupName, m.name_pl AS muscleName,
            (SELECT COUNT(*) FROM muscle x WHERE x.group_id = g.id) AS musclesInGroup,
            m.code, g.is_lower_body AS isLowerBody
        FROM muscle m JOIN muscle_group g ON g.id = m.group_id
        ORDER BY g.sort_order, m.sort_order
        """,
    )
    suspend fun getAllMuscles(): List<MuscleRow>

    @Query(
        """
        SELECT f.id, f.muscle_id AS muscleId, m.group_id AS groupId, mv.name_pl AS name
        FROM muscle_function f
        JOIN muscle m ON m.id = f.muscle_id
        JOIN movement mv ON mv.id = f.movement_id
        WHERE f.in_awarefit = 1
        ORDER BY f.id
        """,
    )
    suspend fun getFunctionsByMuscle(): List<OwnFunctionRow>

    // Własne ćwiczenia

    @Query("SELECT * FROM exercise WHERE id = :id AND owner_user_id = :userId")
    suspend fun getOwn(id: Long, userId: Long): ExerciseEntity?

    @Query("SELECT * FROM exercise_muscle WHERE exercise_id = :id")
    suspend fun getOwnMuscles(id: Long): List<ExerciseMuscleEntity>

    @Query("SELECT muscle_function_id FROM exercise_function WHERE exercise_id = :id")
    suspend fun getOwnFunctionIds(id: Long): List<Long>

    /** W treningu, także trwającym, albo w planie. */
    @Query(
        """
        SELECT EXISTS (SELECT 1 FROM workout_exercise WHERE exercise_id = :id)
            OR EXISTS (SELECT 1 FROM plan_exercise WHERE exercise_id = :id)
        """,
    )
    suspend fun isUsed(id: Long): Boolean

    @Query("SELECT MAX(id) FROM exercise WHERE owner_user_id IS NOT NULL")
    suspend fun getLastOwnId(): Long?

    @Query("SELECT id FROM movement_pattern WHERE code = :code")
    suspend fun getPatternId(code: String): Long

    @Query("SELECT id FROM equipment WHERE code = :code")
    suspend fun getEquipmentId(code: String): Long

    @Query("SELECT e.id FROM exercise e JOIN equipment q ON q.id = e.equipment_id WHERE q.code = :code")
    suspend fun getIdsByEquipment(code: String): List<Long>

    @Insert
    suspend fun insertExercise(exercise: ExerciseEntity)

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("DELETE FROM exercise WHERE id = :id AND owner_user_id = :userId")
    suspend fun deleteOwn(id: Long, userId: Long)

    @Insert
    suspend fun insertMuscles(muscles: List<ExerciseMuscleEntity>)

    @Query("DELETE FROM exercise_muscle WHERE exercise_id = :id")
    suspend fun deleteMuscles(id: Long)

    @Insert
    suspend fun insertFunctions(functions: List<ExerciseFunctionEntity>)

    @Query("DELETE FROM exercise_function WHERE exercise_id = :id")
    suspend fun deleteFunctions(id: Long)

    @Query("SELECT photo_path FROM exercise WHERE owner_user_id = :userId AND photo_path IS NOT NULL")
    suspend fun getPhotoPaths(userId: Long): List<String>

    @Query("SELECT * FROM attribution ORDER BY id")
    suspend fun getAttributions(): List<AttributionEntity>
}
