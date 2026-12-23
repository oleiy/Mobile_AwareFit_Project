package pl.hedrzak.awarefit.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserDao {
    @Query("SELECT u.* FROM app_state s JOIN user u ON u.id = s.current_user_id WHERE s.id = 1")
    suspend fun currentUser(): User?

    @Query("SELECT * FROM user WHERE is_guest = 1 LIMIT 1")
    suspend fun guest(): User?

    @Insert
    suspend fun insert(user: User): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(settings: UserSettings)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setState(state: AppState)
}
