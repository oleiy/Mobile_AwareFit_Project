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
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val JPEG_QUALITY = 90

/** Miejsce, w którym aplikacja aparatu zostawia zdjęcie; po zapisie albo rezygnacji [clear]. */
class CameraFile(private val context: Context) {
    private val file = File(context.cacheDir, "camera/photo.jpg")

    fun uri(): Uri {
        file.parentFile?.mkdirs()
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    suspend fun clear() {
        withContext(Dispatchers.IO) { file.delete() }
    }
}

/**
 * Pomniejsza [source] i zapisuje jako nowy plik JPEG. Zapis od nowa usuwa też dane ukryte w oryginale,
 * np. miejsce zrobienia zdjęcia. Z [isSquare] zostaje tylko środkowy kwadrat o boku [sizePx], bez tego
 * dłuższy bok ma najwyżej [sizePx].
 */
@Throws(IOException::class)
internal suspend fun writePhoto(context: Context, source: Uri, target: File, sizePx: Int, isSquare: Boolean) {
    val request = ImageRequest.Builder(context)
        .data(source)
        .size(sizePx)
        .scale(if (isSquare) Scale.FILL else Scale.FIT)
        // Małego zdjęcia nie ma po co powiększać.
        .precision(if (isSquare) Precision.EXACT else Precision.INEXACT)
        .allowHardware(false)
        // Zdjęcie z aparatu ma zawsze ten sam adres.
        .memoryCachePolicy(CachePolicy.DISABLED)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
        ?: throw IOException("Nie udało się odczytać zdjęcia")
    withContext(Dispatchers.IO) {
        val bitmap = result.image.toBitmap()
        val side = minOf(bitmap.width, bitmap.height)
        val shown = if (isSquare) {
            Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
        } else {
            bitmap
        }
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, target.name + ".tmp")
        val isWritten = temporary.outputStream().use { shown.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        // Zmiana nazwy na końcu: przerwany zapis nie zostawia uszkodzonego zdjęcia.
        if (!isWritten || !temporary.renameTo(target)) {
            temporary.delete()
            throw IOException("Nie udało się zapisać zdjęcia")
        }
    }
}
