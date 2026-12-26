package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.ui.theme.appBackground

/**
 * Szkielet każdego ekranu, ze wspólnym tłem i treścią, która na tablecie nie rozciąga się na całą szerokość.
 * Tło rysuje ekran, a nie okno pod spodem, bo przy przechodzeniu między ekranami poprzedni prześwitywałby przez następny.
 */
@Composable
fun AwareScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) = Scaffold(
    modifier = modifier.appBackground(),
    topBar = topBar,
    bottomBar = bottomBar,
    snackbarHost = snackbarHost,
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onSurface,
) { padding ->
    Box(Modifier.fillMaxHeight().contentWidth()) { content(padding) }
}

/** Najszersza treść na tablecie; na telefonie w pionie i tak brakuje do niej miejsca. */
private val CONTENT_MAX_WIDTH = 840.dp

/** Cała szerokość, ale najwyżej [CONTENT_MAX_WIDTH], na środku. Także dla przycisków i kart w dolnych paskach. */
fun Modifier.contentWidth(): Modifier =
    fillMaxWidth().wrapContentWidth().widthIn(max = CONTENT_MAX_WIDTH).fillMaxWidth()
