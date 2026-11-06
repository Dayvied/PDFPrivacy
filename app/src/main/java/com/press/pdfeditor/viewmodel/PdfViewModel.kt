package com.press.pdfeditor.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.press.pdfeditor.model.Annotation
import com.press.pdfeditor.model.ToolType
import com.press.pdfeditor.util.SamplePdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class PdfPageSize(
    val width: Int,
    val height: Int
)

data class PdfUiState(
    val isLoading: Boolean = false,
    val fileName: String = "Sample Document.pdf",
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val activeTool: ToolType = ToolType.VIEW,
    val currentColor: Color = Color.Black,
    val strokeWidth: Float = 8f,
    val currentFontSize: Float = 16f,
    val savedSignatures: List<String> = emptyList(),
    val annotations: Map<Int, List<Annotation>> = emptyMap(),
    val pageSizes: List<PdfPageSize> = emptyList(),
    val errorMessage: String? = null
)

class PdfViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PdfUiState())
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    private var parcelFileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentFile: File? = null
    private val rendererLock = Any()

    fun loadSamplePdf(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    SamplePdfGenerator.createSamplePdf(context)
                }
                currentFile = file
                openRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), file.name)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to load sample PDF: ${e.localizedMessage}") }
            }
        }
    }

    fun loadPdfFromUri(context: Context, uri: Uri, fileName: String = "Document.pdf") {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    val dest = File(context.cacheDir, "opened_${System.currentTimeMillis()}.pdf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Could not open PDF")
                    dest
                }
                currentFile = file
                openRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY), fileName)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to open PDF: ${e.localizedMessage}") }
            }
        }
    }

    fun persistImage(context: Context, uri: Uri): String {
        val dir = File(context.filesDir, "images")
        if (!dir.exists()) dir.mkdirs()
        val dest = File(dir, "img_${System.currentTimeMillis()}.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
            return Uri.fromFile(dest).toString()
        }
        return uri.toString()
    }

    private fun openRenderer(pfd: ParcelFileDescriptor, name: String) {
        try {
            synchronized(rendererLock) {
                parcelFileDescriptor?.close()
                pdfRenderer?.close()

                parcelFileDescriptor = pfd
                val renderer = PdfRenderer(pfd)
                pdfRenderer = renderer

                val sizes = (0 until renderer.pageCount).map { index ->
                    renderer.openPage(index).use { page ->
                        PdfPageSize(page.width, page.height)
                    }
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        fileName = name,
                        pageCount = renderer.pageCount,
                        currentPage = 0,
                        pageSizes = sizes,
                        annotations = emptyMap()
                    )
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Error initializing PDF renderer: ${e.localizedMessage}"
                )
            }
        }
    }

    fun renderPageToBitmap(pageIndex: Int, targetWidth: Int): Bitmap? {
        synchronized(rendererLock) {
            val renderer = pdfRenderer ?: return null
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
            return try {
                renderer.openPage(pageIndex).use { page ->
                    val width = targetWidth.coerceAtLeast(1)
                    val height = max(1, (page.height.toFloat() / page.width.toFloat() * width).toInt())
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bitmap)
                    canvas.drawColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    fun setTool(tool: ToolType) {
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun setColor(color: Color) {
        _uiState.update { it.copy(currentColor = color) }
    }

    fun setStrokeWidth(width: Float) {
        _uiState.update { it.copy(strokeWidth = width) }
    }

    fun setFontSize(size: Float) {
        _uiState.update { it.copy(currentFontSize = size) }
    }

    fun updateTextFontSize(pageIndex: Int, annotationId: String, newFontSize: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.TextAnnotation && ann.id == annotationId) {
                    ann.copy(fontSize = newFontSize)
                } else {
                    ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun loadSavedSignatures(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val sigDir = File(context.filesDir, "signatures")
            if (!sigDir.exists()) sigDir.mkdirs()
            val files = sigDir.listFiles()?.filter { it.extension == "png" }?.map { Uri.fromFile(it).toString() } ?: emptyList()
            _uiState.update { it.copy(savedSignatures = files) }
        }
    }

    fun saveSignature(context: Context, bitmap: Bitmap, onComplete: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val sigDir = File(context.filesDir, "signatures")
            if (!sigDir.exists()) sigDir.mkdirs()
            val file = File(sigDir, "sig_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uriString = Uri.fromFile(file).toString()
            loadSavedSignatures(context)
            withContext(Dispatchers.Main) {
                onComplete(uriString)
            }
        }
    }

    fun deleteSignature(context: Context, uriString: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file") {
                    File(uri.path ?: "").delete()
                }
            } catch (_: Exception) {
            }
            loadSavedSignatures(context)
        }
    }

    fun defaultSignatureSize(pageIndex: Int): Pair<Float, Float> {
        val page = _uiState.value.pageSizes.getOrNull(pageIndex)
        val pageW = (page?.width ?: 595).toFloat()
        val pageH = (page?.height ?: 842).toFloat()
        val width = 0.30f
        val height = (width * 0.45f * pageW / pageH).coerceIn(0.06f, 0.22f)
        return width to height
    }

    fun setCurrentPage(page: Int) {
        val count = _uiState.value.pageCount
        if (page in 0 until count) {
            _uiState.update { it.copy(currentPage = page) }
        }
    }

    fun addAnnotation(pageIndex: Int, annotation: Annotation) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: emptyList()
            state.copy(
                currentPage = pageIndex,
                annotations = state.annotations + (pageIndex to (currentList + annotation))
            )
        }
    }

    fun removeAnnotation(pageIndex: Int, annotationId: String) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.filter { it.id != annotationId }
            val updatedMap = if (updatedList.isEmpty()) {
                state.annotations - pageIndex
            } else {
                state.annotations + (pageIndex to updatedList)
            }
            state.copy(annotations = updatedMap)
        }
    }

    fun eraseAt(pageIndex: Int, x: Float, y: Float) {
        val annotations = _uiState.value.annotations[pageIndex] ?: return
        val hit = annotations.asReversed().firstOrNull { annotationContains(it, x, y) } ?: return
        removeAnnotation(pageIndex, hit.id)
    }

    private fun annotationContains(ann: Annotation, x: Float, y: Float): Boolean {
        return when (ann) {
            is Annotation.TextAnnotation -> {
                x in ann.x..(ann.x + ann.width) && y in ann.y..(ann.y + ann.height)
            }
            is Annotation.ImageAnnotation -> {
                x in ann.x..(ann.x + ann.width) && y in ann.y..(ann.y + ann.height)
            }
            is Annotation.PathAnnotation -> {
                val threshold = max(ann.strokeWidth, 0.018f)
                if (ann.points.size == 1) {
                    hypot(ann.points[0].x - x, ann.points[0].y - y) <= threshold
                } else {
                    ann.points.zipWithNext().any { (a, b) ->
                        distanceToSegment(x, y, a.x, a.y, b.x, b.y) <= threshold
                    }
                }
            }
        }
    }

    private fun distanceToSegment(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lengthSq = dx * dx + dy * dy
        if (lengthSq == 0f) return hypot(px - x1, py - y1)
        val t = ((px - x1) * dx + (py - y1) * dy) / lengthSq
        val clamped = t.coerceIn(0f, 1f)
        return hypot(px - (x1 + clamped * dx), py - (y1 + clamped * dy))
    }

    fun updateAnnotationPosition(pageIndex: Int, annotationId: String, newX: Float, newY: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                when (ann) {
                    is Annotation.TextAnnotation -> if (ann.id == annotationId) {
                        ann.copy(x = newX.coerceIn(0f, 1f - ann.width), y = newY.coerceIn(0f, 1f - ann.height))
                    } else ann
                    is Annotation.ImageAnnotation -> if (ann.id == annotationId) {
                        ann.copy(x = newX.coerceIn(0f, 1f - ann.width), y = newY.coerceIn(0f, 1f - ann.height))
                    } else ann
                    else -> ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun updateTextContent(pageIndex: Int, annotationId: String, newText: String) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.TextAnnotation && ann.id == annotationId) {
                    ann.copy(text = newText)
                } else {
                    ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun updateAnnotationSize(pageIndex: Int, annotationId: String, newWidth: Float, newHeight: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                when (ann) {
                    is Annotation.TextAnnotation -> if (ann.id == annotationId) {
                        ann.copy(
                            width = newWidth.coerceIn(0.08f, 1f - ann.x),
                            height = newHeight.coerceIn(0.04f, 1f - ann.y)
                        )
                    } else ann
                    is Annotation.ImageAnnotation -> if (ann.id == annotationId) {
                        ann.copy(
                            width = newWidth.coerceIn(0.06f, 1f - ann.x),
                            height = newHeight.coerceIn(0.04f, 1f - ann.y)
                        )
                    } else ann
                    else -> ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun undoLastAnnotation() {
        val currentPage = _uiState.value.currentPage
        val currentList = _uiState.value.annotations[currentPage] ?: return
        if (currentList.isNotEmpty()) {
            val updatedList = currentList.dropLast(1)
            _uiState.update { state ->
                val updatedMap = if (updatedList.isEmpty()) {
                    state.annotations - currentPage
                } else {
                    state.annotations + (currentPage to updatedList)
                }
                state.copy(annotations = updatedMap)
            }
        }
    }

    fun clearCurrentPageAnnotations() {
        val currentPage = _uiState.value.currentPage
        _uiState.update { state ->
            state.copy(annotations = state.annotations - currentPage)
        }
    }

    fun saveAnnotatedPdf(context: Context, destinationUri: Uri, onComplete: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val success = withContext(Dispatchers.IO) {
                    synchronized(rendererLock) {
                        val renderer = pdfRenderer ?: return@withContext false
                        val pdfDoc = android.graphics.pdf.PdfDocument()
                        val annotationsMap = _uiState.value.annotations
                        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val pWidth = page.width
                                val pHeight = page.height
                                val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(
                                    pWidth,
                                    pHeight,
                                    i + 1
                                ).create()
                                val pdfPage = pdfDoc.startPage(pageInfo)
                                val canvas = pdfPage.canvas

                                val renderScale = 2.5f
                                val renderWidth = max(1, (pWidth * renderScale).toInt())
                                val renderHeight = max(1, (pHeight * renderScale).toInt())
                                val bitmap = Bitmap.createBitmap(renderWidth, renderHeight, Bitmap.Config.ARGB_8888)
                                android.graphics.Canvas(bitmap).drawColor(android.graphics.Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                canvas.drawBitmap(
                                    bitmap,
                                    null,
                                    RectF(0f, 0f, pWidth.toFloat(), pHeight.toFloat()),
                                    bitmapPaint
                                )
                                bitmap.recycle()

                                val pageAnnotations = annotationsMap[i] ?: emptyList()
                                for (ann in pageAnnotations) {
                                    when (ann) {
                                        is Annotation.PathAnnotation -> {
                                            val paint = Paint().apply {
                                                color = android.graphics.Color.argb(
                                                    (ann.color.alpha * 255).toInt(),
                                                    (ann.color.red * 255).toInt(),
                                                    (ann.color.green * 255).toInt(),
                                                    (ann.color.blue * 255).toInt()
                                                )
                                                strokeWidth = max(1f, ann.strokeWidth * pWidth)
                                                style = Paint.Style.STROKE
                                                strokeCap = Paint.Cap.ROUND
                                                strokeJoin = Paint.Join.ROUND
                                                isAntiAlias = true
                                                if (ann.isHighlighter) {
                                                    alpha = min(alpha, 110)
                                                }
                                            }
                                            val points = ann.points
                                            if (points.size > 1) {
                                                val path = android.graphics.Path().apply {
                                                    moveTo(points[0].x * pWidth, points[0].y * pHeight)
                                                    for (j in 1 until points.size) {
                                                        val previous = points[j - 1]
                                                        val current = points[j]
                                                        val midX = ((previous.x + current.x) / 2f) * pWidth
                                                        val midY = ((previous.y + current.y) / 2f) * pHeight
                                                        quadTo(
                                                            previous.x * pWidth,
                                                            previous.y * pHeight,
                                                            midX,
                                                            midY
                                                        )
                                                    }
                                                    lineTo(points.last().x * pWidth, points.last().y * pHeight)
                                                }
                                                canvas.drawPath(path, paint)
                                            } else if (points.size == 1) {
                                                val p = points[0]
                                                canvas.drawPoint(p.x * pWidth, p.y * pHeight, paint)
                                            }
                                        }
                                        is Annotation.TextAnnotation -> {
                                            if (ann.text.isNotEmpty()) {
                                                val textPaint = TextPaint().apply {
                                                    color = android.graphics.Color.argb(
                                                        (ann.color.alpha * 255).toInt(),
                                                        (ann.color.red * 255).toInt(),
                                                        (ann.color.green * 255).toInt(),
                                                        (ann.color.blue * 255).toInt()
                                                    )
                                                    textSize = ann.fontSize * (pWidth / 595f)
                                                    isAntiAlias = true
                                                }
                                                val maxWidth = max(1, (ann.width * pWidth).toInt())
                                                val layout = StaticLayout.Builder
                                                    .obtain(ann.text, 0, ann.text.length, textPaint, maxWidth)
                                                    .build()
                                                canvas.save()
                                                canvas.translate(ann.x * pWidth, ann.y * pHeight)
                                                layout.draw(canvas)
                                                canvas.restore()
                                            }
                                        }
                                        is Annotation.ImageAnnotation -> {
                                            try {
                                                val imgUri = Uri.parse(ann.uriString)
                                                val inputStream = if (imgUri.scheme == "file") {
                                                    val path = imgUri.path
                                                    if (path != null) java.io.FileInputStream(File(path)) else null
                                                } else {
                                                    context.contentResolver.openInputStream(imgUri)
                                                }
                                                val imgBitmap = inputStream?.use { BitmapFactory.decodeStream(it) }
                                                if (imgBitmap != null) {
                                                    val destRect = RectF(
                                                        ann.x * pWidth,
                                                        ann.y * pHeight,
                                                        (ann.x + ann.width) * pWidth,
                                                        (ann.y + ann.height) * pHeight
                                                    )
                                                    canvas.drawBitmap(imgBitmap, null, destRect, bitmapPaint)
                                                    imgBitmap.recycle()
                                                }
                                            } catch (_: Exception) {
                                            }
                                        }
                                    }
                                }

                                pdfDoc.finishPage(pdfPage)
                            }
                        }

                        context.contentResolver.openOutputStream(destinationUri)?.use { outputStream ->
                            pdfDoc.writeTo(outputStream)
                        } ?: return@withContext false
                        pdfDoc.close()
                        true
                    }
                }

                if (success) {
                    onComplete(true, null)
                } else {
                    onComplete(false, "Failed to write PDF to output stream")
                }
            } catch (e: Exception) {
                onComplete(false, e.localizedMessage ?: "Unknown error during save")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            synchronized(rendererLock) {
                pdfRenderer?.close()
                parcelFileDescriptor?.close()
            }
        } catch (_: Exception) {
        }
    }
}
