package pl.hedrzak.awarefit

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import pl.hedrzak.awarefit.ui.MainViewModel
import pl.hedrzak.awarefit.ui.navigation.AwareFitNavigation
import pl.hedrzak.awarefit.ui.theme.AwareFitTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    // Interfejs jest tylko po polsku, więc odmiana liczb i napisy Material 3
    // nie mogą zależeć od języka telefonu.
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(Locale("pl", "PL"))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Aplikacja jest zawsze ciemna, więc ikony paska stanu muszą być jasne.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        viewModel.start()
        setContent {
            AwareFitTheme {
                AwareFitNavigation()
            }
        }
    }
}
