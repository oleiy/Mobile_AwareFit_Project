package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.entity.UserEntity
import pl.hedrzak.awarefit.domain.model.GuestData
import pl.hedrzak.awarefit.domain.validation.movedSystemNames

private const val GUEST = UserEntity.GUEST_ID

/** Dane, które powstały bez konta, i przeniesienie ich na zalogowane konto (F-06, F-07). */
class GuestDataRepository(private val database: AppDatabase, private val users: UserRepository) {
    private val dao = database.guestDataDao()
    private val planDao = database.planDao()
    private val sessionDao = database.sessionDao()

    fun observeGuestData(): Flow<GuestData> = dao.observeCount(GUEST).map {
        GuestData(it.workoutCount, it.systemCount, it.planCount, it.exerciseCount, it.measurementCount)
    }

    suspend fun getGuestData(): GuestData = observeGuestData().first()

    /**
     * Dopisuje dane gościa do konta, niczego na nim nie nadpisując. Wszystko w jednej transakcji: przenosi się
     * całość albo nic. Zwraca false i nic nie zmienia, gdy trening trwa i u gościa, i na koncie, bo konto może
     * mieć tylko jeden.
     */
    suspend fun moveToAccount(): Boolean {
        val account = users.observeCurrentUser().first()?.takeIf { !it.isGuest }?.id ?: return false
        return database.withTransaction {
            if (sessionDao.getActiveWorkoutId(GUEST) != null && sessionDao.getActiveWorkoutId(account) != null) {
                return@withTransaction false
            }
            val accountSystems = planDao.getSystems(account)
            val firstPosition = planDao.getNextPlanPosition(account)
            val guestSystems = planDao.getSystems(GUEST)
            val names = movedSystemNames(guestSystems.map { it.name }, accountSystems.map { it.name })
            guestSystems.zip(names).forEach { (system, name) -> dao.moveSystem(system.id, name, account) }
            dao.movePlans(GUEST, account, firstPosition)
            // Puste konto pokazuje w zakładce Trening to samo, co przed chwilą gość.
            if (accountSystems.isEmpty() && firstPosition == 0) {
                planDao.setSelectedSystemId(account, dao.getSelectedSystemId(GUEST))
            }
            planDao.setSelectedSystemId(GUEST, null)

            dao.moveExercises(GUEST, account)
            dao.moveWorkouts(GUEST, account)
            dao.moveSession(GUEST, account)
            dao.moveMeasurements(GUEST, account)
            dao.movePreferences(GUEST, account)
            dao.deletePreferences(GUEST)
            dao.moveNotifications(GUEST, account)
            dao.deleteNotifications(GUEST)
            true
        }
    }
}
