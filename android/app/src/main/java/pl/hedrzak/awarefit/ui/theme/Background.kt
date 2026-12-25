package pl.hedrzak.awarefit.ui.theme

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.random.Random

// Drobne ziarno. Bez niego tak słaby gradient rozpada się na widoczne pierścienie.
// Białe nie zmienia prawie białego tła, więc jasny motyw ma czarne.
private val whiteGrain by lazy { grain(Color.White) }
private val blackGrain by lazy { grain(Color.Black) }

private fun grain(color: Color): ImageBitmap {
    val side = 128
    val random = Random(1)
    val pixels = IntArray(side * side) { color.copy(alpha = random.nextInt(5) / 255f).toArgb() }
    return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Tło ekranów: prawie czarne albo prawie białe, z ledwo widocznym błękitem u góry i fioletem na dole. */
@Composable
fun Modifier.appBackground(): Modifier {
    val colors = AwareColors
    return drawWithCache { drawBackground(colors) }
}

private fun CacheDrawScope.drawBackground(colors: AwarePalette): DrawResult {
    val radius = size.maxDimension * 0.6f
    val top = colors.backgroundTop(Offset(size.width, size.height * 0.12f), radius)
    val bottom = colors.backgroundBottom(Offset(0f, size.height * 0.85f), radius)
    val grain = if (colors.backgroundBase.luminance() > 0.5f) blackGrain else whiteGrain
    val noise = ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    return onDrawBehind {
        drawRect(colors.backgroundBase)
        drawRect(top)
        drawRect(bottom)
        drawRect(noise)
    }
}
