package com.press.pdfeditor.util

import com.press.pdfeditor.model.PdfTextRun
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSFloat
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.cos.COSObject
import com.tom_roush.pdfbox.cos.COSString
import com.tom_roush.pdfbox.pdfparser.PDFStreamParser
import com.tom_roush.pdfbox.pdfwriter.ContentStreamWriter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDSimpleFont
import com.tom_roush.pdfbox.pdmodel.font.PDType3Font
import java.io.ByteArrayInputStream

/**
 * Rewrites the text-showing operators of a page's content stream in place.
 *
 * For every show-text operator (Tj, TJ, ', ") that draws part of the run:
 *  - the first one is replaced by `[<new text> <kern>] TJ` (preceded/followed by Tf operators if a
 *    fallback font is needed), and
 *  - the others are replaced by `[<kern>] TJ`, i.e. the glyphs are removed but the text-matrix advance
 *    is preserved, so any text drawn after the run on the same line does not move.
 * Nothing is painted over the old text; the old glyphs are simply no longer in the stream.
 */
object PdfTextEditor {

    class EditException(message: String) : Exception(message)

    data class Outcome(val fontChanged: Boolean)

    private val SHOW_OPS = setOf("Tj", "TJ", "'", "\"")

    /** Graphics/text state relevant to glyph advance. Copied on q, restored on Q. */
    private data class TextState(
        val fontName: COSName? = null,
        val fontSize: Float = 0f,
        val charSpacing: Float = 0f,
        val wordSpacing: Float = 0f,
        val hScale: Float = 1f
    )

    private class OpInfo(
        val argStart: Int,
        val opIndex: Int,
        val name: String,
        val operands: List<COSBase>,
        val state: TextState
    )

    /**
     * @param fallbackFont lazily supplies an embeddable font (used only if the original font can't
     *        encode [newText]); it is added to the page resources.
     */
    fun replaceRun(
        doc: PDDocument,
        run: PdfTextRun,
        newText: String,
        fallbackFont: () -> PDFont
    ): Outcome {
        if (!run.editable || run.opIndices.isEmpty()) throw EditException("This text can't be edited")
        val page = doc.getPage(run.pageIndex)

        // --- 1. Parse the content stream and capture the state at each target operator. ------------
        val tokens = ArrayList<Any>()
        val parser = PDFStreamParser(page)
        while (true) {
            val t = parser.parseNextToken() ?: break
            tokens += t
        }

        val targets = run.opIndices.toSet()
        val infos = ArrayList<OpInfo>()
        var state = TextState()
        val stack = ArrayDeque<TextState>()
        var ordinal = -1
        var argStart = 0
        val operands = ArrayList<COSBase>()
        for ((idx, tok) in tokens.withIndex()) {
            if (tok is Operator) {
                ordinal++
                when (tok.name) {
                    "q" -> stack.addLast(state)
                    "Q" -> if (stack.isNotEmpty()) state = stack.removeLast()
                    "Tf" -> if (operands.size >= 2) {
                        state = state.copy(
                            fontName = operands[0] as? COSName,
                            fontSize = (operands[1] as? COSNumber)?.floatValue() ?: state.fontSize
                        )
                    }
                    "Tc" -> state = state.copy(charSpacing = num(operands.lastOrNull()))
                    "Tw" -> state = state.copy(wordSpacing = num(operands.lastOrNull()))
                    "Tz" -> state = state.copy(hScale = num(operands.lastOrNull()) / 100f)
                    "\"" -> if (operands.size >= 3) {
                        state = state.copy(wordSpacing = num(operands[0]), charSpacing = num(operands[1]))
                    }
                }
                if (ordinal in targets) {
                    if (tok.name !in SHOW_OPS) throw EditException("The document changed; please reselect the text")
                    infos += OpInfo(argStart, idx, tok.name, operands.toList(), state)
                }
                operands.clear()
                argStart = idx + 1
            } else {
                operands += if (tok is COSObject) tok.getObject() else tok as COSBase
            }
        }
        if (infos.size != targets.size) throw EditException("The document changed; please reselect the text")

        // --- 2. Resolve the font used by each operator. ---------------------------------------------
        val first = infos.first()
        val fontName = first.state.fontName ?: throw EditException("No font found for this text")
        val resources = page.resources ?: throw EditException("Page has no resources")
        fun fontOf(info: OpInfo): PDFont {
            val n = info.state.fontName ?: throw EditException("No font found for this text")
            return resources.getFont(n) ?: throw EditException("Font not found")
        }
        val fonts = infos.map { fontOf(it) }
        if (fonts.any { it.isVertical }) throw EditException("Vertical text isn't supported")
        val font = fonts.first()
        val fs = first.state.fontSize
        if (fs == 0f) throw EditException("Unsupported font size")

        // --- 3. Encode the new text (original font if possible, otherwise fallback). -----------------
        // Type3 fonts (e.g. Android's PdfDocument output) have no Unicode encoding, so always fall back.
        val allowedChars = if (isSubset(font)) run.text.toSet() else null
        var useFont = font
        var newBytes = if (font is PDType3Font) null else tryEncode(font, newText, allowedChars)
        var newFontName = fontName
        var fontChanged = false
        if (newBytes == null) {
            useFont = fallbackFont()
            newBytes = tryEncode(useFont, newText, null)
                ?: throw EditException("Some characters aren't supported by the available fonts")
            newFontName = resources.add(useFont)
            fontChanged = true
        }

        // --- 4. Build replacement token lists. -------------------------------------------------------
        val newAdvance = advance(useFont, newBytes, first.state)
        val replacements = ArrayList<Triple<Int, Int, List<Any>>>() // from, to(inclusive), tokens
        for ((n, info) in infos.withIndex()) {
            val st = info.state
            val oldAdvance = opAdvance(fonts[n], info)
            val out = ArrayList<Any>()
            when (info.name) {
                "'" -> out.add(Operator.getOperator("T*"))
                "\"" -> {
                    out.addAll(listOf(info.operands[0], Operator.getOperator("Tw")))
                    out.addAll(listOf(info.operands[1], Operator.getOperator("Tc")))
                    out.add(Operator.getOperator("T*"))
                }
            }
            val array = COSArray()
            if (n == 0) {
                if (fontChanged) out.addAll(listOf(newFontName, COSFloat(fs), Operator.getOperator("Tf")))
                array.add(COSString(newBytes))
                array.add(kern(oldAdvance - newAdvance, st))
            } else {
                array.add(kern(oldAdvance, st))
            }
            out.addAll(listOf(array, Operator.getOperator("TJ")))
            if (n == 0 && fontChanged) out.addAll(listOf(fontName, COSFloat(fs), Operator.getOperator("Tf")))
            replacements += Triple(info.argStart, info.opIndex, out)
        }

        // --- 5. Apply from the end so earlier indices stay valid, then write the stream back. --------
        for ((from, to, out) in replacements.sortedByDescending { it.first }) {
            for (k in to downTo from) tokens.removeAt(k)
            tokens.addAll(from, out)
        }
        writeContents(doc, page, tokens)
        return Outcome(fontChanged)
    }

