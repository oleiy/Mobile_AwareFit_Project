package pl.hedrzak.awarefit.ui.start

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.EmptyState

// Tymczasowa treść Startu z wejściem do słownika; właściwy ekran to etap 6.
@Composable
fun StartScreen(onExercisesClick: () -> Unit) {
    EmptyState(
        icon = R.drawable.ic_nav_start,
        title = stringResource(R.string.coming_soon_title),
        body = stringResource(R.string.coming_soon_body),
        action = {
            Button(onClick = onExercisesClick) { Text(stringResource(R.string.exercises_title)) }
        },
    )
}
