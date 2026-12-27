package pl.hedrzak.awarefit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pl.hedrzak.awarefit.data.db.AppDatabase
import pl.hedrzak.awarefit.data.photo.ExercisePhotos
import pl.hedrzak.awarefit.data.photo.ProfilePhotos
import pl.hedrzak.awarefit.data.repository.ExerciseRepository
import pl.hedrzak.awarefit.data.repository.GuestDataRepository
import pl.hedrzak.awarefit.data.repository.MeasurementRepository
import pl.hedrzak.awarefit.data.repository.PlanRepository
import pl.hedrzak.awarefit.data.repository.SessionRepository
import pl.hedrzak.awarefit.data.repository.UserRepository
import pl.hedrzak.awarefit.data.repository.WorkoutRepository
import pl.hedrzak.awarefit.domain.calc.ExerciseFilter
import pl.hedrzak.awarefit.domain.calc.MeasuredValue
import pl.hedrzak.awarefit.domain.calc.filterExercises
import pl.hedrzak.awarefit.domain.calc.similarExercises
import pl.hedrzak.awarefit.domain.calc.workoutVolumeKg
import pl.hedrzak.awarefit.domain.model.AppTheme
import pl.hedrzak.awarefit.domain.model.BodyMetric
import pl.hedrzak.awarefit.domain.model.FIRST_OWN_EXERCISE_ID
import pl.hedrzak.awarefit.domain.model.LogType
import pl.hedrzak.awarefit.domain.model.OwnExercise
import pl.hedrzak.awarefit.domain.model.PLATES
import pl.hedrzak.awarefit.domain.model.Plan
import pl.hedrzak.awarefit.domain.model.SetValues
import pl.hedrzak.awarefit.domain.model.UserSettings

private const val TEST_FILE = "test-wlasne.db"
private const val PASSWORD = "Haslo-testowe1"

