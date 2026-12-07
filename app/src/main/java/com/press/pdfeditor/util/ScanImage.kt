package com.press.pdfeditor.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Image helpers for the in-app document scanner. */
object ScanImage {

    /** Decodes [file] (honouring EXIF rotation) so its longest side is at most [maxSide] pixels. */
    fun loadOriented(file: File, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val bmp = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val degrees = when (
            ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        return if (degrees == 0f) bmp else rotate(bmp, degrees)
    }

    fun rotate(src: Bitmap, degrees: Float): Bitmap {
        val m = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    /**
     * Flattens the quadrilateral [corners] (normalised 0..1 in [src], order: top-left, top-right,
     * bottom-right, bottom-left) into an upright rectangle.
     */
    fun warp(src: Bitmap, corners: List<PointF>, maxSide: Int = 2000): Bitmap {
        require(corners.size == 4)
        val pts = corners.map { PointF(it.x * src.width, it.y * src.height) }
        val top = dist(pts[0], pts[1])
        val bottom = dist(pts[3], pts[2])
        val left = dist(pts[0], pts[3])
        val right = dist(pts[1], pts[2])
        var w = max(top, bottom).coerceAtLeast(16f)
        var h = max(left, right).coerceAtLeast(16f)
        val k = maxSide / max(w, h)
        if (k < 1f) { w *= k; h *= k }
        val outW = w.roundToInt().coerceAtLeast(16)
        val outH = h.roundToInt().coerceAtLeast(16)

        val srcPts = floatArrayOf(pts[0].x, pts[0].y, pts[1].x, pts[1].y, pts[2].x, pts[2].y, pts[3].x, pts[3].y)
        val dstPts = floatArrayOf(0f, 0f, outW.toFloat(), 0f, outW.toFloat(), outH.toFloat(), 0f, outH.toFloat())
        val m = Matrix()
        m.setPolyToPoly(srcPts, 0, dstPts, 0, 4)

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        Canvas(out).apply {
            drawColor(android.graphics.Color.WHITE)
            drawBitmap(src, m, paint)
        }
        return out
    }

    enum class ScanLook { ORIGINAL, AUTO, BW }

    /** Flattens the page, then applies [look] with [brightness] in -1..1. */
    fun render(src: Bitmap, corners: List<PointF>, look: ScanLook, brightness: Float, maxSide: Int = 2000): Bitmap =
        applyLook(warp(src, corners, maxSide), look, brightness)

    /**
     * Gives a photo of a page the look of a flatbed scan.
     *  - AUTO: the paper's lighting is estimated across the page and divided out, so shadows and uneven light vanish,
     *    paper turns white and colours stay.
     *  - BW: the same, then pushed to crisp black on white.
     *  - ORIGINAL: only the brightness shift.
     * [brightness] (-1..1) makes the result lighter or darker. Modifies and returns [bmp] (must be mutable).
     */
    fun applyLook(bmp: Bitmap, look: ScanLook, brightness: Float): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val lut = IntArray(256)
        for (v in 0..255) {
            lut[v] = when (look) {
                ScanLook.ORIGINAL -> v + (brightness * 60f).toInt()
                ScanLook.AUTO -> {
                    val x = (v / 240f).coerceAtMost(1f)
                    (Math.pow(x.toDouble(), 1.35) * 255.0 + brightness * 60f).toInt()
                }
                ScanLook.BW -> {
                    val t = 150f - brightness * 60f
                    ((v - (t - 25f)) / 50f * 255f).toInt()
                }
            }.coerceIn(0, 255)
        }
        if (look == ScanLook.ORIGINAL) {
            for (i in px.indices) {
                val c = px[i]
                px[i] = (c and -0x1000000) or (lut[(c shr 16) and 0xFF] shl 16) or (lut[(c shr 8) and 0xFF] shl 8) or lut[c and 0xFF]
            }
        } else {
            val bg = estimateBackground(px, w, h)
            for (i in px.indices) {
                val c = px[i]
                val b = bg[i]
                val r = (((c shr 16) and 0xFF) * 255 / max((b shr 16) and 0xFF, 50)).coerceAtMost(255)
                val g = (((c shr 8) and 0xFF) * 255 / max((b shr 8) and 0xFF, 50)).coerceAtMost(255)
                val bl = ((c and 0xFF) * 255 / max(b and 0xFF, 50)).coerceAtMost(255)
                if (look == ScanLook.BW) {
                    val gray = lut[(r * 299 + g * 587 + bl * 114) / 1000]
                    px[i] = -0x1000000 or (gray shl 16) or (gray shl 8) or gray
                } else {
                    px[i] = -0x1000000 or (lut[r] shl 16) or (lut[g] shl 8) or lut[bl]
                }
            }
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        return bmp
    }

    /** Per-pixel paper colour: a high percentile of each cell (ink is the minority), smoothed and scaled up. */
    private fun estimateBackground(px: IntArray, w: Int, h: Int): IntArray {
        val cell = max(12, w / 30)
        val gw = (w + cell - 1) / cell
        val gh = (h + cell - 1) / cell
        val grid = Array(3) { FloatArray(gw * gh) }
        val hist = Array(3) { IntArray(256) }
        for (gy in 0 until gh) for (gx in 0 until gw) {
            for (c in 0..2) java.util.Arrays.fill(hist[c], 0)
            var n = 0
            val y1 = minOf((gy + 1) * cell, h)
            val x1 = minOf((gx + 1) * cell, w)
            var y = gy * cell
            while (y < y1) {
                var x = gx * cell
                while (x < x1) {
                    val c = px[y * w + x]
                    hist[0][(c shr 16) and 0xFF]++
                    hist[1][(c shr 8) and 0xFF]++
                    hist[2][c and 0xFF]++
                    n++
                    x += 2
                }
                y += 2
            }
            val target = (n * 0.9f).toInt()
            for (c in 0..2) {
                var acc = 0
                var level = 255
                for (v in 0..255) { acc += hist[c][v]; if (acc >= target) { level = v; break } }
                grid[c][gy * gw + gx] = level.toFloat()
            }
        }
        repeat(2) { for (c in 0..2) grid[c] = boxBlur(grid[c], gw, gh) }
        val small = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888)
        val smallPx = IntArray(gw * gh) {
            -0x1000000 or (grid[0][it].toInt() shl 16) or (grid[1][it].toInt() shl 8) or grid[2][it].toInt()
        }
        small.setPixels(smallPx, 0, gw, 0, 0, gw, gh)
        val big = Bitmap.createScaledBitmap(small, w, h, true)
        val out = IntArray(w * h)
        big.getPixels(out, 0, w, 0, 0, w, h)
        small.recycle()
        if (big !== small) big.recycle()
        return out
    }

    private fun boxBlur(src: FloatArray, w: Int, h: Int): FloatArray {
        val out = FloatArray(src.size)
        for (y in 0 until h) for (x in 0 until w) {
            var sum = 0f
            var n = 0
            for (dy in -1..1) for (dx in -1..1) {
                val xx = x + dx
                val yy = y + dy
                if (xx in 0 until w && yy in 0 until h) { sum += src[yy * w + xx]; n++ }
            }
            out[y * w + x] = sum / n
        }
        return out
    }

    private fun dist(a: PointF, b: PointF) = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()).toFloat()

    fun saveJpeg(bmp: Bitmap, file: File, quality: Int = 88) {
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.JPEG, quality, it) }
    }

    /** Builds a PDF with one page per JPEG, each 595 pt wide with the image's aspect ratio. */
    fun buildPdf(pages: List<File>, output: File) {
        val doc = PdfDocument()
        try {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            pages.forEachIndexed { i, f ->
                val bmp = BitmapFactory.decodeFile(f.path) ?: return@forEachIndexed
                val pageW = 595
                val pageH = (pageW * bmp.height.toFloat() / bmp.width).roundToInt().coerceAtLeast(100)
                val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, i + 1).create())
                page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, pageW.toFloat(), pageH.toFloat()), paint)
                doc.finishPage(page)
                bmp.recycle()
            }
            FileOutputStream(output).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
    }
}
