package com.press.pdfeditor.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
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
import com.press.pdfeditor.model.FormEdit
import com.press.pdfeditor.model.FormFieldType
import com.press.pdfeditor.model.FormWidget
import com.press.pdfeditor.model.PdfTextRun
import com.press.pdfeditor.model.ToolType
import com.press.pdfeditor.util.PageMapping
import com.press.pdfeditor.util.PageOps
import com.press.pdfeditor.util.PdfExporter
import com.press.pdfeditor.util.PdfFormEngine
import com.press.pdfeditor.util.PdfTextEditor
import com.press.pdfeditor.util.PdfTextExtractor
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.PDDocument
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
    val textRuns: Map<Int, List<PdfTextRun>> = emptyMap(),
    val selectedTextRunId: String? = null,
    /** True when the PDF has fillable AcroForm fields. */
    val hasForm: Boolean = false,
    /** Size in MB when form detection was skipped because the file is large; null otherwise. */
    val formScanSkippedMb: Int? = null,
    /** Per-page form widgets; null until loaded (and reset whenever the document file changes). */
    val formWidgets: Map<Int, List<FormWidget>>? = null,
    val selectedFormWidgetId: String? = null,
    /** Bumped whenever the underlying PDF file changes (e.g. a text edit) so pages re-render. */
    val documentVersion: Int = 0,
    val isApplyingEdit: Boolean = false,
    /** Number of document-level changes (page ops / text edits) that can be undone. */
    val documentHistorySize: Int = 0,
    val errorMessage: String? = null
)

class PdfViewModel : ViewModel() {
    private companion object {
        const val FALLBACK_FONT_NAME = "Roboto-Regular"
        const val MAX_HISTORY = 10
        const val MAX_FORM_SCAN_BYTES = 30L * 1024 * 1024
    }

    private val _uiState = MutableStateFlow(PdfUiState())
    val uiState: StateFlow<PdfUiState> = _uiState.asStateFlow()

    private var parcelFileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentFile: File? = null
    private val rendererLock = Any()

    // PDFBox document used for text extraction (and later in-place edits). Guarded by pdfBoxLock.
    private val pdfBoxLock = Any()
    private var pdfBoxDoc: PDDocument? = null

    private fun closePdfBoxDoc() {
        synchronized(pdfBoxLock) {
            try { pdfBoxDoc?.close() } catch (_: Exception) {}
            pdfBoxDoc = null
        }
    }

