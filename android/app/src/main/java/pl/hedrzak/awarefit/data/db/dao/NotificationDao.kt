package pl.hedrzak.awarefit.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.hedrzak.awarefit.data.db.entity.NotificationEntity

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notification WHERE owner_user_id = :userId ORDER BY created_at DESC, id DESC")
    fun observeAll(userId: Long): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notification WHERE owner_user_id = :userId AND read_at IS NULL")
    fun observeUnreadCount(userId: Long): Flow<Int>

    /** Zdarzenie, które już jest na liście, zostaje bez zmian. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(notifications: List<NotificationEntity>)

    @Query("UPDATE notification SET read_at = :readAt WHERE owner_user_id = :userId AND read_at IS NULL")
    suspend fun markAllRead(userId: Long, readAt: Long)
}
