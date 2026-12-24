package pl.hedrzak.awarefit.ui.start

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Pole, w którym Android rysuje ikonę na swoim ekranie startowym. */
private val SPLASH_ICON_SIZE = 288.dp

/** Od środka ekranu do nazwy: połowa widocznego logo i odstęp. */
private val NAME_OFFSET = 60.dp

/**
 * Ekran powitalny (plansza A1). Logo stoi dokładnie tam, gdzie na ekranie startowym systemu,
 * a poświata i napisy dopiero się pojawiają. Logowanie i tryb gościa dojdą w etapie 10.
 */
@Composable
fun WelcomeScreen() {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(500, easing = EaseOut)) }
    // Przy wyłączonych animacjach w telefonie poświata stoi w miejscu.
    val pulse by rememberInfiniteTransition().animateFloat(
        initialValue = 0.92f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(700, easing = EaseInOutSine), RepeatMode.Reverse),
    )
    BoxWithConstraints(
        Modifier.fillMaxSize().drawBehind {
            val radius = size.maxDimension * 0.55f * pulse * (0.6f + 0.4f * appear.value)
            drawRect(AwareColors.welcomeGlow(center, radius), alpha = appear.value)
        },
    ) {
        // Nazwę czyta napis pod spodem, więc logo nie ma opisu.
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            Modifier.align(Alignment.Center).requiredSize(SPLASH_ICON_SIZE),
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = maxHeight / 2 + NAME_OFFSET)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .graphicsLayer { alpha = appear.value },
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
