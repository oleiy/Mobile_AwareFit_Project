package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.AppStateEntity
import pl.hedrzak.awarefit.data.db.entity.UserEntity
import pl.hedrzak.awarefit.data.db.entity.UserSettingsEntity

@Dao
interface UserDao {
    @Query("SELECT u.* FROM app_state s JOIN user u ON u.id = s.current_user_id")
    fun observeCurrentUser(): Flow<UserEntity?>

    @Query("SELECT current_user_id FROM app_state")
    suspend fun getCurrentUserId(): Long?

    @Query("SELECT EXISTS (SELECT 1 FROM user WHERE id = :id)")
    suspend fun hasUser(id: Long): Boolean

    @Insert
    suspend fun insertUser(user: UserEntity): Long

    @Insert
    suspend fun insertSettings(settings: UserSettingsEntity)

    @Upsert
    suspend fun setAppState(state: AppStateEntity)
}
