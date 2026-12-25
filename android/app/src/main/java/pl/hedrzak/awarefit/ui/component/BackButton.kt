package pl.hedrzak.awarefit.ui.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import pl.hedrzak.awarefit.R

@Composable
fun BackButton(onClick: () -> Unit, isEnabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = isEnabled) {
        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.action_back))
    }
}
