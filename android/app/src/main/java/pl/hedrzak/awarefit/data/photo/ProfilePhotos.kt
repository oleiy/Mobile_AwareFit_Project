package pl.hedrzak.awarefit.data.photo

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

private const val SIZE_PX = 512

/**
 * Zdjęcia profilowe w prywatnych plikach aplikacji: jeden mały kwadrat na konto, `numer-czas.jpg`.
 * Nowy plik ma nową nazwę, więc ekrany nie pokażą starego z pamięci podręcznej.
 *
 * [databaseName]: numery kont powtarzają się między bazami, więc każda baza ma własny katalog.
 */
class ProfilePhotos(private val context: Context, databaseName: String) {
    private val directory = File(context.filesDir, "profile-photos/$databaseName")

    private val changeCount = MutableStateFlow(0)

    /** Zmienia się po każdym zapisie i usunięciu. */
    val changes: StateFlow<Int> = changeCount.asStateFlow()

    suspend fun find(userId: Long): String? = withContext(Dispatchers.IO) { files(userId).maxByOrNull { it.name }?.path }

    /** Wycina środkowy kwadrat i zastępuje nim poprzednie zdjęcie. */
    @Throws(IOException::class)
    suspend fun save(userId: Long, source: Uri) {
        val old = withContext(Dispatchers.IO) { files(userId) }
        writePhoto(context, source, File(directory, "$userId-${System.currentTimeMillis()}.jpg"), SIZE_PX, isSquare = true)
        withContext(Dispatchers.IO) { old.forEach { it.delete() } }
        changeCount.update { it + 1 }
    }

    suspend fun delete(userId: Long) {
        withContext(Dispatchers.IO) { files(userId).forEach { it.delete() } }
        changeCount.update { it + 1 }
    }

    private fun files(userId: Long): List<File> =
        directory.listFiles { file -> file.name.startsWith("$userId-") && file.name.endsWith(".jpg") }.orEmpty().toList()
}
