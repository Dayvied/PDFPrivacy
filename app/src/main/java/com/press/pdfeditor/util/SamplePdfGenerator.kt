package com.press.pdfeditor.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object SamplePdfGenerator {
    fun createSamplePdf(context: Context): File {
        val file = File(context.cacheDir, "sample_document.pdf")
        if (file.exists()) return file

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 3).create() // A4 size at 72 DPI

        // Page 1: Cover
        var page = pdfDocument.startPage(pageInfo)
        var canvas: Canvas = page.canvas
        var paint = Paint().apply {
            color = Color.BLACK
            textSize = 28f
            isAntiAlias = true
            isFakeBoldText = true
        }
        canvas.drawText("PDF Editor Pro", 50f, 100f, paint)
        paint.textSize = 16f
        paint.isFakeBoldText = false
        canvas.drawText("Sample Document for Viewing and Editing", 50f, 140f, paint)
        paint.textSize = 14f
        canvas.drawText("Features:", 50f, 200f, paint)
        canvas.drawText("• View multi-page PDFs smoothly", 70f, 230f, paint)
        canvas.drawText("• Draw, sign, and annotate with pen & highlighter", 70f, 260f, paint)
        canvas.drawText("• Add text annotations anywhere on pages", 70f, 290f, paint)
        canvas.drawText("• Erase annotations & manage pages", 70f, 320f, paint)
        canvas.drawText("• Save & export annotated PDFs", 70f, 350f, paint)
        pdfDocument.finishPage(page)

        // Page 2: Content 1
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas
        paint.textSize = 22f
        paint.isFakeBoldText = true
        canvas.drawText("Section 1: Getting Started", 50f, 80f, paint)
        paint.textSize = 14f
        paint.isFakeBoldText = false
        canvas.drawText("Welcome to PDF Editor! You can use the bottom toolbar to select different", 50f, 120f, paint)
        canvas.drawText("tools such as the Pen tool to sketch or sign documents, the Highlighter tool", 50f, 150f, paint)
        canvas.drawText("to emphasize important text, and the Text tool to type notes.", 50f, 180f, paint)
        
        paint.color = Color.DKGRAY
        canvas.drawRect(50f, 220f, 545f, 400f, paint)
        paint.color = Color.WHITE
        paint.textSize = 16f
        canvas.drawText("[Sample Image / Diagram Area]", 70f, 315f, paint)
        
        pdfDocument.finishPage(page)

        // Page 3: Content 2
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas
        paint.color = Color.BLACK
        paint.textSize = 22f
        paint.isFakeBoldText = true
        canvas.drawText("Section 2: Saving & Exporting", 50f, 80f, paint)
        paint.textSize = 14f
        paint.isFakeBoldText = false
        canvas.drawText("Once you have finished editing your document, tap the Save / Export", 50f, 120f, paint)
        canvas.drawText("button in the top action bar to save your annotated PDF to your device.", 50f, 150f, paint)
        canvas.drawText("All annotations drawn on top of pages will be rendered permanently into", 50f, 180f, paint)
        canvas.drawText("the saved PDF document.", 50f, 210f, paint)
        pdfDocument.finishPage(page)

        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return file
    }
}
