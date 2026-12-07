package com.press.pdfeditor.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max

/**
 * Detects blurry scans. Sharpness is the variance of the Laplacian (edge energy), measured per tile; a page
 * counts as sharp if its sharpest tiles are sharp, so large white margins don't make a clear page look blurry.
 */
object ImageSharpness {

    /** Tile-variance level below which a page is considered blurry (calibrated on rendered text pages at ~1000 px wide: sharp ~14000, slightly soft ~2300, clearly blurry ~500). */
    const val BLUR_THRESHOLD = 800f

    private const val TILE = 48
    private const val MIN_CONTRAST = 10f

    /** Result for one image: [score] is the sharp-tile variance; null when the page has too little content to judge. */
    data class Result(val score: Float?, val blurry: Boolean)

    fun analyze(gray: IntArray, width: Int, height: Int): Result {
        if (width < TILE * 2 || height < TILE * 2) return Result(null, false)

        // Almost uniform images (blank pages) carry no information about focus.
        var sum = 0.0
        var sumSq = 0.0
        for (v in gray) { sum += v; sumSq += v.toDouble() * v }
        val mean = sum / gray.size
        val std = Math.sqrt(max(0.0, sumSq / gray.size - mean * mean)).toFloat()
        if (std < MIN_CONTRAST) return Result(null, false)

        val tileScores = ArrayList<Float>()
        var ty = 1
        while (ty + TILE < height - 1) {
            var tx = 1
            while (tx + TILE < width - 1) {
                tileScores += laplacianVariance(gray, width, tx, ty)
                tx += TILE
            }
            ty += TILE
        }
        if (tileScores.isEmpty()) return Result(null, false)
        // Average of the sharpest few tiles: robust to sparse pages and to a single noisy tile.
        tileScores.sortDescending()
        val top = max(3, tileScores.size / 50).coerceAtMost(tileScores.size)
        val score = tileScores.take(top).average().toFloat()
        return Result(score, score < BLUR_THRESHOLD)
    }

    private fun laplacianVariance(g: IntArray, w: Int, x0: Int, y0: Int): Float {
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in y0 until y0 + TILE) {
            for (x in x0 until x0 + TILE) {
                val i = y * w + x
                val l = 4 * g[i] - g[i - 1] - g[i + 1] - g[i - w] - g[i + w]
                sum += l
                sumSq += l.toDouble() * l
                n++
            }
        }
        val mean = sum / n
        return (sumSq / n - mean * mean).toFloat()
    }

    fun analyze(bitmap: Bitmap): Result {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        val gray = IntArray(w * h) {
            val c = px[it]
            (((c shr 16) and 0xFF) * 299 + ((c shr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
        }
        return analyze(gray, w, h)
    }

    /** Decodes [uri] at about 1000 px wide (so scores are comparable between devices) and analyses it. */
    fun analyze(context: Context, uri: Uri): Result? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 1000) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        bmp?.let { analyze(it).also { _ -> it.recycle() } }
    } catch (_: Exception) {
        null
    }
}
