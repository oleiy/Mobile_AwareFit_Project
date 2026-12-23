package pl.hedrzak.awarefit.ui

/** Ścieżki w bazie zaczynają się od "assets/". */
fun assetUri(path: String) = "file:///android_asset/" + path.removePrefix("assets/")
