package pl.hedrzak.awarefit.data.photo

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SIZE_PX = 1024

/**
 * Zdjęcia własnych ćwiczeń w prywatnych plikach aplikacji. Baza przechowuje ścieżkę od katalogu plików aplikacji.
 * Wybrane zdjęcie jest najpierw szkicem w pamięci podręcznej, bo formularz można jeszcze porzucić.
 */
class ExercisePhotos(private val context: Context, databaseName: String) {
    private val directory = "exercise-photos/$databaseName"
    private val drafts = File(context.cacheDir, "exercise-photo-drafts")

    /** Zwraca pełną ścieżkę szkicu. Poprzedni szkic znika. */
    @Throws(IOException::class)
    suspend fun createDraft(source: Uri): String {
        val draft = File(drafts, "${System.currentTimeMillis()}.jpg")
        writePhoto(context, source, draft, SIZE_PX, isSquare = false)
        withContext(Dispatchers.IO) { drafts.listFiles { file -> file != draft }.orEmpty().forEach { it.delete() } }
        return draft.path
    }

    /** Pamięć podręczną może wyczyścić system. */
    fun hasDraft(path: String): Boolean = File(path).exists()

    suspend fun clearDrafts() {
        withContext(Dispatchers.IO) { drafts.deleteRecursively() }
    }

    /** Kopiuje szkic na stałe i zwraca ścieżkę do bazy. */
    @Throws(IOException::class)
    internal suspend fun keep(draft: String): String = withContext(Dispatchers.IO) {
        val path = "$directory/${System.currentTimeMillis()}.jpg"
        File(draft).copyTo(File(context.filesDir, path))
        path
    }

    internal suspend fun delete(paths: List<String>) {
        withContext(Dispatchers.IO) { paths.forEach { File(context.filesDir, it).delete() } }
    }
}
