package pl.hedrzak.awarefit.ui.component

import android.content.Context
import java.io.File

private const val ASSETS = "assets/"

/** Ścieżki w bazie zaczynają się od „assets/”. */
fun assetUri(path: String): String = "file:///android_asset/" + path.removePrefix(ASSETS)

/** Zdjęcie własnego ćwiczenia, a nie rysunek z bazy; zdjęcia nie przycinamy i nie dajemy mu marginesu. */
fun isPhoto(path: String): Boolean = !path.startsWith(ASSETS)

/** Zapisane zdjęcie ma ścieżkę od katalogu plików aplikacji, a dopiero wybrane pełną. */
fun photoFile(context: Context, path: String): File = File(path).let { if (it.isAbsolute) it else File(context.filesDir, path) }
