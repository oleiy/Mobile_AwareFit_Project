package pl.hedrzak.awarefit.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.NotificationRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.model.NotificationType
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.UserSettings
import pl.hedrzak.awarefit.reminder.WorkoutReminder

private const val FILE = "test-powiadomienia.db"

/** Lista pod dzwonkiem, przypomnienie o treningu i przejście starszej bazy na wersję 2. */
@RunWith(AndroidJUnit4::class)
class NotificationRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase
    private lateinit var users: UserRepository
    private lateinit var sessions: SessionRepository
    private lateinit var workouts: WorkoutRepository
    private lateinit var plans: PlanRepository
    private lateinit var notifications: NotificationRepository

    @Before
    fun setUp() = runBlocking {
        context.deleteDatabase(FILE)
        open()
        users.enterAsGuest()
    }

    private fun open() {
        database = AppDatabase.create(context, FILE)
        users = UserRepository(database, ProfilePhotos(context, FILE), ExercisePhotos(context, FILE))
        sessions = SessionRepository(database, users)
        workouts = WorkoutRepository(database, users)
        plans = PlanRepository(database, users)
        notifications = NotificationRepository(database, users, workouts)
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(FILE)
    }

    private suspend fun saveWorkout(title: String): Long {
        sessions.startEmpty()
        sessions.addExercises(listOf(1))
        val session = sessions.observeSession().first()!!
        val set = session.exercises.first().sets.first().id
        sessions.updateSet(set) { SetValues(weightKg = 50.0, reps = 5) }
        sessions.confirmSet(set)
        sessions.save(title, 60)
        return session.workoutId
    }

    @Test
    fun zapis_treningu_dodaje_zdarzenia_tylko_raz() = runBlocking {
        users.setWeeklyGoal(1)
        val id = saveWorkout("Push")
        notifications.onWorkoutSaved(id)
        notifications.onWorkoutSaved(id)

        val all = notifications.observeAll().first()
        assertEquals(listOf(NotificationType.WEEKLY_GOAL, NotificationType.WORKOUT), all.map { it.type })
        assertEquals("Push", all.last().subject)
        assertEquals(2, notifications.observeUnreadCount().first())

        notifications.markAllRead()
        assertEquals(0, notifications.observeUnreadCount().first())

        // Podgląd usuniętego treningu nie istnieje, więc znika też jego pozycja.
        workouts.deleteWorkout(id)
        assertEquals(listOf(NotificationType.WEEKLY_GOAL), notifications.observeAll().first().map { it.type })
    }

    @Test
    fun przypomnienie_tylko_w_dniu_planu_i_przed_treningiem() = runBlocking {
        val today = LocalDate.now()
        val reminder = WorkoutReminder(context, plans, workouts, sessions)
        plans.savePlan(Plan(name = "Upper A", weekdays = setOf(today.dayOfWeek.value)))
        assertEquals("Upper A", reminder.getPlanToRemind(today)?.name)
        assertNull(reminder.getPlanToRemind(today.plusDays(1)))

        sessions.startEmpty()
        assertNull(reminder.getPlanToRemind(today))
        sessions.discard()
        assertEquals("Upper A", reminder.getPlanToRemind(today)?.name)

        saveWorkout("Push")
        assertNull(reminder.getPlanToRemind(today))
    }

    @Test
    fun baza_w_wersji_1_zachowuje_dane() = runBlocking {
        users.setWeeklyGoal(5)
        saveWorkout("Push")
        database.close()
        // Zmienione tabele w dawnej postaci i z danymi.
        SQLiteDatabase.openDatabase(context.getDatabasePath(FILE).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            listOf(
                "CREATE TABLE old_state (id INTEGER PRIMARY KEY NOT NULL CHECK (id = 1), " +
                    "current_user_id INTEGER REFERENCES user(id) ON DELETE SET NULL, " +
                    "is_login_remembered INTEGER NOT NULL CHECK (is_login_remembered IN (0, 1)))",
                "INSERT INTO old_state SELECT id, current_user_id, is_login_remembered FROM app_state",
                "DROP TABLE app_state",
                "ALTER TABLE old_state RENAME TO app_state",
                "CREATE TABLE old_settings (user_id INTEGER PRIMARY KEY NOT NULL REFERENCES user(id) ON DELETE CASCADE, " +
                    "weekly_goal INTEGER NOT NULL CHECK (weekly_goal BETWEEN 1 AND 7), " +
                    "selected_system_id INTEGER REFERENCES training_system(id) ON DELETE SET NULL, " +
                    "is_rest_signal_enabled INTEGER NOT NULL CHECK (is_rest_signal_enabled IN (0, 1)), " +
                    "is_notifications_enabled INTEGER NOT NULL CHECK (is_notifications_enabled IN (0, 1)))",
                "INSERT INTO old_settings SELECT user_id, weekly_goal, selected_system_id, is_rest_signal_enabled, " +
                    "is_notifications_enabled FROM user_settings",
                "DROP TABLE user_settings",
                "ALTER TABLE old_settings RENAME TO user_settings",
                // Kolumna z wersji 3.
                "ALTER TABLE user DROP COLUMN birth_date",
            ).forEach(db::execSQL)
            db.version = 1
        }

        open()

        assertEquals(UserSettings(weeklyGoal = 5), users.observeSettings().first())
        assertEquals("Push", workouts.observeHistory().first().single().title)
        users.setReminderEnabled(true)
        users.setReminderTime(LocalTime.of(7, 30))
        assertEquals(
            UserSettings(weeklyGoal = 5, isReminderEnabled = true, reminderTime = LocalTime.of(7, 30)),
            users.observeSettings().first(),
        )
    }
}