    /** Finds an already-embedded Type0 font with this BaseFont name anywhere in the document, so it can be reused. */
    fun findEmbeddedFont(doc: PDDocument, baseFont: String): PDFont? {
        for (page in doc.pages) {
            val res = page.resources ?: continue
            for (name in res.fontNames) {
                val f = try { res.getFont(name) } catch (_: Exception) { null } ?: continue
                if (f is com.tom_roush.pdfbox.pdmodel.font.PDType0Font && f.name == baseFont && f.isEmbedded) return f
            }
        }
        return null
    }

    // ---- Helpers --------------------------------------------------------------------------------

    private fun writeContents(doc: PDDocument, page: PDPage, tokens: List<Any>) {
        val stream = PDStream(doc)
        stream.createOutputStream(COSName.FLATE_DECODE).use { ContentStreamWriter(it).writeTokens(tokens) }
        page.setContents(stream)
    }

    private fun num(b: COSBase?): Float = (b as? COSNumber)?.floatValue() ?: 0f

    private fun isSubset(font: PDFont): Boolean =
        font.name?.matches(Regex("^[A-Z]{6}\\+.*")) == true

    /** Encodes [text] with [font], or returns null if any character has no usable glyph. */
    private fun tryEncode(font: PDFont, text: String, allowedChars: Set<Char>?): ByteArray? {
        if (text.isEmpty()) return ByteArray(0)
        return try {
            if (allowedChars != null && text.any { !it.isWhitespace() && it !in allowedChars }) return null
            if (allowedChars != null && text.any { it.isWhitespace() && it !in allowedChars }) return null
            if (font is PDSimpleFont) {
                val glyphs = font.glyphList
                var i = 0
                while (i < text.length) {
                    val cp = text.codePointAt(i)
                    val name = glyphs.codePointToName(cp)
                    if (!font.hasGlyph(name)) return null
                    i += Character.charCount(cp)
                }
            }
            font.encode(text)
        } catch (_: Exception) {
            null
        }
    }

    /** Horizontal advance (text-space units) of one show-text operator, including TJ kerning. */
    private fun opAdvance(font: PDFont, info: OpInfo): Float {
        val st = info.state
        var total = 0f
        fun addString(s: COSString) { total += advance(font, s.bytes, st) }
        when (info.name) {
            "Tj", "'" -> (info.operands.lastOrNull() as? COSString)?.let(::addString)
            "\"" -> (info.operands.lastOrNull() as? COSString)?.let(::addString)
            "TJ" -> (info.operands.lastOrNull() as? COSArray)?.forEach { el ->
                when (el) {
                    is COSString -> addString(el)
                    is COSNumber -> total -= el.floatValue() / 1000f * st.fontSize * st.hScale
                }
            }
        }
        return total
    }

    private fun advance(font: PDFont, bytes: ByteArray, st: TextState): Float {
        val input = ByteArrayInputStream(bytes)
        var total = 0f
        while (input.available() > 0) {
            val before = input.available()
            val code = font.readCode(input)
            val consumed = before - input.available()
            var tx = font.getDisplacement(code).x * st.fontSize + st.charSpacing
            if (consumed == 1 && code == 32) tx += st.wordSpacing
            total += tx * st.hScale
        }
        return total
    }

    /** A TJ number that moves the pen by [dx] text-space units (positive = right). */
    private fun kern(dx: Float, st: TextState): COSFloat {
        val denom = st.fontSize * st.hScale
        return COSFloat(if (denom == 0f) 0f else -dx * 1000f / denom)
    }
}
