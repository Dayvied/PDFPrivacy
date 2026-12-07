package com.press.pdfeditor.util

import androidx.compose.ui.geometry.Offset
import com.press.pdfeditor.model.Annotation
import com.press.pdfeditor.viewmodel.PdfPageSize

/**
 * Describes how the page list changed so overlay annotations can follow their pages.
 *
 * @param sources for each NEW page index, the OLD page index it came from (null = brand-new page).
 * @param rotateCw clockwise quarter-turns applied to an OLD page index.
 */
data class PageMapping(
    val sources: List<Int?>,
    val rotateCw: Map<Int, Int> = emptyMap()
)

object PageOps {

    /** New order after moving every selected page one step earlier (-1) or later (+1), keeping their relative order. */
    fun move(pageCount: Int, selected: Set<Int>, delta: Int): List<Int> {
        val order = (0 until pageCount).toMutableList()
        if (delta < 0) {
            for (i in 1 until pageCount) {
                if (order[i] in selected && order[i - 1] !in selected) {
                    val t = order[i]; order[i] = order[i - 1]; order[i - 1] = t
                }
            }
        } else {
            for (i in pageCount - 2 downTo 0) {
                if (order[i] in selected && order[i + 1] !in selected) {
                    val t = order[i]; order[i] = order[i + 1]; order[i + 1] = t
                }
            }
        }
        return order
    }

    fun remap(
        annotations: Map<Int, List<Annotation>>,
        mapping: PageMapping,
        oldSizes: List<PdfPageSize>
    ): Map<Int, List<Annotation>> {
        val result = HashMap<Int, List<Annotation>>()
        mapping.sources.forEachIndexed { newIndex, old ->
            if (old == null) return@forEachIndexed
            val list = annotations[old] ?: return@forEachIndexed
            if (list.isEmpty()) return@forEachIndexed
            val size = oldSizes.getOrNull(old)
            var w = size?.width?.toFloat() ?: 595f
            var h = size?.height?.toFloat() ?: 842f
            var current = list
            repeat(((mapping.rotateCw[old] ?: 0) % 4 + 4) % 4) {
                val (cw, ch) = w to h
                current = current.map { rotateOnceCw(it, cw, ch) }
                w = ch
                h = cw
            }
            result[newIndex] = current.map { withPage(it, newIndex) }
        }
        return result
    }

    private fun withPage(a: Annotation, page: Int): Annotation = when (a) {
        is Annotation.PathAnnotation -> a.copy(pageIndex = page)
        is Annotation.TextAnnotation -> a.copy(pageIndex = page)
        is Annotation.ImageAnnotation -> a.copy(pageIndex = page)
        is Annotation.BoxTextAnnotation -> a.copy(pageIndex = page)
    }

    /**
     * Rotates an annotation's position 90° clockwise with its page (page was [w] x [h] points).
     * Strokes rotate with the page. Boxes (text, images) keep their upright orientation and absolute size
     * and move by their center.
     */
    private fun rotateOnceCw(a: Annotation, w: Float, h: Float): Annotation = when (a) {
        is Annotation.PathAnnotation -> a.copy(
            points = a.points.map { Offset(1f - it.y, it.x) },
            strokeWidth = a.strokeWidth * w / h
        )
        is Annotation.TextAnnotation -> {
            val r = rotateRect(a.x, a.y, a.width, a.height, w, h)
            a.copy(x = r[0], y = r[1], width = r[2], height = r[3])
        }
        is Annotation.ImageAnnotation -> {
            val r = rotateRect(a.x, a.y, a.width, a.height, w, h)
            a.copy(x = r[0], y = r[1], width = r[2], height = r[3])
        }
        is Annotation.BoxTextAnnotation -> {
            val r = rotateRect(a.x, a.y, a.width, a.height, w, h)
            a.copy(x = r[0], y = r[1], width = r[2], height = r[3])
        }
    }

    private fun rotateRect(x: Float, y: Float, rw: Float, rh: Float, w: Float, h: Float): FloatArray {
        // Absolute size is preserved; new page is h wide and w tall.
        val newW = (rw * w / h).coerceIn(0.01f, 1f)
        val newH = (rh * h / w).coerceIn(0.01f, 1f)
        val cx = 1f - (y + rh / 2f)
        val cy = x + rw / 2f
        return floatArrayOf(
            (cx - newW / 2f).coerceIn(0f, 1f - newW),
            (cy - newH / 2f).coerceIn(0f, 1f - newH),
            newW,
            newH
        )
    }
}
