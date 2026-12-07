package com.press.pdfeditor.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageSharpnessTest {
    private val w = 600
    private val h = 600

    /** White page with black vertical bars, like dense text. */
    private fun sharpPage(): IntArray = IntArray(w * h) { if ((it % w) / 4 % 2 == 0 && (it / w) % 40 < 20) 0 else 255 }

    private fun blur(src: IntArray, passes: Int): IntArray {
        var cur = src
        repeat(passes) {
            val out = cur.copyOf()
            for (y in 0 until h) for (x in 0 until w) {
                var s = 0
                for (dy in -2..2) for (dx in -2..2) {
                    s += cur[(y + dy).coerceIn(0, h - 1) * w + (x + dx).coerceIn(0, w - 1)]
                }
                out[y * w + x] = s / 25
            }
            cur = out
        }
        return cur
    }

    @Test fun sharpPageIsNotBlurry() {
        assertFalse(ImageSharpness.analyze(sharpPage(), w, h).blurry)
    }

    @Test fun blurredPageIsBlurry() {
        val r = ImageSharpness.analyze(blur(sharpPage(), 8), w, h)
        assertTrue("score=${r.score}", r.blurry)
    }

    @Test fun blankPageIsNeverFlagged() {
        val r = ImageSharpness.analyze(IntArray(w * h) { 250 }, w, h)
        assertFalse(r.blurry)
        assertNull(r.score)
    }

    @Test fun smallTextOnWhiteStaysSharp() {
        val page = IntArray(w * h) { 255 }
        for (y in 300 until 330) for (x in 100 until 400) if ((x / 3 + y / 3) % 2 == 0) page[y * w + x] = 0
        assertFalse(ImageSharpness.analyze(page, w, h).blurry)
    }
}
