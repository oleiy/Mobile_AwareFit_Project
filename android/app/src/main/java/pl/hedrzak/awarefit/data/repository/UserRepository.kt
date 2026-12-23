package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.entity.AppStateEntity
import pl.hedrzak.awarefit.data.db.entity.UserEntity
import pl.hedrzak.awarefit.data.db.entity.UserSettingsEntity
import pl.hedrzak.awarefit.domain.model.User

class UserRepository(private val database: AppDatabase) {
    private val dao = database.userDao()

    /** Puste = nikt nie jest zalogowany. */
    fun observeCurrentUser(): Flow<User?> =
        dao.observeCurrentUser().map { it?.let { user -> User(user.id, user.isGuest, user.username) } }

    /** Zostawia zalogowanego użytkownika, a gdy go nie ma, wchodzi jako gość (F-02). */
    suspend fun ensureSignedIn() = database.withTransaction {
        if (dao.getCurrentUserId() == null) {
            if (!dao.hasUser(UserEntity.GUEST_ID)) createGuest()
            dao.setAppState(AppStateEntity(currentUserId = UserEntity.GUEST_ID))
        }
    }

    private suspend fun createGuest() {
        dao.insertUser(UserEntity(id = UserEntity.GUEST_ID, isGuest = true, createdAt = System.currentTimeMillis()))
        dao.insertSettings(UserSettingsEntity(userId = UserEntity.GUEST_ID))
    }
}
