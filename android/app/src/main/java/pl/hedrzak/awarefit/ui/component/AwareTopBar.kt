package pl.hedrzak.awarefit.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
fun AwareTopBar(
    title: String,
    modifier: Modifier = Modifier,
    showLogo: Boolean = false,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    // Linia oddziela pasek od treści, tak samo jak nad dolnym menu.
    Column(modifier) {
        TopAppBar(
            navigationIcon = navigationIcon,
            actions = actions,
            title = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Ozdoba obok tytułu, więc bez opisu dla czytnika ekranu.
                    if (showLogo) Image(painterResource(R.drawable.ic_logo), contentDescription = null)
                    // Przy dużym tekście tytuł się zmniejsza, zamiast tracić litery.
                    val maxSize = LocalTextStyle.current.fontSize
                    Text(
                        title,
                        autoSize = TextAutoSize.StepBased(minFontSize = maxSize * 0.6f, maxFontSize = maxSize),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AwareColors.surfaceBar),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
