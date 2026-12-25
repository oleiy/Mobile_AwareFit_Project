package pl.hedrzak.awarefit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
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
import pl.hedrzak.awarefit.data.repository.UserRepository

private const val TEST_FILE = "test-zdjecia.db"
private const val PASSWORD = "Haslo-testowe1"
private const val USER_ID = 7L

@RunWith(AndroidJUnit4::class)
class ProfilePhotosTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val photos = ProfilePhotos(context, TEST_FILE)
    private val directory = File(context.filesDir, "profile-photos/$TEST_FILE")
    private val source = File(context.cacheDir, "test-zdjecia.jpg")

    @Before
    @After
    fun clear() {
        directory.deleteRecursively()
        source.delete()
        context.deleteDatabase(TEST_FILE)
    }

    @Test
    fun zapisuje_srodkowy_kwadrat_bez_danych_z_oryginalu() = runBlocking {
        // Środek czerwony, boki niebieskie; po wycięciu kwadratu boków nie widać.
        writeSource(width = 2000, height = 1000) { x -> if (x in 500 until 1500) Color.RED else Color.BLUE }
        ExifInterface(source.path).apply {
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "50/1,2/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            saveAttributes()
        }
        photos.save(USER_ID, Uri.fromFile(source))

        val path = photos.find(USER_ID)!!
        val saved = BitmapFactory.decodeFile(path)
        assertEquals(512, saved.width)
        assertEquals(512, saved.height)
        listOf(8, 256, 503).forEach { assertTrue(Color.red(saved.getPixel(it, 256)) > 200) }
        assertNull(ExifInterface(path).getAttribute(ExifInterface.TAG_GPS_LATITUDE))
    }

    @Test
    fun obrocone_zdjecie_z_aparatu_jest_zapisane_prosto() = runBlocking {
        // Lewa połowa czerwona; po obrocie o 90° w prawo czerwona jest góra.
        writeSource(width = 1000, height = 1000) { x -> if (x < 500) Color.RED else Color.BLUE }
        ExifInterface(source.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        photos.save(USER_ID, Uri.fromFile(source))

        val saved = BitmapFactory.decodeFile(photos.find(USER_ID))
        assertTrue(Color.red(saved.getPixel(256, 50)) > 200)
        assertTrue(Color.blue(saved.getPixel(256, 460)) > 200)
    }

    @Test
    fun nowe_zdjecie_zastepuje_stare_a_bledne_nic_nie_zmienia() = runBlocking {
        writeSource(600, 600) { Color.RED }
        photos.save(USER_ID, Uri.fromFile(source))
        val first = photos.find(USER_ID)!!
        photos.save(USER_ID, Uri.fromFile(source))
        val second = photos.find(USER_ID)!!
        assertFalse(first == second)
        assertEquals(listOf(File(second).name), directory.list()!!.toList())

        source.writeText("to nie jest zdjęcie")
        assertThrows(IOException::class.java) { runBlocking { photos.save(USER_ID, Uri.fromFile(source)) } }
        assertEquals(second, photos.find(USER_ID))
        // Numer 7 nie może złapać zdjęcia konta 77.
        assertNull(photos.find(77))
    }

    @Test
    fun zdjecie_widac_na_koncie_i_znika_razem_z_nim() = runBlocking {
        val database = AppDatabase.create(context, TEST_FILE)
        try {
            val users = UserRepository(database, photos, ExercisePhotos(context, TEST_FILE))
            assertNull(users.register("Ola_1", PASSWORD))
            val id = users.observeCurrentUserWithPhoto().first()!!.id
            writeSource(600, 600) { Color.RED }
            photos.save(id, Uri.fromFile(source))
            assertNotNull(users.observeCurrentUserWithPhoto().first()!!.photoPath)

            assertFalse(users.deleteAccount("inne"))
            assertNotNull(photos.find(id))
            assertTrue(users.deleteAccount(PASSWORD))
            assertNull(photos.find(id))
        } finally {
            database.close()
        }
    }

    private fun writeSource(width: Int, height: Int, color: (x: Int) -> Int) {
        val row = IntArray(width) { color(it) }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        repeat(height) { bitmap.setPixels(row, 0, width, 0, it, width, 1) }
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    }
}
