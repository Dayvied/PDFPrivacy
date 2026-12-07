package com.press.pdfeditor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.os.ParcelFileDescriptor
import android.graphics.pdf.PdfRenderer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.press.pdfeditor.util.ScanImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ScanImageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** Brown table with a tilted white sheet whose top-left corner area is red. */
    private fun tiltedSheet(): Pair<Bitmap, List<PointF>> {
        val w = 1000; val h = 1400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(120, 80, 40))
        val q = listOf(PointF(180f, 120f), PointF(860f, 200f), PointF(800f, 1250f), PointF(120f, 1180f))
        val path = Path().apply { moveTo(q[0].x, q[0].y); lineTo(q[1].x, q[1].y); lineTo(q[2].x, q[2].y); lineTo(q[3].x, q[3].y); close() }
        c.drawPath(path, Paint().apply { color = Color.WHITE; isAntiAlias = true })
        // red blob just inside the top-left corner
        val red = Path().apply { moveTo(q[0].x + 10, q[0].y + 10); lineTo(q[0].x + 120, q[0].y + 18); lineTo(q[0].x + 112, q[0].y + 130); lineTo(q[0].x + 4, q[0].y + 122); close() }
        c.drawPath(red, Paint().apply { color = Color.RED })
        return bmp to q.map { PointF(it.x / w, it.y / h) }
    }

    @Test
    fun warpFlattensTheSheet() {
        val (src, corners) = tiltedSheet()
        val out = ScanImage.warp(src, corners)
        // no brown table left near the borders
        for ((x, y) in listOf(out.width / 2 to 6, out.width / 2 to out.height - 7, 6 to out.height / 2, out.width - 7 to out.height / 2)) {
            val p = out.getPixel(x, y)
            assertTrue("edge pixel ($x,$y) should be paper but was ${Integer.toHexString(p)}", Color.red(p) > 220 && Color.green(p) > 220 && Color.blue(p) > 220)
        }
        // the red blob ends up in the top-left corner, upright
        val tl = out.getPixel(40, 40)
        assertTrue("top-left should be red", Color.red(tl) > 200 && Color.green(tl) < 80)
        val centre = out.getPixel(out.width / 2, out.height / 2)
        assertTrue(Color.red(centre) > 220 && Color.green(centre) > 220)
        // taller than wide, like the sheet
        assertTrue(out.height > out.width)
    }

    /** White paper with dark text bars, lit unevenly: a dark shadow on the left fading to bright on the right. */
    private fun shadowedPage(): Bitmap {
        val w = 800; val h = 1100
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val px = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val light = 0.45f + 0.55f * (x / w.toFloat())         // 45% .. 100%
            val ink = (y % 60) in 20..30 && x in 100..700
            val base = if (ink) 40 else 250
            val v = (base * light).toInt()
            px[y * w + x] = Color.rgb(v, v, (v * 0.95f).toInt())
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun lum(c: Int) = (Color.red(c) + Color.green(c) + Color.blue(c)) / 3

    @Test
    fun autoLookRemovesShadowAndWhitensPaper() {
        val src = shadowedPage()
        val before = lum(src.getPixel(30, 5))
        val out = ScanImage.applyLook(src.copy(Bitmap.Config.ARGB_8888, true), ScanImage.ScanLook.AUTO, 0f)
        val paperDark = lum(out.getPixel(30, 5))       // paper in the shadowed left margin
        val paperBright = lum(out.getPixel(780, 5))    // paper in the bright right margin
        val inkLeft = lum(out.getPixel(150, 25))
        val inkRight = lum(out.getPixel(650, 25))
        assertTrue("shadowed paper was $before, should now be white (was $paperDark)", paperDark > 238)
        assertTrue("bright paper white ($paperBright)", paperBright > 238)
        assertTrue("shadow gone: left/right paper differ by ${paperBright - paperDark}", paperBright - paperDark < 15)
        assertTrue("text stays dark ($inkLeft, $inkRight)", inkLeft < 90 && inkRight < 90)
    }

    @Test
    fun bwLookIsCrispBlackOnWhite() {
        val out = ScanImage.applyLook(shadowedPage(), ScanImage.ScanLook.BW, 0f)
        assertTrue(lum(out.getPixel(30, 5)) > 250)
        assertTrue(lum(out.getPixel(780, 5)) > 250)
        assertTrue(lum(out.getPixel(150, 25)) < 25)
        val p = out.getPixel(400, 5)
        assertTrue("grey scale, no colour cast", Color.red(p) == Color.green(p) && Color.green(p) == Color.blue(p))
    }

    @Test
    fun brightnessSliderLightensAndDarkens() {
        fun meanOf(b: Float): Int {
            val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(120, 120, 120)) }
            val o = ScanImage.applyLook(bmp, ScanImage.ScanLook.ORIGINAL, b)
            return lum(o.getPixel(50, 50))
        }
        assertTrue(meanOf(0.8f) > meanOf(0f))
        assertTrue(meanOf(-0.8f) < meanOf(0f))
        // AUTO: darker setting should darken the text more
        val dark = ScanImage.applyLook(shadowedPage(), ScanImage.ScanLook.AUTO, -0.8f)
        val light = ScanImage.applyLook(shadowedPage(), ScanImage.ScanLook.AUTO, 0.8f)
        assertTrue(lum(dark.getPixel(150, 25)) <= lum(light.getPixel(150, 25)))
        assertTrue("light setting keeps paper white", lum(light.getPixel(400, 5)) > 245)
    }

    @Test
    fun buildsOnePdfPagePerImage() {
        val files = (1..3).map { i ->
            val f = File(context.cacheDir, "t_page_$i.jpg")
            ScanImage.saveJpeg(Bitmap.createBitmap(400, 400 + i * 100, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }, f)
            f
        }
        val pdf = File(context.cacheDir, "t_scan.pdf")
        ScanImage.buildPdf(files, pdf)
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            val r = PdfRenderer(pfd)
            assertEquals(3, r.pageCount)
            val p0 = r.openPage(0); assertEquals(595, p0.width); p0.close()
            val p2 = r.openPage(2); assertTrue(p2.height > p2.width); p2.close()
            r.close()
        }
    }
}
