package pl.hedrzak.awarefit.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import pl.hedrzak.awarefit.R

// Material 3 używa tylko wag 400 i 500.
private val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
)

private fun TextStyle.poppins() = copy(fontFamily = Poppins)

/** Skala Material 3 bez zmian w rozmiarach i wagach; inna jest tylko czcionka. */
val AwareTypography = Typography().run {
    Typography(
        displayLarge = displayLarge.poppins(),
        displayMedium = displayMedium.poppins(),
        displaySmall = displaySmall.poppins(),
        headlineLarge = headlineLarge.poppins(),
        headlineMedium = headlineMedium.poppins(),
        headlineSmall = headlineSmall.poppins(),
        titleLarge = titleLarge.poppins(),
        titleMedium = titleMedium.poppins(),
        titleSmall = titleSmall.poppins(),
        bodyLarge = bodyLarge.poppins(),
        bodyMedium = bodyMedium.poppins(),
        bodySmall = bodySmall.poppins(),
        labelLarge = labelLarge.poppins(),
        labelMedium = labelMedium.poppins(),
        labelSmall = labelSmall.poppins(),
    )
}
