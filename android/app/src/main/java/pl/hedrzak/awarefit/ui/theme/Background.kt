package pl.hedrzak.awarefit.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.random.Random

/** Drobne ziarno. Bez niego tak ciemny gradient rozpada się na widoczne pierścienie. */
private val grain by lazy {
    val side = 128
    val random = Random(1)
    val pixels = IntArray(side * side) { Color.White.copy(alpha = random.nextInt(5) / 255f).value.shr(32).toInt() }
    Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Tło ekranów: prawie czarne, z ledwo widocznym błękitem u góry i fioletem na dole. */
fun Modifier.appBackground(): Modifier = drawWithCache {
    val radius = size.maxDimension * 0.6f
    val top = AwareColors.backgroundTop(Offset(size.width, size.height * 0.12f), radius)
    val bottom = AwareColors.backgroundBottom(Offset(0f, size.height * 0.85f), radius)
    val noise = ShaderBrush(ImageShader(grain, TileMode.Repeated, TileMode.Repeated))
    onDrawBehind {
        drawRect(AwareColors.backgroundBase)
        drawRect(top)
        drawRect(bottom)
        drawRect(noise)
    }
}
