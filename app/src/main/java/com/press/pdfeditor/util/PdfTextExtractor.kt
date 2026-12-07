package com.press.pdfeditor.util

import com.press.pdfeditor.model.PdfTextRun
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.StringWriter
import java.util.IdentityHashMap
import kotlin.math.abs
import kotlin.math.max

/**
 * Extracts line-level text runs with normalized (0..1, top-left origin) bounds for one page, and
 * records which page-level content-stream operators draw each run (needed for in-place editing).
 *
 * Operator ordinals count every Operator token in the page's content, in order, which matches how
 * [PdfTextEditor] counts them when it re-parses the same stream.
 */
object PdfTextExtractor {

    private class Word(
        val text: String,
        val left: Float,
        val right: Float,
        val baseline: Float,
        val fontSize: Float,
        val fontName: String?,
        val pageW: Float,
        val pageH: Float,
        val ops: Set<Int>,
        val editable: Boolean
    )

    private class Line(first: Word) {
        val words = mutableListOf(first)
        val ops = HashSet<Int>().apply { addAll(first.ops) }
        var editable = first.editable
        val last get() = words.last()
        fun add(w: Word) { words += w; ops += w.ops; editable = editable && w.editable }
        fun absorb(o: Line) { words += o.words; ops += o.ops; editable = editable && o.editable }
    }

    private class TrackingStripper : PDFTextStripper() {
        var ordinal = -1
        var depth = 0
        var currentOp = -1
        val positionOps = IdentityHashMap<TextPosition, Int>()
        val words = ArrayList<Word>()

        override fun processOperator(operator: Operator, operands: List<COSBase>) {
            if (depth == 0) {
                ordinal++
                currentOp = ordinal
            } else {
                currentOp = -1
            }
            try {
                super.processOperator(operator, operands)
            } finally {
                currentOp = -1
            }
        }

        override fun showForm(form: PDFormXObject) {
            depth++
            try {
                super.showForm(form)
            } finally {
                depth--
            }
        }

        override fun processTextPosition(text: TextPosition) {
            positionOps[text] = currentOp
            super.processTextPosition(text)
        }

        override fun writeString(text: String, textPositions: List<TextPosition>) {
            if (text.isBlank() || textPositions.isEmpty()) return
            val first = textPositions.first()
            val opSet = HashSet<Int>()
            var editable = true
            for (tp in textPositions) {
                val op = positionOps[tp] ?: -1
                if (op >= 0) opSet += op else editable = false
            }
            words += Word(
                text = text.trim(),
                left = textPositions.minOf { it.xDirAdj },
                right = textPositions.maxOf { it.xDirAdj + it.widthDirAdj },
                baseline = first.yDirAdj,
                fontSize = first.fontSizeInPt,
                fontName = first.font?.name,
                pageW = first.pageWidth,
                pageH = first.pageHeight,
                ops = opSet,
                editable = editable && opSet.isNotEmpty()
            )
        }
    }

    fun extract(doc: PDDocument, pageIndex: Int): List<PdfTextRun> {
        if (pageIndex < 0 || pageIndex >= doc.numberOfPages) return emptyList()
        val stripper = TrackingStripper()
        stripper.sortByPosition = true
        stripper.startPage = pageIndex + 1
        stripper.endPage = pageIndex + 1
        stripper.writeText(doc, StringWriter())
        return buildRuns(stripper.words, pageIndex)
    }

    private fun buildRuns(words: List<Word>, pageIndex: Int): List<PdfTextRun> {
        // 1. Group words that sit on the same baseline and are close together.
        val lines = ArrayList<Line>()
        var cur: Line? = null
        for (w in words) {
            val last = cur?.last
            val sameLine = last != null &&
                abs(last.baseline - w.baseline) <= 0.4f * max(last.fontSize, w.fontSize) &&
                w.left - last.right in (-0.5f * w.fontSize)..(2f * w.fontSize)
            if (sameLine) cur!!.add(w) else {
                cur = Line(w)
                lines += cur
            }
        }

        // 2. Lines that share a content-stream operator (e.g. one TJ drawing two table cells) can't be
        //    edited independently, so merge them into a single run.
        var i = 0
        while (i < lines.size) {
            var j = i + 1
            var merged = false
            while (j < lines.size) {
                if (lines[i].ops.any { it in lines[j].ops }) {
                    lines[i].absorb(lines[j])
                    lines.removeAt(j)
                    merged = true
                } else j++
            }
            if (!merged) i++
        }

        return lines.mapIndexed { idx, line ->
            val f = line.words.first()
            val left = line.words.minOf { it.left }
            val right = line.words.maxOf { it.right }
            val fs = line.words.maxOf { it.fontSize }
            val top = f.baseline - fs * ASCENT
            val bottom = f.baseline + fs * DESCENT
            PdfTextRun(
                id = "$pageIndex:$idx",
                pageIndex = pageIndex,
                text = line.words.sortedBy { it.left }.joinToString(" ") { it.text },
                x = (left / f.pageW).coerceIn(0f, 1f),
                y = (top / f.pageH).coerceIn(0f, 1f),
                width = ((right - left) / f.pageW).coerceIn(0f, 1f),
                height = ((bottom - top) / f.pageH).coerceIn(0f, 1f),
                baselineY = (f.baseline / f.pageH).coerceIn(0f, 1f),
                fontSize = fs,
                fontName = f.fontName,
                opIndices = line.ops.sorted(),
                editable = line.editable
            )
        }
    }

    private const val ASCENT = 0.85f
    private const val DESCENT = 0.25f
}
