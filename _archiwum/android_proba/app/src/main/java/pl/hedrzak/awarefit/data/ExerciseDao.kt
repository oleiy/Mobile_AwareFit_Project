package pl.hedrzak.awarefit.data

import androidx.room.Dao
import androidx.room.Query

data class ExerciseRow(val id: Long, val namePl: String, val isCardio: Boolean)
data class MuscleLink(val exerciseId: Long, val muscleId: Long, val weight: Double, val regionName: String?)
data class FunctionLink(val exerciseId: Long, val muscleId: Long, val name: String, val isPrimary: Boolean)
/** Czego dotyczy wpis o źródle rysunku. */
data class AttributionUse(val attributionId: Long, val name: String)
data class MuscleRow(val id: Long, val code: String, val namePl: String, val imagePath: String?)

@Dao
interface ExerciseDao {
    @Query(
        """
        SELECT e.id AS id, e.name_pl AS namePl, (p.code = 'cardio') AS isCardio
        FROM exercise e JOIN movement_pattern p ON p.id = e.movement_pattern_id
        WHERE e.is_archived = 0 AND (e.owner_user_id IS NULL OR e.owner_user_id = :userId)
        """,
    )
    suspend fun exercises(userId: Long): List<ExerciseRow>

    @Query(
        """
        SELECT em.exercise_id AS exerciseId, em.muscle_id AS muscleId, em.weight AS weight, r.name_pl AS regionName
        FROM exercise_muscle em LEFT JOIN muscle_region r ON r.id = em.region_id
        """,
    )
    suspend fun muscleLinks(): List<MuscleLink>

    @Query(
        """
        SELECT ef.exercise_id AS exerciseId, f.muscle_id AS muscleId, m.name_pl AS name, ef.is_primary AS isPrimary
        FROM exercise_function ef
        JOIN muscle_function f ON f.id = ef.muscle_function_id
        JOIN movement m ON m.id = f.movement_id
        WHERE f.in_awarefit = 1
        """,
    )
    suspend fun functionLinks(): List<FunctionLink>

    @Query("SELECT id, code, name_pl AS namePl, image_path AS imagePath FROM muscle ORDER BY sort_order")
    suspend fun muscles(): List<MuscleRow>

    @Query(
        """
        SELECT we.exercise_id FROM workout_exercise we JOIN workout w ON w.id = we.workout_id
        WHERE w.owner_user_id = :userId AND w.status = 'SAVED'
        GROUP BY we.exercise_id ORDER BY MAX(w.started_at) DESC LIMIT 5
        """,
    )
    suspend fun recentlyUsed(userId: Long): List<Long>

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun exercise(id: Long): Exercise?

    @Query("SELECT path FROM exercise_image WHERE exercise_id = :id ORDER BY frame_no")
    suspend fun imagePaths(id: Long): List<String>

    @Query("SELECT * FROM attribution ORDER BY author, id")
    suspend fun attributions(): List<Attribution>

    @Query(
        """
        SELECT DISTINCT i.attribution_id AS attributionId, e.name_pl AS name
        FROM exercise_image i JOIN exercise e ON e.id = i.exercise_id
        UNION
        SELECT attribution_id, 'Sylwetka: ' || name_pl FROM muscle WHERE attribution_id IS NOT NULL
        ORDER BY 2
        """,
    )
    suspend fun attributionUses(): List<AttributionUse>
}
