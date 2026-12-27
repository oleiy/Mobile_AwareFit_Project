package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R

/** „Dodaj serię” pod tabelą. Widać sam tekst, więc jest 16 dp od tabeli, a na końcu karty także 16 dp od jej brzegu. */
@Composable
fun AddSetButton(onClick: () -> Unit, isLastInCard: Boolean = false) {
    TextButton(onClick, Modifier.overlap(top = 6.dp, bottom = if (isLastInCard) 14.dp else 0.dp).fillMaxWidth()) {
        IconLabel(R.drawable.ic_add, stringResource(R.string.session_add_set))
    }
}
