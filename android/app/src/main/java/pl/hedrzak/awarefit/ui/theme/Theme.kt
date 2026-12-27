package pl.hedrzak.awarefit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import pl.hedrzak.awarefit.domain.model.SetLevel

// Palety z docs/zasady_ui.md, rozdział 7. Ustawione są wszystkie role, bo dla pominiętej
// biblioteka wstawia własny kolor. Kształty są domyślne z Material 3, typografia w Type.kt.

/** Nasycone wypełnienie głównych przycisków i zatwierdzonej serii, z białym tekstem; takie samo w obu motywach. */
private val Vivid = Color(0xFF3939BD)

private val Accent = Color(0xFF4D8BFF)
private val Background = Color(0xFF04050A)
private val Card = Color(0xFF0D0F19)
private val CardHigh = Color(0xFF161A29)
private val Text = Color(0xFFF3F3F8)

private val darkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF00163F),
    primaryContainer = Vivid,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF9DBBFF),
    onSecondary = Color(0xFF08204A),
    secondaryContainer = Color(0xFF1C2033),
    onSecondaryContainer = Color(0xFFE4E5FF),
    tertiary = Color(0xFF6C6FE0),
    onTertiary = Color(0xFF04050A),
    tertiaryContainer = Color(0xFF0B4A8F),
    onTertiaryContainer = Color(0xFFD6E4FF),
    background = Background,
    onBackground = Text,
    surface = Background,
    onSurface = Text,
    surfaceVariant = CardHigh,
    onSurfaceVariant = Color(0xFFA6A8BC),
    surfaceTint = Accent,
    surfaceDim = Background,
    surfaceBright = Color(0xFF2A3048),
    surfaceContainerLowest = Color(0xFF020308),
    surfaceContainerLow = Color(0xFF090B13),
    surfaceContainer = Card,
    surfaceContainerHigh = CardHigh,
    surfaceContainerHighest = Color(0xFF202538),
    inverseSurface = Color(0xFFE5E6F2),
    inverseOnSurface = Color(0xFF1B1F36),
    inversePrimary = Color(0xFF1B57D0),
    outline = Color(0xFF74778F),
    outlineVariant = Color(0xFF20243A),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF4A0910),
    errorContainer = Color(0xFF7A1F2B),
    onErrorContainer = Color(0xFFFFDAD8),
    scrim = Color.Black,
)

internal val DarkPalette = AwarePalette(
    card = Card,
    backgroundBase = Background,
    topGlow = 0.08f,
    bottomGlow = 0.05f,
    success = Color(0xFF3DDC97),
    record = Color(0xFFF5C451),
    onRecord = Color(0xFF3A2A00),
    above = Color(0xFFE58BE8),
    planCard = Color(0xFF171A3A),
    planFigure = Color(0xFF2A2E5A),
    bar = Color(0xFF4858B2),
    drawingFilter = null,
    muscleFilter = muscleFilter(line = Card, body = Color(0xFF3A4060), highlight = Accent),
    bodyMap = Color(0xFF1B2030),
    figure = Color(0xFF232840),
    muscleLevels = mapOf(
        SetLevel.NONE to Color(0xFF2A3046),
        SetLevel.LOW to Color(0xFF27488C),
        SetLevel.MEDIUM to Color(0xFF3A6BD0),
        SetLevel.HIGH to Color(0xFF7FB0FF),
    ),
)

private val LightAccent = Color(0xFF1D54D0)
private val LightBackground = Color(0xFFF7F8FD)
private val LightCard = Color.White
private val LightCardHigh = Color(0xFFE6E9F6)
private val LightText = Color(0xFF12142A)

private val lightColors = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = Vivid,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF30499C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDADDF6),
    onSecondaryContainer = Color(0xFF1F2358),
    tertiary = Color(0xFF4B4FC4),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6E4FF),
    onTertiaryContainer = Color(0xFF0A3568),
    background = LightBackground,
    onBackground = LightText,
    surface = LightBackground,
    onSurface = LightText,
    surfaceVariant = LightCardHigh,
    onSurfaceVariant = Color(0xFF52566B),
    surfaceTint = LightAccent,
    surfaceDim = Color(0xFFD9DCEA),
    surfaceBright = LightBackground,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardHigh,
    surfaceContainerHighest = Color(0xFFDADEEF),
    inverseSurface = Color(0xFF1C2033),
    inverseOnSurface = Color(0xFFF3F3F8),
    inversePrimary = Color(0xFF9DBBFF),
    outline = Color(0xFF74778F),
    outlineVariant = Color(0xFFC9CDE0),
    error = Color(0xFFB3202F),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD8),
    onErrorContainer = Color(0xFF7A1020),
    scrim = Color.Black,
)

internal val LightPalette = AwarePalette(
    card = LightCard,
    backgroundBase = LightBackground,
    topGlow = 0.07f,
    bottomGlow = 0.05f,
    success = Color(0xFF0A6B42),
    record = Color(0xFF7E5200),
    onRecord = Color.White,
    above = Color(0xFF96298F),
    planCard = Color(0xFFD6DAF8),
    planFigure = Color(0xFFB3B9E8),
    bar = Color(0xFF778BD5),
    drawingFilter = ColorFilter.tint(LightText),
    muscleFilter = muscleFilter(line = Color.White, body = Color(0xFFB6BBCF), highlight = LightAccent),
    bodyMap = Color(0xFFDCE0EE),
    figure = Color(0xFFC6CBDF),
    muscleLevels = mapOf(
        SetLevel.NONE to Color(0xFFC6CBDD),
        SetLevel.LOW to Color(0xFF8AADF0),
        SetLevel.MEDIUM to Color(0xFF4F7BE0),
        SetLevel.HIGH to Color(0xFF163F9E),
    ),
)

@Composable
fun AwareFitTheme(isDark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAwarePalette provides if (isDark) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (isDark) darkColors else lightColors,
            typography = AwareTypography,
            motionScheme = MotionScheme.standard(),
            content = content,
        )
    }
}
