package pl.hedrzak.awarefit.ui.settings

/** Biblioteka, która trafia do aplikacji. */
class Library(val name: String, val author: String, val url: String)

/**
 * Wszystko z `releaseRuntimeClasspath`, złączone według autora; każda pozycja jest na licencji Apache 2.0.
 * Po dodaniu biblioteki sprawdź listę poleceniem `gradlew :app:dependencies --configuration releaseRuntimeClasspath`.
 */
val libraries = listOf(
    Library("Android Jetpack (Compose, Material 3, Navigation, Lifecycle, Room)", "The Android Open Source Project", "https://github.com/androidx/androidx"),
    Library("Material Icons", "Google", "https://github.com/google/material-design-icons"),
    Library("Kotlin", "JetBrains", "https://github.com/JetBrains/kotlin"),
    Library("kotlinx.coroutines", "JetBrains", "https://github.com/Kotlin/kotlinx.coroutines"),
    Library("kotlinx.serialization", "JetBrains", "https://github.com/Kotlin/kotlinx.serialization"),
    Library("Compose Multiplatform", "JetBrains", "https://github.com/JetBrains/compose-multiplatform"),
    Library("JetBrains Java Annotations", "JetBrains", "https://github.com/JetBrains/java-annotations"),
    Library("Coil", "Coil Contributors", "https://github.com/coil-kt/coil"),
    Library("AndroidSVG", "Paul LeBeau", "https://github.com/BigBadaboom/androidsvg"),
    Library("Okio", "Square, Inc.", "https://github.com/square/okio"),
    Library("Accompanist", "Google", "https://github.com/google/accompanist"),
    Library("Guava ListenableFuture", "Google", "https://github.com/google/guava"),
    Library("JSpecify", "The JSpecify Authors", "https://github.com/jspecify/jspecify"),
)
