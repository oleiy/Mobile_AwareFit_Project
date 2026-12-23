package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Górny pasek wspólny dla wszystkich ekranów. Logo pokazują tylko ekrany główne. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AwareTopBar(title: String, modifier: Modifier = Modifier, showLogo: Boolean = false) {
    TopAppBar(
        modifier = modifier,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Ozdoba obok tytułu, więc bez opisu dla czytnika ekranu.
                if (showLogo) Image(painterResource(R.drawable.ic_logo), contentDescription = null)
                Text(
                    title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = AwareColors.surfaceBar),
    )
}
