package pl.hedrzak.awarefit.ui.component

/** Ścieżki w bazie zaczynają się od „assets/”. */
fun assetUri(path: String): String = "file:///android_asset/" + path.removePrefix("assets/")
