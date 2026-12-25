package pl.hedrzak.awarefit.ui.component

import android.view.Window
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/** Okno dialogu na cały ekran samo decyduje o ikonach pasków systemowych, więc dostaje takie jak reszta aplikacji. */
@Composable
fun dialogWindow(): Window? {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    SideEffect {
        if (window != null) {
            WindowCompat.getInsetsController(window, window.decorView).run {
                isAppearanceLightStatusBars = isLight
                isAppearanceLightNavigationBars = isLight
            }
        }
    }
    return window
}
