package com.press.pdfeditor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.press.pdfeditor.model.Annotation
import com.press.pdfeditor.util.PageMapping
import com.press.pdfeditor.util.PageOps
import com.press.pdfeditor.viewmodel.PdfPageSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageOpsTest {
    private val sizes = listOf(PdfPageSize(600, 800), PdfPageSize(600, 800), PdfPageSize(600, 800))

    private fun path(page: Int, x: Float, y: Float) =
        Annotation.PathAnnotation(pageIndex = page, points = listOf(Offset(x, y)), color = Color.Black, strokeWidth = 0.01f)

    @Test
    fun moveShiftsSelectedPagesOneStepAndStopsAtEnds() {
        assertEquals(listOf(1, 0, 2, 3), PageOps.move(4, setOf(1), -1))
        assertEquals(listOf(0, 1, 2, 3), PageOps.move(4, setOf(0), -1))
        assertEquals(listOf(0, 2, 1, 3), PageOps.move(4, setOf(1), 1))
        assertEquals(listOf(0, 1, 2, 3), PageOps.move(4, setOf(3), 1))
        // A contiguous block moves together and keeps its order.
        assertEquals(listOf(1, 2, 0, 3), PageOps.move(4, setOf(1, 2), -1))
        assertEquals(listOf(0, 3, 1, 2), PageOps.move(4, setOf(1, 2), 1))
    }

    @Test
    fun deleteShiftsAnnotationsAndDropsDeletedPages() {
        val anns = mapOf(0 to listOf(path(0, .1f, .1f)), 1 to listOf(path(1, .2f, .2f)), 2 to listOf(path(2, .3f, .3f)))
        val out = PageOps.remap(anns, PageMapping(listOf(0, 2)), sizes)
        assertEquals(setOf(0, 1), out.keys)
        assertEquals(.3f, (out[1]!![0] as Annotation.PathAnnotation).points[0].x, 1e-6f)
        assertEquals(1, out[1]!![0].pageIndex)
    }

    @Test
    fun reorderFollowsPages() {
        val anns = mapOf(0 to listOf(path(0, .1f, .1f)), 2 to listOf(path(2, .3f, .3f)))
        val out = PageOps.remap(anns, PageMapping(listOf(2, 0, 1)), sizes)
        assertEquals(.3f, (out[0]!![0] as Annotation.PathAnnotation).points[0].x, 1e-6f)
        assertEquals(.1f, (out[1]!![0] as Annotation.PathAnnotation).points[0].x, 1e-6f)
        assertNull(out[2])
    }

    @Test
    fun rotateClockwiseMovesTopLeftToTopRight() {
        val out = PageOps.remap(mapOf(0 to listOf(path(0, 0f, 0f))), PageMapping(listOf(0), mapOf(0 to 1)), sizes)
        val p = (out[0]!![0] as Annotation.PathAnnotation).points[0]
        assertEquals(1f, p.x, 1e-6f)
        assertEquals(0f, p.y, 1e-6f)
    }

    @Test
    fun fourQuarterTurnsAreIdentity() {
        val out = PageOps.remap(mapOf(0 to listOf(path(0, .2f, .7f))), PageMapping(listOf(0), mapOf(0 to 4)), sizes)
        val p = (out[0]!![0] as Annotation.PathAnnotation).points[0]
        assertEquals(.2f, p.x, 1e-5f)
        assertEquals(.7f, p.y, 1e-5f)
    }

    @Test
    fun rotatedImageKeepsAbsoluteSize() {
        val img = Annotation.ImageAnnotation(pageIndex = 0, uriString = "x", x = .1f, y = .1f, width = .3f, height = .1f)
        val out = PageOps.remap(mapOf(0 to listOf(img)), PageMapping(listOf(0), mapOf(0 to 1)), sizes)
        val r = out[0]!![0] as Annotation.ImageAnnotation
        // 600x800 page: box is 180x80 pt. Rotated page is 800 wide x 600 tall.
        assertEquals(180f / 800f, r.width, 1e-5f)
        assertEquals(80f / 600f, r.height, 1e-5f)
    }
}