/** Własne ćwiczenia, pomiary i ustawienia. */
@RunWith(AndroidJUnit4::class)
class OwnDataRepositoryTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val photos = ExercisePhotos(context, TEST_FILE)
    private val source = File(context.cacheDir, "test-wlasne.jpg")
    private val photoDirectory = File(context.filesDir, "exercise-photos/$TEST_FILE")
    private lateinit var database: AppDatabase
    private lateinit var users: UserRepository
    private lateinit var exercises: ExerciseRepository
    private lateinit var sessions: SessionRepository
    private lateinit var measurements: MeasurementRepository

    @Before
    fun open() = runBlocking {
        context.deleteDatabase(TEST_FILE)
        photoDirectory.deleteRecursively()
        database = AppDatabase.create(context, TEST_FILE)
        users = UserRepository(database, ProfilePhotos(context, TEST_FILE), photos)
        users.enterAsGuest()
        exercises = ExerciseRepository(database, users, photos)
        sessions = SessionRepository(database, users)
        measurements = MeasurementRepository(database, users)
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(TEST_FILE)
        photoDirectory.deleteRecursively()
        source.delete()
        runBlocking { photos.clearDrafts() }
    }

    @Test
    fun wlasne_cwiczenie_jest_w_filtrach_podobnych_i_szczegolach() = runBlocking {
        val muscles = exercises.getMuscles()
        assertEquals(16, muscles.size)
        val chest = muscles.first { it.name == "Klatka piersiowa" }
        val front = muscles.first { it.name == "Bark przód" }
        val own = OwnExercise(
            name = "  Wyciskanie na poduszce ",
            muscleId = chest.id,
            secondaryMuscleIds = setOf(front.id, chest.id),
            functionIds = setOf(chest.functions.first().id),
            instruction = "Połóż się.\n\nWyciśnij.",
        )
        val id = exercises.saveOwnExercise(own, photoDraft = null)
        assertEquals(FIRST_OWN_EXERCISE_ID, id)

        val catalog = exercises.observeCatalog().first()
        val filter = ExerciseFilter("poduszce", setOf(chest.groupId), functionId = chest.functions.first().id, hidesHome = true)
        assertEquals(listOf(id), filterExercises(catalog.exercises, filter).map { it.id })
        assertTrue(catalog.exercises.first { it.id == id }.isOwn)
        assertTrue(similarExercises(catalog, id)!!.exercises.isNotEmpty())
        val details = exercises.getDetails(id)!!
        assertEquals("Wyciskanie na poduszce", details.name)
        assertEquals(listOf("Klatka piersiowa"), details.primaryMuscles)
        assertEquals(listOf("Bark przód"), details.secondaryMuscles)
        assertEquals(listOf("Połóż się.", "Wyciśnij."), details.instructionSteps)
        val weights = exercises.observeMuscleProfile().first().groupWeights.getValue(id)
        assertEquals(mapOf(chest.groupId to 1.0, front.groupId to 0.5), weights)

        // Drugie dostaje następny numer, a inny użytkownik nie widzi żadnego.
        assertEquals(id + 1, exercises.saveOwnExercise(OwnExercise(name = "Bieg", isCardio = true), null))
        assertTrue(exercises.getDetails(id + 1)!!.isCardio)
        users.register("Ola_1", PASSWORD)
        assertTrue(exercises.observeCatalog().first().exercises.none { it.isOwn })
        assertNull(exercises.getDetails(id))
        assertEquals(id + 2, exercises.saveOwnExercise(OwnExercise(name = "Rower", isCardio = true), null))
    }

    @Test
    fun po_uzyciu_tryb_jest_staly_a_usuwanie_zostawia_historie() = runBlocking {
        val muscle = exercises.getMuscles().first()
        val id = exercises.saveOwnExercise(
            OwnExercise(name = "Deska z talerzem", logType = LogType.TIME_WEIGHT, muscleId = muscle.id, functionIds = setOf(muscle.functions.first().id)),
            photoDraft = null,
        )
        assertFalse(exercises.isUsed(id))
        sessions.startEmpty()
        sessions.addExercises(listOf(id))
        assertTrue(exercises.getOwnExercise(id)!!.isUsed)
        val set = sessions.observeSession().first()!!.exercises.single().sets.single()
        sessions.updateSet(set.id) { SetValues(weightKg = 10.0, durationSeconds = 45) }
        assertNull(sessions.confirmSet(set.id))

        val changed = exercises.getOwnExercise(id)!!.copy(name = "Deska z obciążeniem", logType = LogType.REPS)
        assertEquals(id, exercises.saveOwnExercise(changed, null))
        val current = sessions.observeSession().first()!!.exercises.single()
        assertEquals("Deska z obciążeniem", current.name)
        assertEquals(LogType.TIME_WEIGHT, current.logType)

        exercises.removeOwnExercise(id)
        assertTrue(exercises.observeCatalog().first().exercises.none { it.id == id })
        assertEquals("Deska z obciążeniem", sessions.observeSession().first()!!.exercises.single().name)
        assertNotNull(exercises.getDetails(id))
        // Dla ćwiczenia, które zostało w treningu albo planie, nadal można znaleźć podobne.
        val similar = similarExercises(exercises.observeCatalog().first(), id)!!
        assertEquals("Deska z obciążeniem", similar.replaced.name)
        assertTrue(similar.functions.isNotEmpty() && similar.exercises.none { it.id == id })
        // Archiwalne nadal liczy się w balansie dawnych treningów.
        assertTrue(id in exercises.observeMuscleProfile().first().groupWeights)
    }

    @Test
    fun cwiczenie_z_planu_tez_jest_uzyte() = runBlocking {
        val id = exercises.saveOwnExercise(OwnExercise(name = "Bieg", isCardio = true), null)
        val plans = PlanRepository(database, users)
        plans.savePlan(Plan(name = "Plan", exercises = plans.getNewExercises(listOf(id))))
        assertTrue(exercises.isUsed(id))
        exercises.removeOwnExercise(id)
        assertEquals(1, count("SELECT is_archived FROM exercise WHERE id = $id"))
    }

    @Test
    fun zdjecie_zapisuje_sie_z_cwiczeniem_i_znika_razem_z_nim() = runBlocking {
        val bitmap = Bitmap.createBitmap(3000, 1500, Bitmap.Config.ARGB_8888)
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val draft = photos.createDraft(Uri.fromFile(source))
        val size = BitmapFactory.decodeFile(draft)
        // Całe zdjęcie, tylko mniejsze.
        assertTrue(size.width <= 1024 && size.width == size.height * 2)
        assertFalse(photoDirectory.exists())

        val id = exercises.saveOwnExercise(OwnExercise(name = "Bieg", isCardio = true), draft)
        val saved = exercises.getOwnExercise(id)!!
        assertEquals(listOf(saved.photoPath), exercises.getDetails(id)!!.imagePaths)
        assertEquals(saved.photoPath, exercises.observeCatalog().first().exercises.first { it.id == id }.imagePath)
        assertTrue(File(context.filesDir, saved.photoPath!!).exists())
        sessions.startEmpty()
        sessions.addExercises(listOf(id))
        assertEquals(saved.photoPath, sessions.observeSession().first()!!.exercises.single().imagePath)
        sessions.discard()

        // Nieudany zapis nie zostawia niepotrzebnego pliku ani nie rusza starego.
        assertThrows(IOException::class.java) { runBlocking { exercises.saveOwnExercise(saved, "$draft.brak") } }
        exercises.saveOwnExercise(saved, photos.createDraft(Uri.fromFile(source)))
        assertEquals(1, photoDirectory.list()!!.size)
        exercises.saveOwnExercise(exercises.getOwnExercise(id)!!.copy(photoPath = null), null)
        assertEquals(0, photoDirectory.list()!!.size)

        exercises.saveOwnExercise(exercises.getOwnExercise(id)!!, photos.createDraft(Uri.fromFile(source)))
        exercises.removeOwnExercise(id)
        assertEquals(0, count("SELECT COUNT(*) FROM exercise WHERE id = $id"))
        assertEquals(0, photoDirectory.list()!!.size)
    }

    @Test
    fun zdjecia_przechodza_na_konto_i_znikaja_z_nim() = runBlocking {
        Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).let { bitmap ->
            source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        }
        val id = exercises.saveOwnExercise(
            OwnExercise(name = "Bieg", isCardio = true),
            photos.createDraft(Uri.fromFile(source)),
        )
        measurements.add(LocalDate.now(), mapOf(BodyMetric.WEIGHT to 80.0))
        users.register("Ola_1", PASSWORD)
        GuestDataRepository(database, users).moveToAccount()
        assertEquals("Bieg", exercises.getOwnExercise(id)!!.name)
        assertEquals(1, measurements.observeHistory().first().size)
        assertEquals(1, photoDirectory.list()!!.size)
        assertTrue(users.deleteAccount(PASSWORD))
        assertEquals(0, photoDirectory.list()!!.size)
    }

    @Test
    fun talia_i_pas_to_osobne_pomiary() = runBlocking {
        measurements.add(LocalDate.now(), mapOf(BodyMetric.NARROW_WAIST to 76.0, BodyMetric.WAIST to 79.0))
        val values = measurements.observeHistory().first().single().values
        assertEquals(mapOf(BodyMetric.NARROW_WAIST to 76.0, BodyMetric.WAIST to 79.0), values.mapValues { it.value.value })
    }

    @Test
    fun wczorajsza_waga_liczy_sie_w_dzisiejszym_podciaganiu() = runBlocking {
        measurements.add(LocalDate.now().minusDays(1), mapOf(BodyMetric.WEIGHT to 80.0, BodyMetric.THIGH to 39.0))
        measurements.add(LocalDate.now().minusDays(9), mapOf(BodyMetric.WEIGHT to 79.5))
        val history = measurements.observeHistory().first()
        assertEquals(MeasuredValue(80.0, 0.5), history.first().values[BodyMetric.WEIGHT])
        assertEquals(setOf(BodyMetric.WEIGHT), history.last().values.keys)

        // Pomyłkę w pomiarze sprzed kilku dni poprawia drugi z tą samą datą.
        val old = LocalDate.now().minusDays(9)
        measurements.add(old, mapOf(BodyMetric.WEIGHT to 78.0))
        assertEquals(MeasuredValue(80.0, 2.0), measurements.observeHistory().first().first().values[BodyMetric.WEIGHT])

        val id = exercises.saveOwnExercise(
            OwnExercise(name = "Moje podciąganie", logType = LogType.LOAD_REPS, muscleId = exercises.getMuscles().first().id),
            null,
        )
        sessions.startEmpty()
        sessions.addExercises(listOf(id))
        val set = sessions.observeSession().first()!!.exercises.single().sets.single()
        sessions.updateSet(set.id) { SetValues(weightKg = 10.0, reps = 5) }
        assertNull(sessions.confirmSet(set.id))
        val session = sessions.observeSession().first()!!
        assertEquals(450.0, workoutVolumeKg(session.exercises, session.bodyWeightKg), 0.0)
    }

    @Test
    fun ustawienia_sa_osobne_dla_kazdego_uzytkownika() = runBlocking {
        assertEquals(UserSettings(3, isRestSignalEnabled = true, isNotificationsEnabled = true), users.observeSettings().first())
        users.setWeeklyGoal(5)
        users.setRestSignalEnabled(false)
        users.setNotificationsEnabled(false)
        assertEquals(UserSettings(5, isRestSignalEnabled = false, isNotificationsEnabled = false), users.observeSettings().first())
        users.register("Ola_1", PASSWORD)
        assertEquals(UserSettings(), users.observeSettings().first())
        users.enterAsGuest()
        assertEquals(5, users.observeSettings().first().weeklyGoal)
    }

    @Test
    fun talerze_i_gryf_zostaja_na_nastepny_raz() = runBlocking {
        assertEquals(PLATES.toSet(), users.observeSettings().first().plates)
        users.setPlates(setOf(1.25, 20.0, 10.0))
        users.setBarKg(0)
        val settings = users.observeSettings().first()
        assertEquals(setOf(20.0, 10.0, 1.25), settings.plates)
        assertEquals(0, settings.barKg)
        users.setPlates(emptySet())
        assertEquals(emptySet<Double>(), users.observeSettings().first().plates)
    }

    @Test
    fun motyw_jest_wspolny_dla_telefonu() = runBlocking {
        assertEquals(AppTheme.DARK, users.observeTheme().first())
        users.setTheme(AppTheme.LIGHT)
        users.register("Ola_2", PASSWORD)
        assertEquals(AppTheme.LIGHT, users.observeTheme().first())
        users.setTheme(AppTheme.SYSTEM)
        users.logOut()
        assertEquals(AppTheme.SYSTEM, users.observeTheme().first())
        assertTrue(users.logIn("Ola_2", PASSWORD, isRemembered = false))
        assertEquals(AppTheme.SYSTEM, users.observeTheme().first())
        assertTrue(users.deleteAccount(PASSWORD))
        assertEquals(AppTheme.SYSTEM, users.observeTheme().first())
    }

    private fun count(sql: String): Int =
        database.openHelper.readableDatabase.query(sql).use {
            it.moveToFirst()
            it.getInt(0)
        }
}
