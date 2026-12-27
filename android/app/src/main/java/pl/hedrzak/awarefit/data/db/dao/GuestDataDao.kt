package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class GuestDataRow(
    val workoutCount: Int,
    val systemCount: Int,
    val planCount: Int,
    val exerciseCount: Int,
    val measurementCount: Int,
)

/** Zmiana właściciela danych. Każde zapytanie rusza tylko wiersze użytkownika [from]. */
@Dao
interface GuestDataDao {
    @Query(
        """
        SELECT (SELECT COUNT(*) FROM workout WHERE owner_user_id = :userId) AS workoutCount,
            (SELECT COUNT(*) FROM training_system WHERE owner_user_id = :userId) AS systemCount,
            (SELECT COUNT(*) FROM plan WHERE owner_user_id = :userId) AS planCount,
            (SELECT COUNT(*) FROM exercise WHERE owner_user_id = :userId AND is_archived = 0) AS exerciseCount,
            (SELECT COUNT(*) FROM measurement WHERE owner_user_id = :userId) AS measurementCount
        """,
    )
    fun observeCount(userId: Long): Flow<GuestDataRow>

    /** Nazwa i właściciel naraz, bo baza pilnuje, żeby nazwa była jedyna u właściciela. */
    @Query("UPDATE training_system SET owner_user_id = :to, name = :name WHERE id = :systemId")
    suspend fun moveSystem(systemId: Long, name: String, to: Long)

    /** Plany gościa stają za planami konta, w tej samej kolejności. */
    @Query("UPDATE plan SET owner_user_id = :to, position = position + :offset WHERE owner_user_id = :from")
    suspend fun movePlans(from: Long, to: Long, offset: Int)

    @Query("UPDATE workout SET owner_user_id = :to WHERE owner_user_id = :from")
    suspend fun moveWorkouts(from: Long, to: Long)

    @Query("UPDATE active_session SET user_id = :to WHERE user_id = :from")
    suspend fun moveSession(from: Long, to: Long)

    @Query("UPDATE measurement SET owner_user_id = :to WHERE owner_user_id = :from")
    suspend fun moveMeasurements(from: Long, to: Long)

    @Query("UPDATE exercise SET owner_user_id = :to WHERE owner_user_id = :from")
    suspend fun moveExercises(from: Long, to: Long)

    /** Przerwa ustawiona już na koncie ma pierwszeństwo. */
    @Query("UPDATE OR IGNORE exercise_preference SET user_id = :to WHERE user_id = :from")
    suspend fun movePreferences(from: Long, to: Long)

    @Query("DELETE FROM exercise_preference WHERE user_id = :userId")
    suspend fun deletePreferences(userId: Long)

    /** To samo zdarzenie nie może być na liście dwa razy. */
    @Query("UPDATE OR IGNORE notification SET owner_user_id = :to WHERE owner_user_id = :from")
    suspend fun moveNotifications(from: Long, to: Long)

    @Query("DELETE FROM notification WHERE owner_user_id = :userId")
    suspend fun deleteNotifications(userId: Long)

    @Query("SELECT selected_system_id FROM user_settings WHERE user_id = :userId")
    suspend fun getSelectedSystemId(userId: Long): Long?
}
