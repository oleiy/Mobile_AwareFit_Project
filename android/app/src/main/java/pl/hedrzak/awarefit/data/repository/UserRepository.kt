package pl.hedrzak.awarefit.data.repository

import androidx.room.withTransaction
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.db.entity.AppStateEntity
import pl.hedrzak.awarefit.data.db.entity.UserEntity
import pl.hedrzak.awarefit.data.db.entity.UserSettingsEntity
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.domain.model.AppTheme
import pl.hedrzak.awarefit.domain.model.Gender
import pl.hedrzak.awarefit.domain.model.User
import pl.hedrzak.awarefit.domain.model.UserSettings
import pl.hedrzak.awarefit.domain.validation.EmailError
import pl.hedrzak.awarefit.domain.validation.UsernameError
import pl.hedrzak.awarefit.domain.validation.emailError
import pl.hedrzak.awarefit.domain.validation.hashPassword
import pl.hedrzak.awarefit.domain.validation.isPasswordCorrect
import pl.hedrzak.awarefit.domain.validation.isSameName
import pl.hedrzak.awarefit.domain.validation.usernameError

/** Oba pola puste = zapisano. */
data class ProfileSaveResult(val usernameError: UsernameError? = null, val emailError: EmailError? = null) {
    val isSaved: Boolean get() = usernameError == null && emailError == null
}

