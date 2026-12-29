package com.nover.optimizer.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File

object PaletteExtractor {
    /** Extrai uma cor vibrante média de um arquivo de imagem para o Material You. */
    fun extractAccentArgb(imagePath: String?): Int? {
        if (imagePath.isNullOrBlank()) return null
        return try {
            val file = File(imagePath)
            if (!file.exists()) return null
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val small = Bitmap.createScaledBitmap(raw, 24, 24, true)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var count = 0L
            val hsv = FloatArray(3)
            for (y in 0 until small.height) {
                for (x in 0 until small.width) {
                    val c = small.getPixel(x, y)
                    Color.colorToHSV(c, hsv)
                    // Prioriza pixels com alguma saturação e brilho razoável
                    if (hsv[1] > 0.22f && hsv[2] > 0.22f) {
                        rSum += Color.red(c)
                        gSum += Color.green(c)
                        bSum += Color.blue(c)
                        count++
                    }
                }
            }
            if (count == 0L) {
                for (y in 0 until small.height) {
                    for (x in 0 until small.width) {
                        val c = small.getPixel(x, y)
                        rSum += Color.red(c)
                        gSum += Color.green(c)
                        bSum += Color.blue(c)
                        count++
                    }
                }
            }
            val r = (rSum / count).toInt().coerceIn(0, 255)
            val g = (gSum / count).toInt().coerceIn(0, 255)
            val b = (bSum / count).toInt().coerceIn(0, 255)
            Color.rgb(r, g, b)
        } catch (_: Throwable) {
            null
        }
    }
}
