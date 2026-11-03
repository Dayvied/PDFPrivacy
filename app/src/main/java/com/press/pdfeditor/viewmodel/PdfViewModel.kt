package com.press.pdfeditor.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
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

data class PdfUiState(
    val isLoading: Boolean = false,
    val fileName: String = "Sample Document.pdf",
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val activeTool: ToolType = ToolType.VIEW,
    val currentColor: Color = Color.Black,
    val strokeWidth: Float = 6f,
    val currentFontSize: Float = 16f,
    val savedSignatures: List<String> = emptyList(),
    val annotations: Map<Int, List<Annotation>> = emptyMap(),
    val errorMessage: String? = null
)

class PdfViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PdfUiState())
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    private var parcelFileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentFile: File? = null
    private var currentUri: Uri? = null

    fun loadSamplePdf(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    SamplePdfGenerator.createSamplePdf(context)
                }
                currentFile = file
                currentUri = null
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
                val pfd = withContext(Dispatchers.IO) {
                    context.contentResolver.openFileDescriptor(uri, "r")
                }
                if (pfd != null) {
                    currentUri = uri
                    currentFile = null
                    openRenderer(pfd, fileName)
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Could not open file descriptor") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to open PDF: ${e.localizedMessage}") }
            }
        }
    }

    private fun openRenderer(pfd: ParcelFileDescriptor, name: String) {
        try {
            parcelFileDescriptor?.close()
            pdfRenderer?.close()

            parcelFileDescriptor = pfd
            val renderer = PdfRenderer(pfd)
            pdfRenderer = renderer

            _uiState.update {
                it.copy(
                    isLoading = false,
                    fileName = name,
                    pageCount = renderer.pageCount,
                    currentPage = 0,
                    annotations = emptyMap<Int, List<Annotation>>()
                )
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

    fun renderPageToBitmap(pageIndex: Int, width: Int, height: Int): Bitmap? {
        val renderer = pdfRenderer ?: return null
        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
        try {
            renderer.openPage(pageIndex).use { page ->
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                // Fill white background
                val canvas = android.graphics.Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return bitmap
            }
        } catch (e: Exception) {
            return null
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
            } catch (_: Exception) {}
            loadSavedSignatures(context)
        }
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
            val updatedList = currentList + annotation
            val updatedMap = state.annotations + (pageIndex to updatedList)
            state.copy(annotations = updatedMap)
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

    fun updateAnnotationPosition(pageIndex: Int, annotationId: String, newX: Float, newY: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                when (ann) {
                    is Annotation.TextAnnotation -> if (ann.id == annotationId) ann.copy(x = newX, y = newY) else ann
                    is Annotation.ImageAnnotation -> if (ann.id == annotationId) ann.copy(x = newX, y = newY) else ann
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
                    is Annotation.TextAnnotation -> if (ann.id == annotationId) ann.copy(width = maxOf(60f, newWidth), height = maxOf(30f, newHeight)) else ann
                    is Annotation.ImageAnnotation -> if (ann.id == annotationId) ann.copy(width = maxOf(40f, newWidth), height = maxOf(40f, newHeight)) else ann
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
            val renderer = pdfRenderer
            if (renderer == null) {
                onComplete(false, "No PDF loaded")
                return@launch
            }

            try {
                val success = withContext(Dispatchers.IO) {
                    val pdfDoc = android.graphics.pdf.PdfDocument()
                    val annotationsMap = _uiState.value.annotations

                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val pWidth = page.width
                            val pHeight = page.height
                            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pWidth, pHeight, i + 1).create()
                            val pdfPage = pdfDoc.startPage(pageInfo)
                            val canvas = pdfPage.canvas

                            // HIGH RES: 2.5x scale (approx 1487 x 2105 sharp pixels!)
                            val renderScale = 2.5f
                            val renderWidth = (pWidth * renderScale).toInt()
                            val renderHeight = (pHeight * renderScale).toInt()

                            val bitmap = Bitmap.createBitmap(renderWidth, renderHeight, Bitmap.Config.ARGB_8888)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            // Draw high-res bitmap scaled smoothly onto native PDF page bounds
                            val destRect = android.graphics.RectF(0f, 0f, pWidth.toFloat(), pHeight.toFloat())
                            canvas.drawBitmap(bitmap, null, destRect, null)
                            bitmap.recycle()

                            val scaleX = pWidth.toFloat() / 1190f
                            val scaleY = pHeight.toFloat() / 1684f

                            // Draw annotations on top
                            val pageAnnotations = annotationsMap[i] ?: emptyList()
                            for (ann in pageAnnotations) {
                                when (ann) {
                                    is Annotation.PathAnnotation -> {
                                        val paint = android.graphics.Paint().apply {
                                            color = android.graphics.Color.argb(
                                                (ann.color.alpha * 255).toInt(),
                                                (ann.color.red * 255).toInt(),
                                                (ann.color.green * 255).toInt(),
                                                (ann.color.blue * 255).toInt()
                                            )
                                            strokeWidth = ann.strokeWidth * scaleX
                                            style = android.graphics.Paint.Style.STROKE
                                            strokeCap = android.graphics.Paint.Cap.ROUND
                                            strokeJoin = android.graphics.Paint.Join.ROUND
                                            isAntiAlias = true
                                            if (ann.isHighlighter) {
                                                alpha = 100 // translucent
                                                strokeWidth *= 2.5f
                                            }
                                        }
                                        val points = ann.points
                                        if (points.size > 1) {
                                            for (j in 0 until points.size - 1) {
                                                val p1 = points[j]
                                                val p2 = points[j + 1]
                                                canvas.drawLine(p1.x * scaleX, p1.y * scaleY, p2.x * scaleX, p2.y * scaleY, paint)
                                            }
                                        } else if (points.size == 1) {
                                            val p = points[0]
                                            canvas.drawPoint(p.x * scaleX, p.y * scaleY, paint)
                                        }
                                    }
                                    is Annotation.TextAnnotation -> {
                                        if (ann.text.isNotEmpty()) {
                                            val paint = android.graphics.Paint().apply {
                                                color = android.graphics.Color.argb(
                                                    (ann.color.alpha * 255).toInt(),
                                                    (ann.color.red * 255).toInt(),
                                                    (ann.color.green * 255).toInt(),
                                                    (ann.color.blue * 255).toInt()
                                                )
                                                //textSize = ann.fontSize * scaleX * 1.5f
                                                textSize = ann.fontSize * (pWidth.toFloat() / 595f)

                                                isAntiAlias = true
                                                isFakeBoldText = true
                                            }
                                            //canvas.drawText(ann.text, ann.x * scaleX, (ann.y + 20f) * scaleY, paint)
                                            // Account for top padding (approx 12f) and text baseline offset (~textSize * 0.8f)
                                            //canvas.drawText(ann.text, (ann.x + 6f) * scaleX, (ann.y + 24f) * scaleY, paint)
                                            val pdfX = ann.x * pWidth
                                            //val pdfY = (ann.y * pHeight) + (18f * (pWidth.toFloat() / 595f)) // baseline adjustment
                                            val pdfY = (ann.y * pHeight) + (paint.textSize * 0.8f)

                                            canvas.drawText(ann.text, pdfX, pdfY, paint)
                                        }
                                    }
                                    is Annotation.ImageAnnotation -> {
                                        try {
                                            val imgUri = Uri.parse(ann.uriString)
                                            val inputStream = context.contentResolver.openInputStream(imgUri)
                                            val imgBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                                            inputStream?.close()
                                            if (imgBitmap != null) {
                                                val imgX = if (ann.x <= 1.0f) ann.x * pWidth else ann.x
                                                val imgY = if (ann.y <= 1.0f) ann.y * pHeight else ann.y

                                                val imgWidth = ann.width * (pWidth.toFloat() / 595f)
                                                val imgHeight = ann.height * (pHeight.toFloat() / 842f)

                                                val destRect = android.graphics.RectF(
                                                    imgX,
                                                    imgY,
                                                    imgX + imgWidth,
                                                    imgY + imgHeight
                                                )
                                                canvas.drawBitmap(imgBitmap, null, destRect, null)
                                                imgBitmap.recycle()
                                            }
                                        } catch (_: Exception) {}
                                    }
                                }
                            }

                            pdfDoc.finishPage(pdfPage)
                        }
                    }

                    context.contentResolver.openOutputStream(destinationUri)?.use { outputStream ->
                        pdfDoc.writeTo(outputStream)
                    }
                    pdfDoc.close()
                    true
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
            pdfRenderer?.close()
            parcelFileDescriptor?.close()
        } catch (_: Exception) {}
    }
}