    /** Extracts selectable text lines for [pageIndex] off the main thread; result is cached in state. */
    fun loadTextRuns(pageIndex: Int) {
        if (_uiState.value.textRuns.containsKey(pageIndex)) return
        val file = currentFile ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val runs = try {
                synchronized(pdfBoxLock) {
                    val doc = pdfBoxDoc ?: PDDocument.load(file).also { pdfBoxDoc = it }
                    PdfTextExtractor.extract(doc, pageIndex)
                }
            } catch (_: Exception) {
                emptyList()
            }
            _uiState.update { it.copy(textRuns = it.textRuns + (pageIndex to runs)) }
        }
    }

    /**
     * Rewrites the run's text directly in the page content stream, saves the result, and swaps the
     * preview renderer to the new file so the page shows the real edited PDF (no overlay).
     * [onResult] receives (success, message). On success the message is non-null when the font changed.
     */
    fun commitTextEdit(context: Context, run: PdfTextRun, newText: String, onResult: (Boolean, String?) -> Unit) {
        if (newText == run.text) {
            onResult(true, null)
            return
        }
        val source = currentFile ?: return onResult(false, "No document loaded")
        _uiState.update { it.copy(isApplyingEdit = true) }
        viewModelScope.launch {
            try {
                val (newFile, outcome) = withContext(Dispatchers.IO) {
                    synchronized(pdfBoxLock) {
                        val doc = pdfBoxDoc ?: PDDocument.load(source).also { pdfBoxDoc = it }
                        val outcome = try {
                            PdfTextEditor.replaceRun(doc, run, newText) {
                                PdfTextEditor.findEmbeddedFont(doc, FALLBACK_FONT_NAME)
                                    // pdfbox-android's subsetter produces unusable fonts, so embed the full TTF
                                    // once and reuse it for later edits.
                                    ?: context.assets.open("fonts/Roboto-Regular.ttf").use { PDType0Font.load(doc, it, false) }
                            }
                        } catch (e: Exception) {
                            // Doc may be half-modified; drop it so the next action reloads from disk.
                            closePdfBoxDoc()
                            throw e
                        }
                        val out = File(context.cacheDir, "edited_${System.currentTimeMillis()}.pdf")
                        doc.save(out)
                        // Subset fonts can't be extended after saving, so reload from the saved file next time.
                        closePdfBoxDoc()
                        out to outcome
                    }
                }
                val snapshot = Snapshot(source, _uiState.value.annotations)
                withContext(Dispatchers.IO) { swapRendererTo(newFile) }
                pushHistory(snapshot)
                _uiState.update {
                    it.copy(
                        textRuns = it.textRuns - run.pageIndex,
                        selectedTextRunId = null,
                        documentVersion = it.documentVersion + 1,
                        isApplyingEdit = false
                    )
                }
                onResult(
                    true,
                    if (outcome.fontChanged) "Text updated. The original font couldn't draw every character, so this line uses Roboto." else null
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(isApplyingEdit = false) }
                onResult(false, e.localizedMessage ?: "Failed to edit text")
            }
        }
    }

    // ---- Fillable forms ---------------------------------------------------------------------------

    /**
     * Checks (off the main thread) whether the current file has fillable fields. Large files are skipped
     * automatically because PDFBox loads the whole document into memory; [scanForForm] can force it.
     */
    private fun detectForm(force: Boolean = false, onDone: ((Boolean, String?) -> Unit)? = null) {
        val file = currentFile ?: return
        if (!force && file.length() > MAX_FORM_SCAN_BYTES) {
            _uiState.update { it.copy(hasForm = false, formScanSkippedMb = (file.length() / (1024 * 1024)).toInt()) }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            var error: String? = null
            val has = try {
                synchronized(pdfBoxLock) {
                    val doc = pdfBoxDoc ?: PDDocument.load(file).also { pdfBoxDoc = it }
                    PdfFormEngine.hasFillableFields(doc)
                }
            } catch (_: OutOfMemoryError) {
                closePdfBoxDoc()
                error = "This file is too large to scan on this device."
                false
            } catch (e: Exception) {
                error = e.localizedMessage ?: "Couldn't scan this file."
                false
            }
            if (currentFile == file) {
                _uiState.update { it.copy(hasForm = has, formScanSkippedMb = if (has || error == null) null else it.formScanSkippedMb) }
            }
            onDone?.invoke(has, error)
        }
    }

    /** User-requested scan for a large file. [onResult] gets (foundFields, errorMessage). */
    fun scanForForm(onResult: (Boolean, String?) -> Unit) = detectForm(force = true, onDone = onResult)

    fun loadFormWidgets() {
        if (_uiState.value.formWidgets != null) return
        val file = currentFile ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val widgets = try {
                synchronized(pdfBoxLock) {
                    val doc = pdfBoxDoc ?: PDDocument.load(file).also { pdfBoxDoc = it }
                    PdfFormEngine.extract(doc)
                }
            } catch (_: Exception) {
                emptyMap()
            }
            // Ignore the result if the file changed while we were reading.
            if (currentFile == file) _uiState.update { it.copy(formWidgets = widgets) }
        }
    }

    fun selectFormWidget(id: String?) {
        _uiState.update { it.copy(selectedFormWidgetId = id) }
    }

    /** Widget under the tap. Exact hits win (smallest first); otherwise the nearest one within a small margin. */
    fun findFormWidgetAt(pageIndex: Int, x: Float, y: Float): FormWidget? {
        val widgets = _uiState.value.formWidgets?.get(pageIndex) ?: return null
        widgets.filter { x >= it.x && x <= it.x + it.width && y >= it.y && y <= it.y + it.height }
            .minByOrNull { it.width * it.height }?.let { return it }
        val pad = 0.006f
        fun distance(w: FormWidget): Float {
            val dx = maxOf(w.x - x, 0f, x - (w.x + w.width))
            val dy = maxOf(w.y - y, 0f, y - (w.y + w.height))
            return maxOf(dx, dy)
        }
        return widgets.filter { distance(it) <= pad }.minByOrNull { distance(it) }
    }

    /** Next/previous widget in reading order (radio groups count once, read-only fields are skipped). */
    fun adjacentFormWidget(currentId: String?, delta: Int): FormWidget? {
        val all = _uiState.value.formWidgets ?: return null
        val seenRadio = HashSet<String>()
        val ordered = all.keys.sorted().flatMap { all[it].orEmpty() }.filter { w ->
            !w.readOnly && (w.type != FormFieldType.RADIO || seenRadio.add(w.fieldName))
        }
        if (ordered.isEmpty()) return null
        val i = ordered.indexOfFirst { it.id == currentId }
        val next = if (i < 0) (if (delta > 0) 0 else ordered.lastIndex) else Math.floorMod(i + delta, ordered.size)
        return ordered[next]
    }

    /** Writes a value into the real PDF field and swaps the preview to the updated file. */
    fun applyFormEdit(context: Context, edit: FormEdit, onResult: (Boolean, String?) -> Unit) {
        applyPageChange(context, onResult) { doc ->
            PdfFormEngine.apply(doc, edit)
            PageMapping((0 until doc.numberOfPages).map { it })
        }
    }

    // ---- Document history (page operations + text edits) ----------------------------------------

    private class Snapshot(val file: File, val annotations: Map<Int, List<Annotation>>)

    private val history = ArrayDeque<Snapshot>()

    private fun pushHistory(snapshot: Snapshot) {
        history.addLast(snapshot)
        while (history.size > MAX_HISTORY) deleteIfEdited(history.removeFirst().file)
        _uiState.update { it.copy(documentHistorySize = history.size) }
    }

    private fun clearHistory() {
        history.forEach { deleteIfEdited(it.file) }
        history.clear()
        _uiState.update { it.copy(documentHistorySize = 0) }
    }

    private fun deleteIfEdited(f: File) {
        if (f.name.startsWith("edited_") && f != currentFile) f.delete()
    }

    /** Opens [file] in the preview renderer (replacing the old one) and returns its page sizes. */
    private fun swapRendererTo(file: File): List<PdfPageSize> = synchronized(rendererLock) {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        val sizes = (0 until renderer.pageCount).map { i ->
            renderer.openPage(i).use { PdfPageSize(it.width, it.height) }
        }
        pdfRenderer?.close()
        parcelFileDescriptor?.close()
        parcelFileDescriptor = pfd
        pdfRenderer = renderer
        currentFile = file
        sizes
    }

    /** Reverts the last page operation or text edit (restores the previous file and annotations). */
    fun undoDocumentChange(onResult: (Boolean, String?) -> Unit) {
        val snapshot = history.removeLastOrNull() ?: return onResult(false, "Nothing to undo")
        _uiState.update { it.copy(isApplyingEdit = true) }
        viewModelScope.launch {
            try {
                val replaced = currentFile
                val sizes = withContext(Dispatchers.IO) {
                    closePdfBoxDoc()
                    swapRendererTo(snapshot.file)
                }
                replaced?.let { deleteIfEdited(it) }
                _uiState.update {
                    it.copy(
                        pageCount = sizes.size,
                        pageSizes = sizes,
                        annotations = snapshot.annotations,
                        textRuns = emptyMap(),
                        selectedTextRunId = null,
                        formWidgets = null,
                        currentPage = it.currentPage.coerceIn(0, sizes.size - 1),
                        documentVersion = it.documentVersion + 1,
                        documentHistorySize = history.size,
                        isApplyingEdit = false
                    )
                }
                detectForm()
                onResult(true, null)
            } catch (e: Exception) {
                _uiState.update { it.copy(isApplyingEdit = false) }
                onResult(false, e.localizedMessage ?: "Undo failed")
            }
        }
    }

    /**
     * Runs [mutate] on the PDF structure, saves a new file, swaps the preview to it, and remaps overlay
     * annotations according to the returned [PageMapping].
     */
    private fun applyPageChange(
        context: Context,
        onResult: (Boolean, String?) -> Unit,
        afterSave: () -> Unit = {},
        mutate: (PDDocument) -> PageMapping
    ) {
        val source = currentFile ?: return onResult(false, "No document loaded")
        _uiState.update { it.copy(isApplyingEdit = true) }
        viewModelScope.launch {
            try {
                val snapshot = Snapshot(source, _uiState.value.annotations)
                val (newFile, mapping) = withContext(Dispatchers.IO) {
                    try {
                        synchronized(pdfBoxLock) {
                            val doc = pdfBoxDoc ?: PDDocument.load(source).also { pdfBoxDoc = it }
                            val mapping = try {
                                mutate(doc)
                            } catch (e: Exception) {
                                closePdfBoxDoc()
                                throw e
                            }
                            val out = File(context.cacheDir, "edited_${System.nanoTime()}.pdf")
                            doc.save(out)
                            closePdfBoxDoc()
                            out to mapping
                        }
                    } finally {
                        afterSave()
                    }
                }
                val sizes = withContext(Dispatchers.IO) { swapRendererTo(newFile) }
                pushHistory(snapshot)
                _uiState.update { st ->
                    st.copy(
                        pageCount = sizes.size,
                        pageSizes = sizes,
                        annotations = PageOps.remap(st.annotations, mapping, st.pageSizes),
                        textRuns = emptyMap(),
                        selectedTextRunId = null,
                        formWidgets = null,
                        currentPage = st.currentPage.coerceIn(0, sizes.size - 1),
                        documentVersion = st.documentVersion + 1,
                        isApplyingEdit = false
                    )
                }
                detectForm()
                onResult(true, null)
            } catch (e: Exception) {
                _uiState.update { it.copy(isApplyingEdit = false) }
                onResult(false, e.localizedMessage ?: "Page operation failed")
            }
        }
    }

    /** Rotates the given pages by [quarterTurnsCw] * 90 degrees (use 3 for counter-clockwise). */
    fun rotatePages(context: Context, pages: Set<Int>, quarterTurnsCw: Int, onResult: (Boolean, String?) -> Unit) {
        applyPageChange(context, onResult) { doc ->
            for (i in pages) {
                val page = doc.getPage(i)
                page.rotation = (((page.rotation + 90 * quarterTurnsCw) % 360) + 360) % 360
            }
            PageMapping((0 until doc.numberOfPages).map { it }, pages.associateWith { quarterTurnsCw })
        }
    }

    fun deletePages(context: Context, pages: Set<Int>, onResult: (Boolean, String?) -> Unit) {
        applyPageChange(context, onResult) { doc ->
            val n = doc.numberOfPages
            if (pages.size >= n) throw IllegalStateException("A PDF needs at least one page")
            for (i in pages.sortedDescending()) doc.removePage(i)
            PageMapping((0 until n).filter { it !in pages })
        }
    }

    /** [order] lists, for each new position, the old page index. */
    fun reorderPages(context: Context, order: List<Int>, onResult: (Boolean, String?) -> Unit) {
        applyPageChange(context, onResult) { doc ->
            val n = doc.numberOfPages
            require(order.size == n && order.toSet().size == n) { "Invalid page order" }
            val pages = (0 until n).map { doc.getPage(it) }
            repeat(n) { doc.removePage(0) }
            order.forEach { doc.addPage(pages[it]) }
            PageMapping(order)
        }
    }

    /** Appends all pages of the PDF at [uri] to the end of the current document. */
    fun appendPdf(context: Context, uri: Uri, onResult: (Boolean, String?) -> Unit) {
        var other: PDDocument? = null
        applyPageChange(context, onResult, afterSave = { other?.close() }) { doc ->
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Could not open the selected PDF")
            val src = PDDocument.load(bytes).also { other = it }
            val before = doc.numberOfPages
            for (page in src.pages) doc.importPage(page)
            PageMapping((0 until before).map { it } + List(doc.numberOfPages - before) { null })
        }
    }

    /** Writes the given pages (with their overlay annotations) to a new PDF at [dest]. */
    fun extractPages(context: Context, pages: Set<Int>, dest: Uri, onResult: (Boolean, String?) -> Unit) {
        if (pages.isEmpty()) return onResult(false, "No pages selected")
        val source = currentFile ?: return onResult(false, "No document loaded")
        val annotations = _uiState.value.annotations
        val sortedPages = pages.sorted()
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val tmp = File(context.cacheDir, "extract_${System.nanoTime()}.pdf")
                    try {
                        synchronized(pdfBoxLock) {
                            val doc = pdfBoxDoc ?: PDDocument.load(source).also { pdfBoxDoc = it }
                            PDDocument().use { out ->
                                for (i in sortedPages) out.importPage(doc.getPage(i))
                                out.save(tmp)
                            }
                        }
                        val remapped = PageOps.remap(annotations, PageMapping(sortedPages), _uiState.value.pageSizes)
                        context.contentResolver.openOutputStream(dest)?.use { out ->
                            PdfExporter.export(context, tmp, remapped, out)
                        } ?: throw IllegalStateException("Could not write the output file")
                    } finally {
                        tmp.delete()
                    }
                }
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.localizedMessage ?: "Extract failed")
            }
        }
    }

    fun selectTextRun(id: String?) {
        _uiState.update { it.copy(selectedTextRunId = id) }
    }

    /** Topmost text run on [pageIndex] containing the normalized point (with a small tap tolerance). */
    fun findTextRunAt(pageIndex: Int, x: Float, y: Float): PdfTextRun? {
        val runs = _uiState.value.textRuns[pageIndex] ?: return null
        val pad = 0.004f
        return runs.firstOrNull {
            x >= it.x - pad && x <= it.x + it.width + pad && y >= it.y - pad && y <= it.y + it.height + pad
        }
    }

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
        closePdfBoxDoc()
        clearHistory()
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
                        annotations = emptyMap(),
                        documentVersion = it.documentVersion + 1,
                        textRuns = emptyMap(),
                        selectedTextRunId = null,
                        hasForm = false,
                        formScanSkippedMb = null,
                        formWidgets = null,
                        selectedFormWidgetId = null
                    )
                }
            }
            detectForm()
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
        _uiState.update { it.copy(activeTool = tool, selectedTextRunId = null, selectedFormWidgetId = null) }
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

    private fun calculateMinHeight(text: String, fontSize: Float, lineHeightMultiplier: Float): Float {
        val lineCount = max(1, text.split("\n").size + (text.length / 25))
        return (lineCount * fontSize * lineHeightMultiplier / 842f).coerceIn(0.04f, 0.8f)
    }

    fun updateTextFontSize(pageIndex: Int, annotationId: String, newFontSize: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.TextAnnotation && ann.id == annotationId) {
                    val minH = calculateMinHeight(ann.text, newFontSize, ann.lineHeightMultiplier)
                    ann.copy(fontSize = newFontSize, height = max(ann.height, minH))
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
            is Annotation.BoxTextAnnotation -> {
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
                    is Annotation.BoxTextAnnotation -> if (ann.id == annotationId) {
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
                    val minH = calculateMinHeight(newText, ann.fontSize, ann.lineHeightMultiplier)
                    ann.copy(text = newText, height = max(ann.height, minH))
                } else {
                    ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun updateTextLetterSpacing(pageIndex: Int, annotationId: String, newSpacing: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.TextAnnotation && ann.id == annotationId) {
                    ann.copy(letterSpacing = newSpacing.coerceIn(0f, 10f))
                } else {
                    ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun updateTextLineHeight(pageIndex: Int, annotationId: String, newLineHeight: Float) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.TextAnnotation && ann.id == annotationId) {
                    val minH = calculateMinHeight(ann.text, ann.fontSize, newLineHeight)
                    ann.copy(lineHeightMultiplier = newLineHeight.coerceIn(0.5f, 3.0f), height = max(ann.height, minH))
                } else {
                    ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun updateBoxTextContent(pageIndex: Int, annotationId: String, newText: String) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.BoxTextAnnotation && ann.id == annotationId) {
                    val count = ann.boxCount
                    val clampedText = if (newText.length > count) newText.take(count) else newText
                    ann.copy(text = clampedText)
                } else {
                    ann
                }
            }
            state.copy(annotations = state.annotations + (pageIndex to updatedList))
        }
    }

    fun updateBoxCount(pageIndex: Int, annotationId: String, newBoxCount: Int) {
        _uiState.update { state ->
            val currentList = state.annotations[pageIndex] ?: return@update state
            val updatedList = currentList.map { ann ->
                if (ann is Annotation.BoxTextAnnotation && ann.id == annotationId) {
                    val count = newBoxCount.coerceIn(1, 30)
                    val clampedText = if (ann.text.length > count) ann.text.take(count) else ann.text
                    ann.copy(boxCount = count, text = clampedText)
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
                        val lineCount = max(1, ann.text.split("\n").size + (ann.text.length / 25))
                        val minH = (lineCount * ann.fontSize * ann.lineHeightMultiplier / 842f).coerceIn(0.04f, 0.6f)
                        ann.copy(
                            width = newWidth.coerceIn(0.08f, 1f - ann.x),
                            height = newHeight.coerceIn(minH, 1f - ann.y)
                        )
                    } else ann
                    is Annotation.BoxTextAnnotation -> if (ann.id == annotationId) {
                        ann.copy(
                            width = newWidth.coerceIn(0.06f, 1f - ann.x),
                            height = newHeight.coerceIn(0.015f, 1f - ann.y)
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
                    val source = currentFile ?: return@withContext false
                    val annotations = _uiState.value.annotations
                    // Export edits a copy of the original file via PDFBox; PdfRenderer is not touched.
                    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        PdfExporter.export(context, source, annotations, out)
                        true
                    } ?: false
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
        closePdfBoxDoc()
        try {
            synchronized(rendererLock) {
                pdfRenderer?.close()
                parcelFileDescriptor?.close()
            }
        } catch (_: Exception) {
        }
    }
}
