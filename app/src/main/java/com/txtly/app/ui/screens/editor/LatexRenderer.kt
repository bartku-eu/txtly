package com.txtly.app.ui.screens.editor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import ru.noties.jlatexmath.JLatexMathDrawable

/**
 * Renders LaTeX formulas to bitmaps for the markdown preview.
 * Rendering is fully offline (fonts are bundled inside jlatexmath-android).
 */
object LatexRenderer {

    private const val MAX_CACHE_ENTRIES = 64

    private val cache = LruCache<String, Bitmap>(MAX_CACHE_ENTRIES)
    private val failed = LinkedHashSet<String>()

    fun render(latex: String, textSizePx: Float, colorArgb: Int): Bitmap? {
        if (latex.isBlank()) return null
        val key = "$textSizePx|$colorArgb|$latex"
        cache.get(key)?.let { return it }
        if (failed.contains(key)) return null

        return try {
            val drawable = JLatexMathDrawable.builder(latex)
                .textSize(textSizePx)
                .color(colorArgb)
                .build()
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            cache.put(key, bitmap)
            bitmap
        } catch (t: Throwable) {
            // Invalid formula: remember the failure and let the caller fall back to raw text.
            if (failed.size >= 256) failed.clear()
            failed.add(key)
            null
        }
    }
}
