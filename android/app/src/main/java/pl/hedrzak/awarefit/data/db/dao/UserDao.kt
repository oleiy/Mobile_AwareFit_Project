package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.AppStateEntity
import pl.hedrzak.awarefit.data.db.entity.UserEntity
import pl.hedrzak.awarefit.data.db.entity.UserSettingsEntity

private const val CURRENT_USER = "(SELECT current_user_id FROM app_state)"

@Dao
interface UserDao {
    @Query("SELECT u.* FROM app_state s JOIN user u ON u.id = s.current_user_id")
    fun observeCurrentUser(): Flow<UserEntity?>

    @Query("SELECT * FROM app_state")
    suspend fun getAppState(): AppStateEntity?

    @Query("SELECT EXISTS (SELECT 1 FROM user WHERE id = :id)")
    suspend fun hasUser(id: Long): Boolean

    /** Bez gościa. */
    @Query("SELECT * FROM user WHERE is_guest = 0")
    suspend fun getAccounts(): List<UserEntity>

    @Insert
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    /** Resztę danych konta usuwa baza; gościa nie da się usunąć. */
    @Query("DELETE FROM user WHERE id = :id AND is_guest = 0")
    suspend fun deleteAccount(id: Long)

    @Insert
    suspend fun insertSettings(settings: UserSettingsEntity)

    @Query("SELECT x.* FROM app_state s JOIN user_settings x ON x.user_id = s.current_user_id")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("UPDATE user_settings SET weekly_goal = :goal WHERE user_id = $CURRENT_USER")
    suspend fun setWeeklyGoal(goal: Int)

    @Query("UPDATE user_settings SET is_rest_signal_enabled = :isEnabled WHERE user_id = $CURRENT_USER")
    suspend fun setRestSignalEnabled(isEnabled: Boolean)

    @Query("UPDATE user_settings SET is_notifications_enabled = :isEnabled WHERE user_id = $CURRENT_USER")
    suspend fun setNotificationsEnabled(isEnabled: Boolean)

    @Query("UPDATE user_settings SET is_workout_reminder_enabled = :isEnabled WHERE user_id = $CURRENT_USER")
    suspend fun setWorkoutReminderEnabled(isEnabled: Boolean)

    @Query("UPDATE user_settings SET workout_reminder_minutes = :minutes WHERE user_id = $CURRENT_USER")
    suspend fun setWorkoutReminderMinutes(minutes: Int)

    @Query("UPDATE user_settings SET available_plates = :plates WHERE user_id = $CURRENT_USER")
    suspend fun setAvailablePlates(plates: String)

    @Query("UPDATE user_settings SET bar_kg = :kilograms WHERE user_id = $CURRENT_USER")
    suspend fun setBarKg(kilograms: Int)

    @Query("SELECT theme FROM app_state")
    fun observeTheme(): Flow<String?>

    @Query("UPDATE app_state SET theme = :theme")
    suspend fun setTheme(theme: String)

    @Upsert
    suspend fun setAppState(state: AppStateEntity)
}
