package com.press.pdfeditor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.press.pdfeditor.util.ImageSharpness
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class ImageSharpnessDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun textPage(lines: Int = 40): Bitmap {
        val bmp = Bitmap.createBitmap(1000, 1400, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(250, 250, 248))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 30, 30); textSize = 26f }
        for (i in 0 until lines) c.drawText("The quick brown fox jumps over the lazy dog $i", 60f, 80f + i * 32f, p)
        return bmp
    }

    /** Simulates defocus/motion blur by resampling down and back up. */
    private fun soften(src: Bitmap, factor: Int): Bitmap {
        val small = Bitmap.createScaledBitmap(src, src.width / factor, src.height / factor, true)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    private fun jpegUri(bmp: Bitmap, name: String): Uri {
        val f = File(context.cacheDir, name)
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return Uri.fromFile(f)
    }

    @Test
    fun calibrationScores() {
        val page = textPage()
        val sharp = ImageSharpness.analyze(context, jpegUri(page, "sharp.jpg"))
        val mild = ImageSharpness.analyze(context, jpegUri(soften(page, 2), "mild.jpg"))
        val strong = ImageSharpness.analyze(context, jpegUri(soften(page, 4), "strong.jpg"))
        val sparse = ImageSharpness.analyze(context, jpegUri(textPage(lines = 3), "sparse.jpg"))
        Log.i("SharpnessCal", "sharp=${sharp?.score} mild=${mild?.score} strong=${strong?.score} sparse=${sparse?.score}")
        assertNotNull(sharp); assertNotNull(strong); assertNotNull(sparse)
        assertFalse("sharp text page flagged blurry (${sharp!!.score})", sharp.blurry)
        assertFalse("sparse sharp page flagged blurry (${sparse!!.score})", sparse.blurry)
        assertTrue("strongly blurred page not flagged (${strong!!.score})", strong.blurry)
        assertTrue("scores should drop as blur rises", sharp.score!! > mild!!.score!! && mild.score!! > strong.score!!)
    }
}
