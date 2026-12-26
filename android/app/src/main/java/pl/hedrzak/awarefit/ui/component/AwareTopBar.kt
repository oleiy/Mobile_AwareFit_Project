package pl.hedrzak.awarefit.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import pl.hedrzak.awarefit.ui.theme.AwareColors

/** Przy tak dużym tekście podtytuł dostaje drugi wiersz. */
private const val LARGE_FONT = 1.3f

/** W zakładkach zawartość paska stoi niżej, bliżej kart. Cały pasek ma wtedy 76 dp zamiast 64. */
private val TAB_TOP_SPACE = 28.dp
private val TAB_BOTTOM_SPACE = 0.dp
private val TAB_HEIGHT = 56.dp

/** Odstęp pierwszej karty od paska zakładki; mniejszy niż zwykłe 16 dp, bo sam pasek jest wyższy. */
val TabContentTop = 8.dp

/**
 * Górny pasek wspólny dla wszystkich ekranów. [subtitle] pokazuje tylko Start.
 * W zakładkach ([isTab]) na górze treści pasek nie jest [isSolid]: leży prosto na tle, a kolor i linię dostaje
 * po przewinięciu. Avatar, tekst i dzwonek się przy tym nie ruszają.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AwareTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isTab: Boolean = false,
    isSolid: Boolean = true,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val density = LocalDensity.current
    val subtitleLines = if (density.fontScale >= LARGE_FONT) 2 else 1
    val minHeight = if (isTab) TAB_HEIGHT else TopAppBarDefaults.TopAppBarExpandedHeight
    val height = if (subtitle == null) {
        minHeight
    } else {
        // Tytuł ma wiersz 28 sp, a podtytuł 16 sp; przy dużym tekście pasek musi urosnąć.
        max(minHeight, with(density) { (28 + 16 * subtitleLines).sp.toDp() } + 12.dp)
    }
    val bar = AwareColors.surfaceBar
    val solidity by animateFloatAsState(if (isSolid) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec())
    Column(modifier.drawBehind { drawRect(bar, alpha = solidity) }) {
        TopAppBar(
            modifier = if (isTab) Modifier.padding(top = TAB_TOP_SPACE, bottom = TAB_BOTTOM_SPACE) else Modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            title = {
                Column(
                    Modifier.semantics(mergeDescendants = true) { heading() },
                    // Wiersz tytułu ma pod literami zapas, przez który podtytuł wyglądał na oderwany i stał za blisko linii.
                    verticalArrangement = Arrangement.spacedBy((-4).dp),
                ) {
                    ShrinkingText(title, LocalTextStyle.current)
                    subtitle?.let {
                        ShrinkingText(
                            it,
                            MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            subtitleLines,
                        )
                    }
                }
            },
            expandedHeight = height,
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        // Linia oddziela pasek od treści, tak samo jak nad dolnym menu.
        HorizontalDivider(Modifier.graphicsLayer { alpha = solidity }, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Zgłasza, czy treść jest przewinięta, żeby pasek nad nią wiedział, kiedy dostać kolor. */
@Composable
fun ScrolledEffect(onChange: (Boolean) -> Unit, isScrolled: () -> Boolean) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentIsScrolled by rememberUpdatedState(isScrolled)
    LaunchedEffect(Unit) { snapshotFlow { currentIsScrolled() }.collect { currentOnChange(it) } }
}

/** Gdy brakuje miejsca, tekst się zmniejsza, zamiast tracić litery. */
@Composable
private fun ShrinkingText(text: String, style: TextStyle, maxLines: Int = 1) = Text(
    text,
    style = style,
    autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.4f, maxFontSize = style.fontSize),
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
)
