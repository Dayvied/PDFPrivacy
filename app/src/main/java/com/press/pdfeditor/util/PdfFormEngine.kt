package com.press.pdfeditor.util

import com.press.pdfeditor.model.FormEdit
import com.press.pdfeditor.model.FormFieldType
import com.press.pdfeditor.model.FormWidget
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDCheckBox
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDChoice
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDRadioButton
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTerminalField
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import java.util.IdentityHashMap
import kotlin.math.max
import kotlin.math.min

/** Detects AcroForm widgets (with normalized page rects) and writes values into the real PDF fields. */
object PdfFormEngine {

    /** Cheap check used right after opening a document: true if there is at least one fillable widget. */
    fun hasFillableFields(doc: PDDocument): Boolean = try {
        val form = doc.documentCatalog.acroForm
        form != null && form.fieldTree.any { it is PDTerminalField && !(it is PDButton && it.isPushButton) }
    } catch (_: Exception) {
        false
    }

    fun extract(doc: PDDocument): Map<Int, List<FormWidget>> {
        val form = doc.documentCatalog.acroForm ?: return emptyMap()
        val pageOf = IdentityHashMap<COSDictionary, Int>()
        doc.pages.forEachIndexed { i, page ->
            for (a in page.annotations) if (a is PDAnnotationWidget) pageOf[a.cosObject] = i
        }

        val out = HashMap<Int, MutableList<FormWidget>>()
        for (field in form.fieldTree) {
            if (field !is PDTerminalField) continue
            if (field is PDButton && field.isPushButton) continue
            val type = when (field) {
                is PDTextField -> FormFieldType.TEXT
                is PDCheckBox -> FormFieldType.CHECKBOX
                is PDRadioButton -> FormFieldType.RADIO
                is PDChoice -> FormFieldType.CHOICE
                is PDSignatureField -> FormFieldType.SIGNATURE
                else -> continue
            }
            val name = field.fullyQualifiedName ?: continue
            val widgets = field.widgets
            widgets.forEachIndexed { wi, widget ->
                if (widget.isHidden || widget.isNoView) return@forEachIndexed
                val pageIndex = pageOf[widget.cosObject] ?: widget.page?.let { p -> doc.pages.indexOf(p).takeIf { it >= 0 } }
                    ?: return@forEachIndexed
                val rect = widget.rectangle ?: return@forEachIndexed
                val n = normalize(doc.getPage(pageIndex), rect) ?: return@forEachIndexed

                var value = ""
                var checked = false
                var onValue: String? = null
                var options = emptyList<String>()
                var optionValues = emptyList<String>()
                var multiline = false
                var maxLen = 0
                var password = false
                when (field) {
                    is PDTextField -> {
                        value = field.value ?: ""
                        multiline = field.isMultiline
                        maxLen = field.maxLen
                        password = field.isPassword
                    }
                    is PDCheckBox -> {
                        onValue = field.onValue
                        checked = field.isChecked
                    }
                    is PDRadioButton -> {
                        onValue = widgetOnValue(widget) ?: field.exportValues.getOrNull(wi) ?: wi.toString()
                        checked = field.value == onValue
                    }
                    is PDChoice -> {
                        options = field.optionsDisplayValues.ifEmpty { field.options }
                        optionValues = field.optionsExportValues.ifEmpty { field.options }
                        val current = field.value.firstOrNull() ?: ""
                        val idx = optionValues.indexOf(current)
                        value = if (idx >= 0) options.getOrElse(idx) { current } else current
                    }
                    else -> Unit
                }
                out.getOrPut(pageIndex) { mutableListOf() } += FormWidget(
                    id = "$pageIndex:${name}#$wi",
                    pageIndex = pageIndex,
                    fieldName = name,
                    type = type,
                    x = n[0], y = n[1], width = n[2], height = n[3],
                    value = value,
                    checked = checked,
                    onValue = onValue,
                    options = options,
                    optionValues = optionValues,
                    multiline = multiline,
                    maxLength = maxLen,
                    readOnly = field.isReadOnly,
                    required = field.isRequired,
                    password = password
                )
            }
        }
        // Reading order: top to bottom, then left to right.
        return out.mapValues { (_, list) ->
            list.sortedWith(compareBy({ (it.y * 200).toInt() }, { it.x }))
        }
    }

