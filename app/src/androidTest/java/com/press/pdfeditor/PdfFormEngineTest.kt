package com.press.pdfeditor

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.press.pdfeditor.model.FormEdit
import com.press.pdfeditor.model.FormFieldType
import com.press.pdfeditor.util.PdfFormEngine
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDAppearanceContentStream
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceEntry
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDComboBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class PdfFormEngineTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun boxStream(doc: PDDocument, on: Boolean): PDAppearanceStream {
        val s = PDAppearanceStream(doc)
        s.bBox = PDRectangle(0f, 0f, 20f, 20f)
        PDAppearanceContentStream(s).use { cs ->
            cs.addRect(0.5f, 0.5f, 19f, 19f)
            cs.stroke()
            if (on) {
                cs.moveTo(3f, 3f); cs.lineTo(17f, 17f)
                cs.moveTo(3f, 17f); cs.lineTo(17f, 3f)
                cs.stroke()
            }
        }
        return s
    }

    private fun toggleAp(doc: PDDocument, onName: String): PDAppearanceDictionary {
        val d = COSDictionary()
        d.setItem(COSName.getPDFName(onName), boxStream(doc, true))
        d.setItem(COSName.getPDFName("Off"), boxStream(doc, false))
        return PDAppearanceDictionary().also { it.setNormalAppearance(PDAppearanceEntry(d)) }
    }

    private fun widget(page: PDPage, rect: PDRectangle): PDAnnotationWidget {
        val w = PDAnnotationWidget()
        w.rectangle = rect
        w.page = page
        w.isPrinted = true
        page.annotations.add(w)
        return w
    }

    /** A one-page form with text, multiline text, checkbox, radio group (2 widgets), combo box and signature field. */
    private fun formPdf(): PDDocument {
        val doc = PDDocument()
        val page = PDPage(PDRectangle.A4)
        doc.addPage(page)
        val form = PDAcroForm(doc)
        doc.documentCatalog.acroForm = form
        val res = PDResources()
        res.put(COSName.getPDFName("Helv"), PDType1Font.HELVETICA)
        form.defaultResources = res
        form.defaultAppearance = "/Helv 0 Tf 0 g"
        val fields = ArrayList<PDField>()

        val name = PDTextField(form)
        name.partialName = "fullName"
        name.defaultAppearance = "/Helv 12 Tf 0 g"
        name.widgets = listOf(widget(page, PDRectangle(72f, 700f, 250f, 24f)))
        fields += name

        val notes = PDTextField(form)
        notes.partialName = "notes"
        notes.isMultiline = true
        notes.defaultAppearance = "/Helv 11 Tf 0 g"
        notes.widgets = listOf(widget(page, PDRectangle(72f, 600f, 250f, 70f)))
        fields += notes

        val agree = PDCheckBox(form)
        agree.partialName = "agree"
        val aw = widget(page, PDRectangle(72f, 560f, 20f, 20f))
        aw.appearance = toggleAp(doc, "Yes")
        aw.setAppearanceState("Off")
        agree.widgets = listOf(aw)
        fields += agree

        val radio = PDRadioButton(form)
        radio.partialName = "size"
        val r1 = widget(page, PDRectangle(72f, 520f, 20f, 20f)); r1.appearance = toggleAp(doc, "Small"); r1.setAppearanceState("Off")
        val r2 = widget(page, PDRectangle(120f, 520f, 20f, 20f)); r2.appearance = toggleAp(doc, "Large"); r2.setAppearanceState("Off")
        radio.widgets = listOf(r1, r2)
        radio.setExportValues(listOf("Small", "Large"))
        fields += radio

        val combo = PDComboBox(form)
        combo.partialName = "color"
        combo.defaultAppearance = "/Helv 12 Tf 0 g"
        combo.options = listOf("Red", "Green", "Blue")
        combo.widgets = listOf(widget(page, PDRectangle(72f, 480f, 150f, 24f)))
        fields += combo

        val sig = PDSignatureField(form)
        sig.partialName = "signature"
        sig.widgets = listOf(widget(page, PDRectangle(72f, 400f, 200f, 50f)))
        fields += sig

        form.fields = fields
        return doc
    }

    private fun reload(doc: PDDocument): PDDocument {
        val bos = ByteArrayOutputStream()
        doc.save(bos)
        doc.close()
        return PDDocument.load(bos.toByteArray())
    }

    /** Writes an unfilled sample form to app storage so it can be pulled and opened manually in the app. */
    @Test
    fun writeBlankSampleForm() {
        val doc = formPdf()
        val page = doc.getPage(0)
        com.tom_roush.pdfbox.pdmodel.PDPageContentStream(doc, page, com.tom_roush.pdfbox.pdmodel.PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
            cs.beginText(); cs.setFont(PDType1Font.HELVETICA_BOLD, 18f); cs.newLineAtOffset(72f, 780f); cs.showText("Sample Registration Form"); cs.endText()
            cs.setFont(PDType1Font.HELVETICA, 10f)
            fun label(t: String, x: Float, y: Float) { cs.beginText(); cs.newLineAtOffset(x, y); cs.showText(t); cs.endText() }
            label("Full name", 72f, 730f); label("Notes", 72f, 676f); label("I agree to the terms", 100f, 566f)
            label("Small", 96f, 526f); label("Large", 144f, 526f); label("Favourite colour", 72f, 510f); label("Signature", 72f, 456f)
        }
        doc.save(File(context.getExternalFilesDir(null), "sample_form.pdf"))
        doc.close()
    }

    /** A fillable form padded past the 30 MB scan limit, for checking the "large file" notice. */
    @Test
    fun writeLargeSampleForm() {
        val doc = formPdf()
        val big = com.tom_roush.pdfbox.pdmodel.common.PDStream(doc)
        big.createOutputStream().use { out ->
            val chunk = ByteArray(1024 * 1024)
            java.util.Random(1).nextBytes(chunk)
            repeat(32) { out.write(chunk) }
        }
        doc.getPage(0).cosObject.setItem(COSName.getPDFName("PaddingData"), big.cosObject)
        doc.save(File(context.getExternalFilesDir(null), "large_form.pdf"))
        doc.close()
    }

    @Test
    fun detectsAllFieldTypesWithPageRects() {
        val doc = reload(formPdf())
        assertTrue(PdfFormEngine.hasFillableFields(doc))
        val widgets = PdfFormEngine.extract(doc)[0].orEmpty()
        assertEquals(7, widgets.size)
        val byType = widgets.groupBy { it.type }
        assertEquals(2, byType[FormFieldType.TEXT]!!.size)
        assertEquals(1, byType[FormFieldType.CHECKBOX]!!.size)
        assertEquals(2, byType[FormFieldType.RADIO]!!.size)
        assertEquals(setOf("Small", "Large"), byType[FormFieldType.RADIO]!!.map { it.onValue }.toSet())
        assertEquals(listOf("Red", "Green", "Blue"), byType[FormFieldType.CHOICE]!![0].options)
        assertEquals(1, byType[FormFieldType.SIGNATURE]!!.size)

        // Name field: x=72pt of 595 wide, top = 842-(700+24).
        val n = widgets.first { it.fieldName == "fullName" }
        assertEquals(72f / 595f, n.x, 0.002f)
        assertEquals((842f - 724f) / 842f, n.y, 0.002f)
        assertEquals(250f / 595f, n.width, 0.002f)
        // Reading order is top to bottom.
        assertTrue(widgets.map { it.y }.zipWithNext().all { (a, b) -> a <= b })
        doc.close()
    }

    @Test
    fun filledValuesPersistAndRender() {
        var doc = reload(formPdf())
        PdfFormEngine.apply(doc, FormEdit.SetText("fullName", "Jane Doe"))
        PdfFormEngine.apply(doc, FormEdit.SetText("notes", "Line one\nLine two"))
        PdfFormEngine.apply(doc, FormEdit.SetChecked("agree", true))
        PdfFormEngine.apply(doc, FormEdit.SelectRadio("size", "Large"))
        PdfFormEngine.apply(doc, FormEdit.SetChoice("color", "Blue"))
        val f = File(context.getExternalFilesDir(null), "filled_form.pdf")
        doc.save(f)
        doc.close()

        doc = PDDocument.load(f)
        val w = PdfFormEngine.extract(doc)[0]!!
        assertEquals("Jane Doe", w.first { it.fieldName == "fullName" }.value)
        assertTrue(w.first { it.fieldName == "notes" }.value.contains("Line two"))
        assertTrue(w.first { it.fieldName == "agree" }.checked)
        assertFalse(w.first { it.fieldName == "size" && it.onValue == "Small" }.checked)
        assertTrue(w.first { it.fieldName == "size" && it.onValue == "Large" }.checked)
        assertEquals("Blue", w.first { it.fieldName == "color" }.value)
        doc.close()

        // Render with the same renderer the app uses; pdfium must show the generated appearances.
        val pfd = android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        android.graphics.pdf.PdfRenderer(pfd).use { r ->
            r.openPage(0).use { page ->
                val bmp = android.graphics.Bitmap.createBitmap(page.width * 2, page.height * 2, android.graphics.Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                File(context.getExternalFilesDir(null), "filled_form.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    @Test
    fun missingFieldsAreRejectedAndPlainPdfsHaveNoForm() {
        val doc = reload(formPdf())
        try {
            PdfFormEngine.apply(doc, FormEdit.SetText("nope", "x"))
            throw AssertionError("expected failure")
        } catch (e: IllegalStateException) {
            assertNotNull(e.message)
        }
        assertFalse(PdfFormEngine.hasFillableFields(PDDocument().also { it.addPage(PDPage()) }))
        doc.close()
    }

    /** Two separate text fields placed side by side whose widgets reuse ONE appearance stream (common in generated PDFs). */
    private fun twoCloseFields(sharedAppearance: Boolean): PDDocument {
        val doc = PDDocument()
        val page = PDPage(PDRectangle.A4)
        doc.addPage(page)
        val form = PDAcroForm(doc)
        doc.documentCatalog.acroForm = form
        val res = PDResources()
        res.put(COSName.getPDFName("Helv"), PDType1Font.HELVETICA)
        form.defaultResources = res
        form.defaultAppearance = "/Helv 0 Tf 0 g"

        val shared = PDAppearanceStream(doc).also { it.bBox = PDRectangle(0f, 0f, 120f, 24f) }
        fun field(name: String, x: Float): PDTextField {
            val f = PDTextField(form)
            f.partialName = name
            f.defaultAppearance = "/Helv 12 Tf 0 g"
            val w = widget(page, PDRectangle(x, 700f, 120f, 24f))
            val ap = PDAppearanceDictionary()
            ap.setNormalAppearance(if (sharedAppearance) shared else PDAppearanceStream(doc).also { it.bBox = PDRectangle(0f, 0f, 120f, 24f) })
            w.appearance = ap
            f.widgets = listOf(w)
            return f
        }
        form.fields = listOf<PDField>(field("first", 72f), field("second", 194f))
        return doc
    }

    private fun apText(doc: PDDocument, fieldName: String): String {
        val field = doc.documentCatalog.acroForm.getField(fieldName)
        val stream = field.widgets[0].appearance.normalAppearance.appearanceStream
        return String(stream.contentStream.createInputStream().readBytes(), Charsets.ISO_8859_1)
    }

    @Test
    fun editingOneFieldNeverChangesANeighbourEvenWithSharedAppearance() {
        for (sharedAp in listOf(false, true)) {
            var doc = reload(twoCloseFields(sharedAp))
            PdfFormEngine.apply(doc, FormEdit.SetText("first", "Alice"))
            doc = reload(doc)
            val w = PdfFormEngine.extract(doc)[0]!!
            assertEquals("Alice", w.first { it.fieldName == "first" }.value)
            assertEquals("", w.first { it.fieldName == "second" }.value)
            assertTrue("first should draw Alice (shared=$sharedAp)", apText(doc, "first").contains("Alice"))
            assertFalse("second must not draw Alice (shared=$sharedAp)", apText(doc, "second").contains("Alice"))
            doc.close()
        }
    }
}
