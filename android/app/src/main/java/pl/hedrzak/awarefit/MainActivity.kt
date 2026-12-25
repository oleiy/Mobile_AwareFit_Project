package pl.hedrzak.awarefit

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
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
        // Aplikacja jest zawsze ciemna, więc ikony pasków systemowych muszą być jasne.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Bez domyślnego zanikania: ekran powitalny ma logo w tym samym miejscu.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        setContent {
            AwareFitTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
}