/** Konta na tym urządzeniu i to, kto z nich teraz korzysta. */
class UserRepository(
    private val database: AppDatabase,
    private val photos: ProfilePhotos,
    private val exercisePhotos: ExercisePhotos,
) {
    private val dao = database.userDao()
    private val exerciseDao = database.exerciseDao()

    /** Puste = nikt nie jest zalogowany. */
    fun observeCurrentUser(): Flow<User?> = dao.observeCurrentUser().map { it?.toModel() }.distinctUntilChanged()

    /** Osobno, bo zdjęcie leży w pliku, a sam użytkownik jest potrzebny przy prawie każdym zapytaniu. */
    fun observeCurrentUserWithPhoto(): Flow<User?> =
        combine(observeCurrentUser(), photos.changes) { user, _ -> user?.copy(photoPath = photos.find(user.id)) }
            .distinctUntilChanged()

    /**
     * Wywoływane przy starcie aplikacji. Nowe uruchomienie ([isNewLaunch]) kończy logowanie bez
     * „Pozostań zalogowany”; powrót po zamknięciu przez system nie. Zwraca, czy ktoś jest zalogowany.
     */
    suspend fun restoreLogin(isNewLaunch: Boolean): Boolean = database.withTransaction {
        // Gość musi powstać przed pierwszym kontem, bo ma zarezerwowany numer 1.
        if (!dao.hasUser(UserEntity.GUEST_ID)) createGuest()
        val state = dao.getAppState()
        if (isNewLaunch && state?.isLoginRemembered == false) logOut()
        dao.getAppState()?.currentUserId != null
    }

    suspend fun enterAsGuest() = database.withTransaction {
        if (!dao.hasUser(UserEntity.GUEST_ID)) createGuest()
        setLogin(UserEntity.GUEST_ID)
    }

    /**
     * Nie wraca do trybu gościa: kto ma dalej korzystać, wybiera się na ekranie powitalnym.
     * Stoper staje, bo bez logowania nie da się go już zatrzymać.
     */
    suspend fun logOut() = database.withTransaction {
        dao.getAppState()?.currentUserId?.let { database.sessionDao().pauseTimer(it) }
        setLogin(null)
    }

    /** Reszta wiersza, czyli motyw, należy do telefonu, a nie do konta. */
    private suspend fun setLogin(userId: Long?, isRemembered: Boolean = true) = database.withTransaction {
        val state = dao.getAppState() ?: AppStateEntity(currentUserId = null)
        dao.setAppState(state.copy(currentUserId = userId, isLoginRemembered = isRemembered))
    }

    /** Zwraca false przy złej nazwie albo haśle; nie mówi, które z nich się nie zgadza. */
    suspend fun logIn(username: String, password: String, isRemembered: Boolean): Boolean {
        val account = dao.getAccounts().find { it.username.orEmpty().isSameName(username) } ?: return false
        if (!account.hasPassword(password)) return false
        setLogin(account.id, isRemembered)
        return true
    }

    /** Tworzy konto i od razu na nie loguje. Hasło sprawdza ekran; tu zostaje z niego tylko skrót. */
    suspend fun register(username: String, password: String): UsernameError? {
        getUsernameError(username, id = null)?.let { return it }
        val hash = withContext(Dispatchers.Default) { hashPassword(password) }
        return database.withTransaction {
            val error = getUsernameError(username, id = null)
            if (error == null) {
                if (!dao.hasUser(UserEntity.GUEST_ID)) createGuest()
                val id = dao.insertUser(
                    UserEntity(
                        isGuest = false,
                        username = username.trim(),
                        passwordHash = hash,
                        createdAt = System.currentTimeMillis(),
                    ),
                )
                dao.insertSettings(UserSettingsEntity(userId = id))
                setLogin(id)
            }
            error
        }
    }

    /** [id] = konto, którego własna nazwa nie jest powtórką. */
    suspend fun getUsernameError(username: String, id: Long?): UsernameError? =
        usernameError(username, dao.getAccounts().filter { it.id != id }.mapNotNull { it.username })

    suspend fun getEmailError(email: String, id: Long): EmailError? =
        emailError(email, dao.getAccounts().filter { it.id != id }.mapNotNull { it.email })

    /** Puste pola zapisuje jako brak danych. */
    suspend fun saveProfile(profile: User): ProfileSaveResult = database.withTransaction {
        val username = profile.username.orEmpty()
        val email = profile.email.orEmpty()
        val result = ProfileSaveResult(getUsernameError(username, profile.id), getEmailError(email, profile.id))
        val account = dao.getAccounts().find { it.id == profile.id }
        if (result.isSaved && account != null) {
            dao.updateUser(
                account.copy(
                    username = username.trim(),
                    email = email.trimToNull(),
                    firstName = profile.firstName.trimToNull(),
                    lastName = profile.lastName.trimToNull(),
                    gender = profile.gender?.code,
                    birthDate = profile.birthDate?.toString(),
                ),
            )
        }
        result
    }

    /** Usuwa zalogowane konto ze wszystkimi danymi (F-90). Zwraca false i nic nie zmienia przy złym haśle. */
    suspend fun deleteAccount(password: String): Boolean {
        val id = observeCurrentUser().first()?.id
        val account = dao.getAccounts().find { it.id == id } ?: return false
        if (!account.hasPassword(password)) return false
        val exercisePhotoPaths = exerciseDao.getPhotoPaths(account.id)
        dao.deleteAccount(account.id)
        photos.delete(account.id)
        exercisePhotos.delete(exercisePhotoPaths)
        return true
    }

    /** Ustawienia zalogowanego użytkownika albo gościa. */
    fun observeSettings(): Flow<UserSettings> = dao.observeSettings().map { row ->
        if (row == null) {
            UserSettings()
        } else {
            UserSettings(
                weeklyGoal = row.weeklyGoal,
                isRestSignalEnabled = row.isRestSignalEnabled,
                isNotificationsEnabled = row.isNotificationsEnabled,
                reminderTime = LocalTime.ofSecondOfDay(row.workoutReminderMinutes * 60L),
                isReminderEnabled = row.isWorkoutReminderEnabled,
                plates = row.availablePlates.split(",").mapNotNull { it.toDoubleOrNull() }.toSet(),
                barKg = row.barKg,
            )
        }
    }.distinctUntilChanged()

    /** Wspólny dla wszystkich kont na telefonie; przed pierwszym wejściem do aplikacji ciemny. */
    fun observeTheme(): Flow<AppTheme> = dao.observeTheme()
        .map { code -> AppTheme.entries.find { it.code == code } ?: AppTheme.DARK }
        .distinctUntilChanged()

    suspend fun setTheme(theme: AppTheme) = dao.setTheme(theme.code)

    suspend fun setWeeklyGoal(goal: Int) = dao.setWeeklyGoal(goal)

    suspend fun setRestSignalEnabled(isEnabled: Boolean) = dao.setRestSignalEnabled(isEnabled)

    suspend fun setNotificationsEnabled(isEnabled: Boolean) = dao.setNotificationsEnabled(isEnabled)

    suspend fun setReminderEnabled(isEnabled: Boolean) = dao.setWorkoutReminderEnabled(isEnabled)

    suspend fun setReminderTime(time: LocalTime) = dao.setWorkoutReminderMinutes(time.hour * 60 + time.minute)

    suspend fun setPlates(plates: Set<Double>) = dao.setAvailablePlates(plates.sortedDescending().joinToString(","))

    suspend fun setBarKg(kilograms: Int) = dao.setBarKg(kilograms)

    private suspend fun UserEntity.hasPassword(password: String) =
        withContext(Dispatchers.Default) { isPasswordCorrect(password, passwordHash.orEmpty()) }

    private suspend fun createGuest() {
        dao.insertUser(UserEntity(id = UserEntity.GUEST_ID, isGuest = true, createdAt = System.currentTimeMillis()))
        dao.insertSettings(UserSettingsEntity(userId = UserEntity.GUEST_ID))
    }
}

private fun String?.trimToNull() = this?.trim()?.ifEmpty { null }

private fun UserEntity.toModel() = User(
    id = id,
    isGuest = isGuest,
    username = username,
    email = email,
    firstName = firstName,
    lastName = lastName,
    gender = Gender.entries.find { it.code == gender },
    birthDate = birthDate?.let(LocalDate::parse),
)
