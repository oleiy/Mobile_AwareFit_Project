package pl.hedrzak.awarefit.ui.component

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Obcina przezroczyste marginesy rysunku i wyśrodkowuje go w kwadracie o boku [sidePx].
 * Rysunki ćwiczeń mają różne marginesy, a sam plik zostaje bez zmian.
 */
class TrimTransformation(private val sidePx: Int) : Transformation() {

    override val cacheKey = "trim-$sidePx"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val pixels = IntArray(input.width * input.height)
        input.getPixels(pixels, 0, input.width, 0, 0, input.width, input.height)
        val content = Rect(input.width, input.height, 0, 0)
        pixels.forEachIndexed { index, pixel ->
            if (pixel ushr 24 > 16) {
                val x = index % input.width
                val y = index / input.width
                content.left = minOf(content.left, x)
                content.top = minOf(content.top, y)
                content.right = maxOf(content.right, x + 1)
                content.bottom = maxOf(content.bottom, y + 1)
            }
        }
        if (content.isEmpty) return input

        val scale = sidePx.toFloat() / maxOf(content.width(), content.height())
        val width = content.width() * scale
        val height = content.height() * scale
        val left = (sidePx - width) / 2
        val top = (sidePx - height) / 2
        val output = createBitmap(sidePx, sidePx)
        Canvas(output).drawBitmap(
            input,
            content,
            RectF(left, top, left + width, top + height),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        return output
    }
}
