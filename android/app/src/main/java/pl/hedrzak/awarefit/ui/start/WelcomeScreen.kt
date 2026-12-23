package pl.hedrzak.awarefit.ui.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Ekran powitalny (plansza A1). Logowanie i tryb gościa dojdą w etapie 10. */
@Composable
fun WelcomeScreen() {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            // Poświata z planszy: elipsa szersza niż wyższa, za logo.
            .drawBehind {
                val radius = 210.dp.toPx()
                scale(scaleX = 255f / 210f, scaleY = 1f) {
                    drawCircle(AwareColors.welcomeGlow(center, radius), radius)
                }
            }
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Nazwę czyta napis pod spodem, więc logo nie ma opisu.
            Image(painterResource(R.drawable.ic_logo), contentDescription = null, Modifier.size(200.dp, 105.dp))
            val name = stringResource(R.string.app_name)
            val style = MaterialTheme.typography.displayMedium
            Text(
                buildAnnotatedString {
                    append(name.dropLast(3))
                    withStyle(SpanStyle(brush = AwareColors.brandGradient)) { append(name.takeLast(3)) }
                },
                style = style,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.6f, maxFontSize = style.fontSize),
            )
            Text(
                stringResource(R.string.welcome_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp),
            )
        }
    }
}
