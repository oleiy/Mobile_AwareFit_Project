package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import pl.hedrzak.awarefit.ui.theme.appBackground

/**
 * Szkielet każdego ekranu, ze wspólnym tłem. Tło rysuje ekran, a nie okno pod spodem,
 * bo przy przechodzeniu między ekranami poprzedni prześwitywałby przez następny.
 */
@Composable
fun AwareScaffold(
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) = Scaffold(
    modifier = Modifier.appBackground(),
    topBar = topBar,
    bottomBar = bottomBar,
    snackbarHost = snackbarHost,
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onSurface,
    content = content,
)