    /** Applies one edit to the real field and regenerates its appearance so every viewer shows it. */
    fun apply(doc: PDDocument, edit: FormEdit) {
        val form = doc.documentCatalog.acroForm ?: throw IllegalStateException("This PDF has no form")
        // With NeedAppearances=true PDFBox skips drawing the value and pdfium won't regenerate it.
        form.setNeedAppearances(false)
        val field = form.getField(edit.fieldName) ?: throw IllegalStateException("Field not found: ${edit.fieldName}")
        if (field.isReadOnly) throw IllegalStateException("This field is read-only")
        if (edit is FormEdit.SetText || edit is FormEdit.SetChoice) unshareAppearances(doc, form, field)
        try {
            when (edit) {
                is FormEdit.SetText -> (field as PDTextField).setValue(edit.value)
                is FormEdit.SetChecked -> if (edit.checked) (field as PDCheckBox).check() else (field as PDCheckBox).unCheck()
                is FormEdit.SelectRadio -> (field as PDRadioButton).setValue(edit.onValue)
                is FormEdit.SetChoice -> (field as PDChoice).setValue(edit.value)
            }
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("That text can't be shown in this field's font", e)
        }
    }

    /**
     * Some generators point many widgets at ONE appearance stream. PDFBox redraws a field's text into the
     * stream it finds, so editing one field would repaint every field sharing it. Give this field's widgets
     * private streams first.
     */
    private fun unshareAppearances(doc: PDDocument, form: PDAcroForm, field: PDField) {
        fun normalStream(w: PDAnnotationWidget): PDAppearanceStream? = try {
            w.appearance?.normalAppearance?.takeIf { it.isStream }?.appearanceStream
        } catch (_: Exception) {
            null
        }

        val uses = IdentityHashMap<COSBase, Int>()
        for (f in form.fieldTree) {
            if (f !is PDTerminalField) continue
            for (w in f.widgets) normalStream(w)?.let { uses[it.cosObject] = (uses[it.cosObject] ?: 0) + 1 }
        }
        for (w in (field as? PDTerminalField)?.widgets.orEmpty()) {
            val shared = normalStream(w) ?: continue
            if ((uses[shared.cosObject] ?: 0) <= 1) continue
            val own = PDAppearanceStream(doc)
            shared.bBox?.let { own.bBox = it }
            shared.cosObject.getDictionaryObject(COSName.MATRIX)?.let { own.cosObject.setItem(COSName.MATRIX, it) }
            val ap = w.appearance ?: PDAppearanceDictionary()
            ap.setNormalAppearance(own)
            w.appearance = ap
        }
    }

    private fun widgetOnValue(widget: PDAnnotationWidget): String? = try {
        widget.appearance?.normalAppearance?.subDictionary?.keys
            ?.map { it.name }?.firstOrNull { it != "Off" }
    } catch (_: Exception) {
        null
    }

    /** Converts a rect in PDF user space to [x, y, w, h] fractions of the displayed (rotated) page. */
    fun normalize(page: PDPage, rect: PDRectangle): FloatArray? {
        val box = page.cropBox ?: page.mediaBox
        val w = box.width
        val h = box.height
        if (w <= 0f || h <= 0f) return null
        val rotation = ((page.rotation % 360) + 360) % 360
        val dispW = if (rotation == 90 || rotation == 270) h else w
        val dispH = if (rotation == 90 || rotation == 270) w else h

        fun toDisplay(px: Float, py: Float): Pair<Float, Float> = when (rotation) {
            90 -> (py - box.lowerLeftY) to ((box.lowerLeftX + w) - px)
            180 -> ((box.lowerLeftX + w) - px) to ((box.lowerLeftY + h) - py)
            270 -> ((box.lowerLeftY + h) - py) to (px - box.lowerLeftX)
            else -> (px - box.lowerLeftX) to (py - box.lowerLeftY)
        }
        val (x1, y1) = toDisplay(rect.lowerLeftX, rect.lowerLeftY)
        val (x2, y2) = toDisplay(rect.upperRightX, rect.upperRightY)
        val left = min(x1, x2) / dispW
        val right = max(x1, x2) / dispW
        val top = 1f - max(y1, y2) / dispH
        val bottom = 1f - min(y1, y2) / dispH
        val nx = left.coerceIn(0f, 1f)
        val ny = top.coerceIn(0f, 1f)
        val nw = (right.coerceIn(0f, 1f) - nx)
        val nh = (bottom.coerceIn(0f, 1f) - ny)
        if (nw <= 0.001f || nh <= 0.001f) return null
        return floatArrayOf(nx, ny, nw, nh)
    }
}
