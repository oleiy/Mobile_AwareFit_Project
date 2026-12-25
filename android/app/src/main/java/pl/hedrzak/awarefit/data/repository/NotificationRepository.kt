package pl.hedrzak.awarefit.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.entity.NotificationEntity
import pl.hedrzak.awarefit.domain.calc.workoutEvents
import pl.hedrzak.awarefit.domain.model.AppNotification
import pl.hedrzak.awarefit.domain.model.NotificationType

/** Lista pod dzwonkiem. Powstaje przy zapisie treningu i nie zmienia się po jego edycji. */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationRepository(
    database: AppDatabase,
    private val users: UserRepository,
    private val workouts: WorkoutRepository,
) {
    private val dao = database.notificationDao()

    /** Od najnowszego. */
    fun observeAll(): Flow<List<AppNotification>> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { dao.observeAll(it.id) }
            .map { rows -> rows.mapNotNull { it.toModel() } }

    fun observeUnreadCount(): Flow<Int> =
        users.observeCurrentUser().filterNotNull().flatMapLatest { dao.observeUnreadCount(it.id) }

    suspend fun markAllRead() = dao.markAllRead(getUserId(), System.currentTimeMillis())

    /** Wywoływane po zapisaniu treningu do historii. */
    suspend fun onWorkoutSaved(workoutId: Long) {
        val userId = getUserId()
        val goal = users.observeSettings().first().weeklyGoal
        val history = workouts.observeHistory().first()
        val events = withContext(Dispatchers.Default) { workoutEvents(workoutId, history, goal) }
        val now = System.currentTimeMillis()
        dao.insertNew(
            // Gratulacje zapisują się po treningu, więc na liście stoją nad nim.
            events.map {
                NotificationEntity(
                    ownerUserId = userId,
                    type = it.type.code,
                    eventKey = it.key,
                    title = it.subject,
                    body = it.recordCount.takeIf { count -> count > 0 }?.toString(),
                    workoutId = it.workoutId,
                    createdAt = now,
                )
            },
        )
    }

    private suspend fun getUserId(): Long = users.observeCurrentUser().filterNotNull().first().id
}

private fun NotificationEntity.toModel(): AppNotification? {
    val type = NotificationType.entries.find { it.code == type } ?: return null
    return AppNotification(id, type, title, body?.toIntOrNull() ?: 0, workoutId, createdAt, isRead = readAt != null)
}
