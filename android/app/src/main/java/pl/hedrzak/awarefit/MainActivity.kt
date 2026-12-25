package pl.hedrzak.awarefit

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pl.hedrzak.awarefit.domain.model.AppTheme
import pl.hedrzak.awarefit.ui.navigation.AwareFitNavHost
import pl.hedrzak.awarefit.ui.start.WelcomeScreen
import pl.hedrzak.awarefit.ui.theme.AwareFitTheme
import java.util.Locale

private const val WELCOME_MILLIS = 1500L

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    // Interfejs jest tylko po polsku, więc odmiana liczb i napisy Material 3
    // nie mogą zależeć od języka telefonu.
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(Locale.forLanguageTag("pl-PL"))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Bez domyślnego zanikania: ekran powitalny ma logo w tym samym miejscu.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        keepSplashUntilThemeIsKnown()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val theme = uiState.theme ?: return@setContent
            AwareFitTheme(theme.isDark()) {
                // Po zmianie konfiguracji (np. przesunięty podział ekranu) `enableEdgeToEdge` samo
                // ustawia paski według trybu telefonu, więc trzeba przywrócić motyw aplikacji.
                DisposableEffect(theme, LocalConfiguration.current) {
                    applyToWindow(theme)
                    onDispose {}
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    var isWelcomeDone by rememberSaveable { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(WELCOME_MILLIS)
                        isWelcomeDone = true
                    }
                    val isSignedIn = uiState.isSignedIn
                    if (!isWelcomeDone || isSignedIn == null) {
                        WelcomeScreen()
                    } else {
                        AwareFitNavHost(isSignedIn)
                    }
                }
            }
        }
    }

    /** „Jak w telefonie” nie potrzebuje obserwowania: zmiana trybu w telefonie odtwarza aktywność. */
    private fun AppTheme.isDark() = when (this) {
        AppTheme.DARK -> true
        AppTheme.LIGHT -> false
        AppTheme.SYSTEM ->
            resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    /** Motyw stoi w bazie; bez tego jasna aplikacja mignęłaby przy starcie na ciemno. */
    private fun keepSplashUntilThemeIsKnown() {
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    val theme = viewModel.uiState.value.theme ?: return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    // Compose może narysować ekran dopiero klatkę później.
                    applyToWindow(theme)
                    return true
                }
            },
        )
    }

    /** To, czego nie rysuje Compose: ikony pasków systemowych, tło okna i ekran startowy przy następnym uruchomieniu. */
    private fun applyToWindow(theme: AppTheme) {
        val isDark = theme.isDark()
        val bars = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(bars, bars)
        window.setBackgroundDrawableResource(if (isDark) R.color.window_background else R.color.window_background_light)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setSplashScreenTheme(
                when (theme) {
                    AppTheme.DARK -> R.style.Theme_AwareFit
                    AppTheme.LIGHT -> R.style.Theme_AwareFit_Light
                    AppTheme.SYSTEM -> R.style.Theme_AwareFit_System
                },
            )
        }
    }
}
