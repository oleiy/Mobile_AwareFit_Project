package pl.hedrzak.awarefit.data

import androidx.room.withTransaction

class UserRepository(private val database: AppDatabase) {
    private val dao = database.userDao()

    /** Zalogowany użytkownik; przy pierwszym uruchomieniu tworzy gościa. */
    suspend fun ensureCurrentUser(): User = database.withTransaction {
        dao.currentUser() ?: run {
            val guest = dao.guest() ?: User(isGuest = true, createdAt = System.currentTimeMillis())
                .let { it.copy(id = dao.insert(it)) }
            dao.insert(UserSettings(userId = guest.id))
            dao.setState(AppState(currentUserId = guest.id))
            guest
        }
    }
}
