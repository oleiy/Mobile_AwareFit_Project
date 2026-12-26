package pl.hedrzak.awarefit.ui.start

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import pl.hedrzak.awarefit.R
import pl.hedrzak.awarefit.ui.component.AwareButton
import pl.hedrzak.awarefit.ui.component.buttonSpacing
import pl.hedrzak.awarefit.ui.component.contentWidth
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Pole, w którym Android rysuje ikonę na swoim ekranie startowym. */
private val SPLASH_ICON_SIZE = 288.dp

/** Od środka logo do jego widocznej krawędzi i do nazwy pod nim. */
private val LOGO_HALF_HEIGHT = 42.dp
private val NAME_OFFSET = 60.dp

/** Najmniejszy odstęp nad logo i między napisami a przyciskami. */
private val MIN_GAP = 24.dp

/** Standardowe przyspieszenie Material 3: logo rusza z miejsca i łagodnie hamuje. */
private val MoveEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val MOVE_MILLIS = 700

/** Przyciski wchodzą dopiero wtedy, gdy logo zwolni im miejsce. */
private const val ACTIONS_START = 0.4f
private val ACTIONS_RISE = 24.dp

class WelcomeActions(val onLoginClick: () -> Unit, val onRegisterClick: () -> Unit, val onGuestClick: () -> Unit)

/**
 * Ekran powitalny (plansza A1). Logo zaczyna dokładnie tam, gdzie na ekranie startowym systemu,
 * a poświata i napisy dopiero się pojawiają. Gdy nikt nie jest zalogowany, ten sam ekran zostaje:
 * logo z nazwą podjeżdża, a pod nim wchodzą przyciski ([actions]).
 */
@Composable
fun WelcomeScreen(actions: WelcomeActions? = null) {
    // Z przyciskami ekran jest już drugim z kolei, więc napisy mają stać od razu.
    val appear = remember { Animatable(if (actions == null) 0f else 1f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(500, easing = EaseOut)) }
    // Po powrocie z logowania logo stoi już na swoim miejscu.
    var hasMoved by rememberSaveable { mutableStateOf(false) }
    val move = remember { Animatable(if (hasMoved) 1f else 0f) }
    if (actions != null) {
        LaunchedEffect(Unit) {
            hasMoved = true
            move.animateTo(1f, tween(MOVE_MILLIS, easing = MoveEasing))
        }
    }
    // Przy wyłączonych animacjach w telefonie poświata stoi w miejscu.
    val pulse by rememberInfiniteTransition().animateFloat(
        initialValue = 0.92f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(700, easing = EaseInOutSine), RepeatMode.Reverse),
    )
    val colors = AwareColors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val glowSize = maxOf(maxWidth, maxHeight)
        // Przewija się całość, bo przy dużym tekście przyciski nie mieszczą się pod logo.
        WelcomeLayout(
            screenHeight = maxHeight,
            moveProgress = { move.value },
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            // Nazwę czyta napis pod spodem, więc logo nie ma opisu.
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                Modifier
                    .requiredSize(SPLASH_ICON_SIZE)
                    // Poświata wychodzi poza logo i przesuwa się razem z nim.
                    .drawBehind {
                        val radius = glowSize.toPx() * 0.32f * pulse * (0.6f + 0.4f * appear.value)
                        drawCircle(colors.welcomeGlow(center, radius), radius, alpha = appear.value)
                    },
            )
            NameAndTagline(Modifier.graphicsLayer { alpha = appear.value })
            if (actions != null) {
                Actions(
                    actions,
                    Modifier.graphicsLayer {
                        val progress = ((move.value - ACTIONS_START) / (1 - ACTIONS_START)).coerceIn(0f, 1f)
                        alpha = progress
                        translationY = ACTIONS_RISE.toPx() * (1 - progress)
                    },
                )
            }
        }
    }
}

/**
 * Kolejno: logo, napisy i ewentualnie przyciski. Przyciski omijają pasek nawigacji telefonu, a logo
 * z napisami przechodzi ze środka ekranu na środek miejsca, które nad nimi zostało. Liczy się to
 * z prawdziwych wysokości, więc nic na siebie nie nachodzi; gdy brakuje miejsca, całość jest wyższa od ekranu.
 */
@Composable
private fun WelcomeLayout(
    screenHeight: Dp,
    moveProgress: () -> Float,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val insets = WindowInsets.safeDrawing
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        // W poziomie pasek nawigacji jest z boku. Ten sam margines po obu stronach zostawia wszystko pod logo.
        val side = maxOf(insets.getLeft(this, layoutDirection), insets.getRight(this, layoutDirection))
        val loose = Constraints(maxWidth = width - 2 * side)
        val logo = measurables[0].measure(loose)
        val texts = measurables[1].measure(loose)
        val actions = measurables.getOrNull(2)?.measure(loose)

        val top = insets.getTop(this)
        val bottom = insets.getBottom(this)
        val screen = screenHeight.roundToPx()
        val gap = MIN_GAP.roundToPx()
        val logoHalf = LOGO_HALF_HEIGHT.roundToPx()
        val nameOffset = NAME_OFFSET.roundToPx()
        val header = logoHalf + nameOffset + texts.height

        val startY = screen / 2
        val height = if (actions == null) {
            maxOf(screen, startY + nameOffset + texts.height + gap + bottom)
        } else {
            maxOf(screen, top + gap + header + gap + actions.height + bottom)
        }
        val actionsY = height - bottom - (actions?.height ?: 0)
        val endY = minOf(startY, top + (actionsY - top - header) / 2 + logoHalf)

        layout(width, height) {
            val logoY = lerp(startY, endY, moveProgress())
            logo.place((width - logo.width) / 2, logoY - logo.height / 2)
            texts.place((width - texts.width) / 2, logoY + nameOffset)
            actions?.place(side, actionsY)
        }
    }
}

@Composable
private fun NameAndTagline(modifier: Modifier) {
    Column(
        modifier.padding(horizontal = 16.dp),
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

@Composable
private fun Actions(actions: WelcomeActions, modifier: Modifier) {
    Column(
        modifier.contentWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(buttonSpacing()),
    ) {
        AwareButton(actions.onLoginClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.login_title)) }
        FilledTonalButton(actions.onRegisterClick, Modifier.fillMaxWidth()) { Text(stringResource(R.string.register_title)) }
        TextButton(actions.onGuestClick) { Text(stringResource(R.string.account_continue_as_guest)) }
        Text(
            stringResource(R.string.welcome_guest_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
