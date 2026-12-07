package com.press.pdfeditor

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.press.pdfeditor.util.PdfTextEditor
import com.press.pdfeditor.util.PdfTextExtractor
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class PdfTextEditorTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun samplePdf(): PDDocument {
        val doc = PDDocument()
        val page = PDPage(PDRectangle.A4)
        doc.addPage(page)
        PDPageContentStream(doc, page).use { cs ->
            cs.beginText()
            cs.setFont(PDType1Font.HELVETICA, 14f)
            cs.setTextMatrix(Matrix.getTranslateInstance(72f, 700f))
            cs.showText("Hello world")
            cs.setTextMatrix(Matrix.getTranslateInstance(72f, 660f))
            cs.showText("Second line")
            cs.setTextMatrix(Matrix.getTranslateInstance(72f, 600f))
            cs.showText("Name:")
            cs.setTextMatrix(Matrix.getTranslateInstance(300f, 600f))
            cs.showText("Value")
            cs.endText()
        }
        return doc
    }

    /** Round-trips through save/load, like the app does after each edit. */
    private fun reload(doc: PDDocument): PDDocument {
        val bos = ByteArrayOutputStream()
        doc.save(bos)
        doc.close()
        return PDDocument.load(bos.toByteArray())
    }

    private fun fallback(doc: PDDocument): () -> PDFont = {
        context.assets.open("fonts/Roboto-Regular.ttf").use { PDType0Font.load(doc, it, false) }
    }

    @Test
    fun replacesTextInPlaceWithoutTouchingOtherLines() {
        var doc = reload(samplePdf())
        val runs = PdfTextExtractor.extract(doc, 0)
        val hello = runs.first { it.text == "Hello world" }
        assertTrue(hello.editable)

        val outcome = PdfTextEditor.replaceRun(doc, hello, "Hello there, friend", fallback(doc))
        assertFalse(outcome.fontChanged)
        doc = reload(doc)

        val after = PdfTextExtractor.extract(doc, 0).map { it.text }
        assertTrue("edited text missing: $after", "Hello there, friend" in after)
        assertFalse("old text still present: $after", "Hello world" in after)
        assertTrue("Second line" in after)

        // Old glyphs must be gone from the stream (not merely covered).
        val raw = PDFTextStripper().getText(doc)
        assertFalse(raw.contains("Hello world"))
    }

    @Test
    fun keepsFollowingTextOnTheSameLineInPlace() {
        var doc = reload(samplePdf())
        val before = PdfTextExtractor.extract(doc, 0)
        val valueBefore = before.first { it.text == "Value" }
        val name = before.first { it.text == "Name:" }

        PdfTextEditor.replaceRun(doc, name, "A much longer label:", fallback(doc))
        doc = reload(doc)

        val after = PdfTextExtractor.extract(doc, 0)
        val valueAfter = after.first { it.text == "Value" }
        assertEquals(valueBefore.x, valueAfter.x, 0.0005f)
        assertEquals(valueBefore.y, valueAfter.y, 0.0005f)
        assertNotNull(after.firstOrNull { it.text == "A much longer label:" })
    }

    private fun renderPng(pdf: java.io.File, name: String) {
        val pfd = android.os.ParcelFileDescriptor.open(pdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        android.graphics.pdf.PdfRenderer(pfd).use { r ->
            r.openPage(0).use { page ->
                val bmp = android.graphics.Bitmap.createBitmap(page.width * 2, page.height * 2, android.graphics.Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                java.io.File(context.getExternalFilesDir(null), name).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    @Test
    fun renderFallbackVariants() {
        for (subset in listOf(true, false)) {
            val doc = reload(samplePdf())
            val second = PdfTextExtractor.extract(doc, 0).first { it.text == "Second line" }
            PdfTextEditor.replaceRun(doc, second, "Привет мир", {
                context.assets.open("fonts/Roboto-Regular.ttf").use { PDType0Font.load(doc, it, subset) }
            })
            val f = java.io.File(context.getExternalFilesDir(null), "variant_$subset.pdf")
            doc.save(f)
            renderPng(f, "variant_$subset.png")
        }
    }

    @Test
    fun usesFallbackFontWhenOriginalCannotEncode() {
        var doc = reload(samplePdf())
        val second = PdfTextExtractor.extract(doc, 0).first { it.text == "Second line" }

        val outcome = PdfTextEditor.replaceRun(doc, second, "Привет мир", fallback(doc))
        assertTrue(outcome.fontChanged)
        doc.save(java.io.File(context.getExternalFilesDir(null), "fallback.pdf"))
        doc = reload(doc)

        val after = PdfTextExtractor.extract(doc, 0).map { it.text }
        assertTrue("fallback text missing: $after", "Привет мир" in after)
        assertTrue("Hello world" in after)
    }

    @Test
    fun mergedAndExtractedPagesKeepTheirText() {
        // Source documents come from Android's own PdfDocument (Type3 fonts) and from PDFBox (Helvetica).
        val androidFile = com.press.pdfeditor.util.SamplePdfGenerator.createSamplePdf(context)
        val a = PDDocument.load(androidFile)
        val b = reload(samplePdf())

        // Merge: append all of b's pages to a.
        val before = a.numberOfPages
        for (page in b.pages) a.importPage(page)
        assertEquals(before + 1, a.numberOfPages)
        val merged = File(context.cacheDir, "merged_test.pdf")
        a.save(merged)
        a.close(); b.close()

        val m = PDDocument.load(merged)
        assertEquals(before + 1, m.numberOfPages)
        assertTrue(PdfTextExtractor.extract(m, 0).any { it.text.contains("PDF Editor Pro") })
        assertTrue("imported page lost its text", PdfTextExtractor.extract(m, before).any { it.text == "Hello world" })

        // Extract pages 0 and the imported one into a new document.
        val out = File(context.cacheDir, "extract_test.pdf")
        PDDocument().use { e ->
            e.importPage(m.getPage(before))
            e.importPage(m.getPage(0))
            e.save(out)
        }
        m.close()
        val x = PDDocument.load(out)
        assertEquals(2, x.numberOfPages)
        assertTrue(PdfTextExtractor.extract(x, 0).any { it.text == "Hello world" })
        assertTrue(PdfTextExtractor.extract(x, 1).any { it.text.contains("PDF Editor Pro") })
        x.close()
    }

    @Test
    fun reusesEmbeddedFallbackFontAcrossEdits() {
        var doc = reload(samplePdf())
        fun provider(d: PDDocument): () -> PDFont = {
            PdfTextEditor.findEmbeddedFont(d, "Roboto-Regular")
                ?: context.assets.open("fonts/Roboto-Regular.ttf").use { PDType0Font.load(d, it, false) }
        }
        val first = PdfTextExtractor.extract(doc, 0).first { it.text == "Second line" }
        PdfTextEditor.replaceRun(doc, first, "Привет", provider(doc))
        doc = reload(doc)
        val sizeAfterFirst = ByteArrayOutputStream().also { doc.save(it) }.size()

        val second = PdfTextExtractor.extract(doc, 0).first { it.text == "Привет" }
        PdfTextEditor.replaceRun(doc, second, "Мир", provider(doc))
        doc = reload(doc)
        val sizeAfterSecond = ByteArrayOutputStream().also { doc.save(it) }.size()

        assertTrue("font embedded twice: $sizeAfterFirst -> $sizeAfterSecond", sizeAfterSecond < sizeAfterFirst + 100_000)
        assertTrue("Мир" in PdfTextExtractor.extract(doc, 0).map { it.text })
    }
}

@RunWith(AndroidJUnit4::class)
class SamplePdfEditTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun editsTextInAndroidGeneratedPdf() {
        val file = com.press.pdfeditor.util.SamplePdfGenerator.createSamplePdf(context)
        val doc = PDDocument.load(file)
        val runs = PdfTextExtractor.extract(doc, 0)
        val res = doc.getPage(0).resources
        val fonts = res.fontNames.map { n -> n.name + "=" + res.getFont(n).javaClass.simpleName + "/" + res.getFont(n).name }
        val run = runs.first { it.text.startsWith("Sample Document") }
        val msg = "fonts=$fonts run=$run"
        android.util.Log.i("SampleEdit", msg)
        try {
            val out = PdfTextEditor.replaceRun(doc, run, "Sample Document for Editing", {
                PdfTextEditor.findEmbeddedFont(doc, "Roboto-Regular")
                    ?: context.assets.open("fonts/Roboto-Regular.ttf").use { PDType0Font.load(doc, it, false) }
            })
            assertTrue(out.fontChanged)
            val f = java.io.File(context.getExternalFilesDir(null), "sample_edited.pdf")
            doc.save(f)
            doc.close()
            val reloaded = PDDocument.load(f)
            val after = PdfTextExtractor.extract(reloaded, 0).map { it.text }
            assertTrue("edited text missing: $after", "Sample Document for Editing" in after)
            assertFalse("old text still present: $after", after.any { it.contains("Viewing") })
            assertTrue("other lines lost: $after", after.any { it.contains("Features:") })
            val pfd = android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            android.graphics.pdf.PdfRenderer(pfd).use { r ->
                r.openPage(0).use { page ->
                    val bmp = android.graphics.Bitmap.createBitmap(page.width, page.height, android.graphics.Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    java.io.File(context.getExternalFilesDir(null), "sample_edited.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
        } catch (e: Exception) {
            throw AssertionError("$msg -> ${e.message}", e)
        }
    }
}
