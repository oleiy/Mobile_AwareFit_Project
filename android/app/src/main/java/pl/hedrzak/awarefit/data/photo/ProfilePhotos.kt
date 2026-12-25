package pl.hedrzak.awarefit.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

private const val SIZE_PX = 512
private const val JPEG_QUALITY = 90

/**
 * Zdjęcia profilowe w prywatnych plikach aplikacji: jeden mały kwadrat na konto, `numer-czas.jpg`.
 * Nowy plik ma nową nazwę, więc ekrany nie pokażą starego z pamięci podręcznej. Zapis od nowa usuwa
 * też dane ukryte w oryginale, np. miejsce zrobienia zdjęcia.
 *
 * [databaseName]: numery kont powtarzają się między bazami, więc każda baza ma własny katalog.
 */
class ProfilePhotos(private val context: Context, databaseName: String) {
    private val directory = File(context.filesDir, "profile-photos/$databaseName")
    private val cameraFile = File(context.cacheDir, "camera/photo.jpg")

    private val changeCount = MutableStateFlow(0)

    /** Zmienia się po każdym zapisie i usunięciu. */
    val changes: StateFlow<Int> = changeCount.asStateFlow()

    suspend fun find(userId: Long): String? = withContext(Dispatchers.IO) { files(userId).maxByOrNull { it.name }?.path }

    /** Miejsce, w którym aplikacja aparatu zostawia zdjęcie; po zapisie albo rezygnacji [clearCamera]. */
    fun cameraUri(): Uri {
        cameraFile.parentFile?.mkdirs()
        return FileProvider.getUriForFile(context, "${context.packageName}.files", cameraFile)
    }

    suspend fun clearCamera() {
        withContext(Dispatchers.IO) { cameraFile.delete() }
    }

    /** Wycina środkowy kwadrat i zastępuje nim poprzednie zdjęcie. */
    @Throws(IOException::class)
    suspend fun save(userId: Long, source: Uri) {
        val request = ImageRequest.Builder(context)
            .data(source)
            .size(SIZE_PX)
            .scale(Scale.FILL)
            .allowHardware(false)
            // Zdjęcie z aparatu ma zawsze ten sam adres.
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
            ?: throw IOException("Nie udało się odczytać zdjęcia")
        withContext(Dispatchers.IO) {
            val bitmap = result.image.toBitmap()
            val side = minOf(bitmap.width, bitmap.height)
            val square = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
            directory.mkdirs()
            val old = files(userId)
            val temporary = File(directory, "$userId.tmp")
            val isWritten = temporary.outputStream().use { square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            // Zmiana nazwy na końcu: przerwany zapis nie zostawia uszkodzonego zdjęcia.
            if (!isWritten || !temporary.renameTo(File(directory, "$userId-${System.currentTimeMillis()}.jpg"))) {
                temporary.delete()
                throw IOException("Nie udało się zapisać zdjęcia")
            }
            old.forEach { it.delete() }
        }
        changeCount.update { it + 1 }
    }

    suspend fun delete(userId: Long) {
        withContext(Dispatchers.IO) { files(userId).forEach { it.delete() } }
        changeCount.update { it + 1 }
    }

    private fun files(userId: Long): List<File> =
        directory.listFiles { file -> file.name.startsWith("$userId-") }.orEmpty().toList()
}
