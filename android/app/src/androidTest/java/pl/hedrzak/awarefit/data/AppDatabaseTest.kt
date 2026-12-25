package pl.hedrzak.awarefit.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.UserRepository

/** Działa na osobnym pliku, więc nie rusza danych aplikacji. */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: AppDatabase

    // Otwarcie kopiuje gotową bazę, a Room porównuje jej schemat z klasami tabel.
    @Before
    fun open() {
        context.deleteDatabase(TEST_FILE)
        database = AppDatabase.create(context, TEST_FILE)
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
    }

    @Test
    fun gotowa_baza_ma_slownik_i_partie() {
        assertEquals(326, count("SELECT COUNT(*) FROM exercise"))
        assertEquals(933, count("SELECT COUNT(*) FROM exercise_image"))
        assertEquals(14, count("SELECT COUNT(*) FROM muscle_group WHERE target_sets_min = 10 AND target_sets_max = 20"))
        assertEquals(3, count("SELECT COUNT(*) FROM muscle m JOIN muscle_group g ON g.id = m.group_id WHERE g.name_pl = 'Barki'"))
        assertEquals(0, count("SELECT COUNT(*) FROM pragma_foreign_key_check"))
    }

    @Test
    fun gosc_powstaje_tylko_raz() = runBlocking {
        val users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
        assertNull(users.observeCurrentUser().first())

        users.enterAsGuest()
        val guest = users.observeCurrentUser().first()
        users.enterAsGuest()

        assertTrue(guest!!.isGuest)
        assertEquals(guest, users.observeCurrentUser().first())
        assertEquals(1, count("SELECT COUNT(*) FROM user"))
        assertEquals(1, count("SELECT COUNT(*) FROM user_settings WHERE weekly_goal = 3"))
    }

    @Test
    fun po_wylogowaniu_wraca_ten_sam_gosc() = runBlocking {
        val users = UserRepository(database, ProfilePhotos(context, TEST_FILE), ExercisePhotos(context, TEST_FILE))
        users.enterAsGuest()
        val guest = users.observeCurrentUser().first()
        execute("UPDATE app_state SET current_user_id = NULL")

        users.enterAsGuest()

        assertEquals(guest, users.observeCurrentUser().first())
        assertEquals(1, count("SELECT COUNT(*) FROM user"))
    }

    @Test
    fun baza_nie_przyjmuje_drugiego_goscia() {
        execute("INSERT INTO user (id, is_guest, created_at) VALUES (1, 1, 0)")

        assertThrows(SQLiteConstraintException::class.java) {
            execute("INSERT INTO user (is_guest, created_at) VALUES (1, 0)")
        }
    }

    @Test
    fun wlasne_cwiczenie_nie_zajmuje_numeru_slownika() {
        execute("INSERT INTO user (id, is_guest, created_at) VALUES (1, 1, 0)")

        assertThrows(SQLiteConstraintException::class.java) { insertOwnExercise(id = 500, ownerId = 1) }
        insertOwnExercise(id = 1_000_000, ownerId = 1)
        assertEquals(1, count("SELECT COUNT(*) FROM exercise WHERE owner_user_id = 1"))
    }

    @Test
    fun usuniecie_konta_usuwa_wszystkie_jego_dane_i_zostawia_slownik() {
        execute("INSERT INTO user (id, is_guest, username, password_hash, created_at) VALUES (2, 0, 'ola', 'x', 0)")
        insertOwnExercise(id = 1_000_000, ownerId = 2)
        execute("INSERT INTO plan (id, owner_user_id, name, position) VALUES (1, 2, 'Push A', 0)")
        execute("INSERT INTO plan_day (plan_id, weekday) VALUES (1, 1), (1, 4)")
        execute("INSERT INTO plan_exercise (id, plan_id, exercise_id, position) VALUES (1, 1, 1000000, 0)")
        execute("INSERT INTO workout (id, owner_user_id, plan_id, plan_name, started_at, duration_seconds) VALUES (1, 2, 1, 'Push A', 0, 0)")
        execute(
            "INSERT INTO workout_exercise (id, workout_id, exercise_id, plan_exercise_id, position, rest_seconds, is_skipped) " +
                "VALUES (1, 1, 1000000, 1, 0, 180, 0)",
        )
        execute("INSERT INTO workout_set (workout_exercise_id, position, is_done, weight_kg, reps) VALUES (1, 0, 1, 100, 8)")
        execute("INSERT INTO active_session (user_id, workout_id, running_since) VALUES (2, 1, 0)")

        execute("DELETE FROM user WHERE id = 2")

        listOf("plan", "plan_day", "plan_exercise", "workout", "workout_exercise", "workout_set", "active_session")
            .forEach { assertEquals(it, 0, count("SELECT COUNT(*) FROM `$it`")) }
        assertEquals(326, count("SELECT COUNT(*) FROM exercise"))
    }

    @Test
    fun baza_nie_pozwala_na_dwa_trwajace_treningi() {
        execute("INSERT INTO user (id, is_guest, created_at) VALUES (1, 1, 0)")
        execute("INSERT INTO workout (id, owner_user_id, started_at, duration_seconds) VALUES (1, 1, 0, 0), (2, 1, 0, 0)")
        execute("INSERT INTO active_session (user_id, workout_id) VALUES (1, 1)")

        assertThrows(SQLiteConstraintException::class.java) {
            execute("INSERT INTO active_session (user_id, workout_id) VALUES (1, 2)")
        }
    }

    @Test
    fun usuniecie_systemu_usuwa_plany_a_historie_zostawia() {
        execute("INSERT INTO user (id, is_guest, created_at) VALUES (1, 1, 0)")
        execute("INSERT INTO training_system (id, owner_user_id, name, created_at) VALUES (1, 1, 'PPL', 0)")
        execute("INSERT INTO plan (id, owner_user_id, system_id, name, position) VALUES (1, 1, 1, 'Push A', 0)")
        execute(
            "INSERT INTO workout (owner_user_id, plan_id, plan_name, system_name, started_at, duration_seconds) " +
                "VALUES (1, 1, 'Push A', 'PPL', 0, 60)",
        )

        execute("DELETE FROM training_system")

        assertEquals(0, count("SELECT COUNT(*) FROM plan"))
        assertEquals(1, count("SELECT COUNT(*) FROM workout WHERE plan_id IS NULL AND plan_name = 'Push A' AND system_name = 'PPL'"))
    }

    private fun insertOwnExercise(id: Long, ownerId: Long) = execute(
        "INSERT INTO exercise (id, name_pl, equipment_id, movement_pattern_id, log_type_id, owner_user_id) " +
            "VALUES ($id, 'Moje', 1, 1, 1, $ownerId)",
    )

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    private fun count(sql: String): Int = database.openHelper.writableDatabase.query(sql).use {
        it.moveToFirst()
        it.getInt(0)
    }

    private companion object {
        const val TEST_FILE = "test.db"
    }
}
