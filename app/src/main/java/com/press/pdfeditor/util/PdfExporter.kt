package com.press.pdfeditor.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import com.press.pdfeditor.model.Annotation
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Exports annotations as vector content appended to the ORIGINAL PDF pages (no rasterisation),
 * so existing page content stays selectable/searchable and file size stays small.
 *
 * All annotation coordinates are normalized (0..1, origin top-left of the displayed page).
 * Each page gets a transform so we can draw in "displayed page, origin bottom-left, points" space,
 * which also handles /Rotate and non-zero CropBox origins.
 */
object PdfExporter {

    /** Layout/measurement scale used for Android text layout; positions are divided back to points. */
    private const val LAYOUT_SCALE = 2.5f
    private const val MAX_IMAGE_DIM = 2000

    fun export(
        context: Context,
        source: File,
        annotations: Map<Int, List<Annotation>>,
        output: java.io.OutputStream
    ) {
        PDDocument.load(source).use { doc ->
            for (pageIndex in 0 until doc.numberOfPages) {
                val pageAnns = annotations[pageIndex].orEmpty()
                if (pageAnns.isEmpty()) continue
                drawPage(context, doc, doc.getPage(pageIndex), pageAnns)
            }
            doc.save(output)
        }
    }

    private fun drawPage(context: Context, doc: PDDocument, page: PDPage, anns: List<Annotation>) {
        val box = page.cropBox ?: page.mediaBox
        val llx = box.lowerLeftX
        val lly = box.lowerLeftY
        val w = box.width
        val h = box.height
        val rotation = ((page.rotation % 360) + 360) % 360
        val dispW = if (rotation == 90 || rotation == 270) h else w
        val dispH = if (rotation == 90 || rotation == 270) w else h

        // Maps (X, Y) in displayed-page, bottom-left-origin space to PDF user space.
        val toPdf = when (rotation) {
            90 -> Matrix(0f, 1f, -1f, 0f, llx + w, lly)
            180 -> Matrix(-1f, 0f, 0f, -1f, llx + w, lly + h)
            270 -> Matrix(0f, -1f, 1f, 0f, llx, lly + h)
            else -> Matrix(1f, 0f, 0f, 1f, llx, lly)
        }

        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            cs.transform(toPdf)
            val ctx = PageCtx(doc, cs, dispW, dispH)
            for (ann in anns) {
                try {
                    when (ann) {
                        is Annotation.PathAnnotation -> drawPath(ctx, ann)
                        is Annotation.TextAnnotation -> drawText(ctx, ann)
                        is Annotation.BoxTextAnnotation -> drawBoxText(ctx, ann)
                        is Annotation.ImageAnnotation -> drawImage(context, ctx, ann)
                    }
                } catch (_: Exception) {
                    // Skip a single bad annotation rather than failing the whole export.
                }
            }
        }
    }

    private class PageCtx(val doc: PDDocument, val cs: PDPageContentStream, val w: Float, val h: Float)

    // ---- Paths -------------------------------------------------------------------------------

    private fun drawPath(ctx: PageCtx, ann: Annotation.PathAnnotation) {
        val pts = ann.points
        if (pts.isEmpty()) return
        val cs = ctx.cs
        val alpha = if (ann.isHighlighter) min(ann.color.alpha, 110f / 255f) else ann.color.alpha

        cs.saveGraphicsState()
        setAlpha(ctx, alpha, alpha)
        cs.setStrokingColor(c255(ann.color.red), c255(ann.color.green), c255(ann.color.blue))
        cs.setLineWidth(max(1f / LAYOUT_SCALE, ann.strokeWidth * ctx.w))
        cs.setLineCapStyle(1)
        cs.setLineJoinStyle(1)

        fun px(x: Float) = x * ctx.w
        fun py(y: Float) = (1f - y) * ctx.h

        if (pts.size == 1) {
            val p = pts[0]
            cs.moveTo(px(p.x), py(p.y))
            cs.lineTo(px(p.x) + 0.01f, py(p.y))
        } else {
            var cx = px(pts[0].x)
            var cy = py(pts[0].y)
            cs.moveTo(cx, cy)
            for (j in 1 until pts.size) {
                val prev = pts[j - 1]
                val cur = pts[j]
                val ctrlX = px(prev.x)
                val ctrlY = py(prev.y)
                val endX = px((prev.x + cur.x) / 2f)
                val endY = py((prev.y + cur.y) / 2f)
                // Quadratic -> cubic Bezier.
                cs.curveTo(
                    cx + 2f / 3f * (ctrlX - cx), cy + 2f / 3f * (ctrlY - cy),
                    endX + 2f / 3f * (ctrlX - endX), endY + 2f / 3f * (ctrlY - endY),
                    endX, endY
                )
                cx = endX
                cy = endY
            }
            cs.lineTo(px(pts.last().x), py(pts.last().y))
        }
        cs.stroke()
        cs.restoreGraphicsState()
    }

    // ---- Text --------------------------------------------------------------------------------

    private fun drawText(ctx: PageCtx, ann: Annotation.TextAnnotation) {
        if (ann.text.isEmpty()) return
        val paint = TextPaint().apply {
            color = ann.color.toArgb()
            textSize = ann.fontSize * LAYOUT_SCALE
            letterSpacing = ann.letterSpacing / 10f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
            isSubpixelText = true
            isLinearText = true
        }
        val defaultLineHeight = paint.descent() - paint.ascent()
        val targetLineHeight = ann.fontSize * 1.2f * ann.lineHeightMultiplier * LAYOUT_SCALE
        val maxWidth = max(1, ceil(ann.width * ctx.w * LAYOUT_SCALE).toInt())
        val layout = StaticLayout.Builder
            .obtain(ann.text, 0, ann.text.length, paint, maxWidth)
            .setLineSpacing(targetLineHeight - defaultLineHeight, 1.0f)
            .setIncludePad(false)
            .setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .build()

        val font = PDType1Font.HELVETICA
        if (!canEncode(font, ann.text)) {
            drawLayoutAsImage(ctx, layout, ann.x * ctx.w, ann.y * ctx.h)
            return
        }

        val cs = ctx.cs
        val left = ann.x * ctx.w
        val top = ann.y * ctx.h
        cs.saveGraphicsState()
        setAlpha(ctx, ann.color.alpha, ann.color.alpha)
        for (i in 0 until layout.lineCount) {
            val line = ann.text.substring(layout.getLineStart(i), layout.getLineEnd(i)).trimEnd('\n', '\r')
            if (line.isEmpty()) continue
            val baseline = top + layout.getLineBaseline(i) / LAYOUT_SCALE
            cs.beginText()
            cs.setFont(font, ann.fontSize)
            cs.setNonStrokingColor(c255(ann.color.red), c255(ann.color.green), c255(ann.color.blue))
            cs.setCharacterSpacing(ann.letterSpacing / 10f * ann.fontSize)
            cs.setTextMatrix(Matrix.getTranslateInstance(left, ctx.h - baseline))
            cs.showText(line)
            cs.endText()
        }
        cs.restoreGraphicsState()
    }

    private fun drawBoxText(ctx: PageCtx, ann: Annotation.BoxTextAnnotation) {
        if (ann.text.isEmpty()) return
        val count = ann.boxCount.coerceAtLeast(1)
        val boxX = ann.x * ctx.w
        val boxY = ann.y * ctx.h
        val boxW = ann.width * ctx.w
        val boxH = ann.height * ctx.h
        val cellW = boxW / count

        val paint = TextPaint().apply {
            textSize = ann.fontSize * LAYOUT_SCALE
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        val fm = paint.fontMetrics
        val baselineFromTop = boxH / 2f - (fm.ascent + fm.descent) / 2f / LAYOUT_SCALE

        val font = PDType1Font.HELVETICA_BOLD
        val chars = ann.text.take(count).filter { !it.isWhitespace() }
        val encodable = canEncode(font, chars)
        val cs = ctx.cs

        cs.saveGraphicsState()
        setAlpha(ctx, ann.color.alpha, ann.color.alpha)
        for (c in 0 until count) {
            val ch = ann.text.getOrNull(c) ?: continue
            if (ch.isWhitespace()) continue
            val centerX = boxX + c * cellW + cellW / 2f
            if (encodable) {
                val s = ch.toString()
                val textW = font.getStringWidth(s) / 1000f * ann.fontSize
                cs.beginText()
                cs.setFont(font, ann.fontSize)
                cs.setNonStrokingColor(c255(ann.color.red), c255(ann.color.green), c255(ann.color.blue))
                cs.setTextMatrix(Matrix.getTranslateInstance(centerX - textW / 2f, ctx.h - (boxY + baselineFromTop)))
                cs.showText(s)
                cs.endText()
            } else {
                // Non-Latin glyph: rasterise just this character.
                val p = TextPaint(paint).apply { color = ann.color.toArgb(); textAlign = Paint.Align.CENTER }
                val bmpW = max(1, ceil(cellW * LAYOUT_SCALE).toInt())
                val bmpH = max(1, ceil(boxH * LAYOUT_SCALE).toInt())
                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawText(ch.toString(), bmpW / 2f, baselineFromTop * LAYOUT_SCALE, p)
                drawBitmap(ctx, bmp, centerX - cellW / 2f, boxY, cellW, boxH, alpha = 1f)
                bmp.recycle()
            }
        }
        cs.restoreGraphicsState()
    }

    /** Fallback for text the standard PDF fonts can't encode: embed the laid-out text as a transparent image. */
    private fun drawLayoutAsImage(ctx: PageCtx, layout: StaticLayout, leftPt: Float, topPt: Float) {
        val bmp = Bitmap.createBitmap(max(1, layout.width), max(1, layout.height), Bitmap.Config.ARGB_8888)
        layout.draw(Canvas(bmp))
        drawBitmap(ctx, bmp, leftPt, topPt, bmp.width / LAYOUT_SCALE, bmp.height / LAYOUT_SCALE, alpha = 1f)
        bmp.recycle()
    }

    // ---- Images ------------------------------------------------------------------------------

    private fun drawImage(context: Context, ctx: PageCtx, ann: Annotation.ImageAnnotation) {
        val uri = Uri.parse(ann.uriString)
        val bmp = openStream(context, uri)?.use { stream ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            // Read once to size, again to decode (streams aren't rewindable in general).
            BitmapFactory.decodeStream(stream, null, bounds)
            bounds
        }?.let { bounds ->
            var sample = 1
            while (bounds.outWidth / sample > MAX_IMAGE_DIM * 2 || bounds.outHeight / sample > MAX_IMAGE_DIM * 2) sample *= 2
            openStream(context, uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } ?: return
        drawBitmap(ctx, bmp, ann.x * ctx.w, ann.y * ctx.h, ann.width * ctx.w, ann.height * ctx.h, alpha = 1f)
        bmp.recycle()
    }

    private fun openStream(context: Context, uri: Uri): InputStream? =
        if (uri.scheme == "file") uri.path?.let { FileInputStream(File(it)) }
        else context.contentResolver.openInputStream(uri)

    /** Draws [bmp] into the rect whose top-left is (leftPt, topPt) measured from the page's top-left. */
    private fun drawBitmap(ctx: PageCtx, bmp: Bitmap, leftPt: Float, topPt: Float, wPt: Float, hPt: Float, alpha: Float) {
        val scaled = downscale(bmp)
        val image: PDImageXObject = try {
            if (!scaled.hasAlpha()) JPEGFactory.createFromImage(ctx.doc, scaled, 0.9f)
            else LosslessFactory.createFromImage(ctx.doc, scaled)
        } finally {
            if (scaled !== bmp) scaled.recycle()
        }
        val cs = ctx.cs
        cs.saveGraphicsState()
        if (alpha < 1f) setAlpha(ctx, alpha, alpha)
        cs.drawImage(image, leftPt, ctx.h - topPt - hPt, wPt, hPt)
        cs.restoreGraphicsState()
    }

    private fun downscale(bmp: Bitmap): Bitmap {
        val longest = max(bmp.width, bmp.height)
        if (longest <= MAX_IMAGE_DIM) return bmp
        val s = MAX_IMAGE_DIM.toFloat() / longest
        return Bitmap.createScaledBitmap(bmp, max(1, (bmp.width * s).toInt()), max(1, (bmp.height * s).toInt()), true)
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private fun setAlpha(ctx: PageCtx, stroke: Float, fill: Float) {
        if (stroke >= 1f && fill >= 1f) return
        val gs = PDExtendedGraphicsState().apply {
            strokingAlphaConstant = stroke
            nonStrokingAlphaConstant = fill
        }
        ctx.cs.setGraphicsStateParameters(gs)
    }

    private fun canEncode(font: PDFont, text: String): Boolean = try {
        font.encode(text)
        true
    } catch (_: Exception) {
        false
    }

    private fun c255(v: Float) = (v * 255f).toInt().coerceIn(0, 255)

    private fun Color.toArgb(): Int = android.graphics.Color.argb(c255(alpha), c255(red), c255(green), c255(blue))
}
