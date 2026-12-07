package com.press.pdfeditor.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.RadioButton
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.press.pdfeditor.model.FormWidget
import com.press.pdfeditor.model.FormFieldType
import com.press.pdfeditor.model.FormEdit
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.BorderAll
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.content.Context
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.press.pdfeditor.model.Annotation
import com.press.pdfeditor.model.ToolType
import com.press.pdfeditor.viewmodel.PdfPageSize
import com.press.pdfeditor.viewmodel.PdfUiState
import com.press.pdfeditor.viewmodel.PdfViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(viewModel: PdfViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var showTextDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }
    var currentLetterSpacing by remember { mutableStateOf(0f) }
    var currentLineHeight by remember { mutableStateOf(1.2f) }
    var pendingTextPage by remember { mutableStateOf(0) }
    var editingAnnotationId by remember { mutableStateOf<String?>(null) }
    var selectedAnnotationId by remember { mutableStateOf<String?>(null) }

    var showPageManager by remember { mutableStateOf(false) }
    // Form-filling state: a signature field being signed, a combo/list field being chosen, and the banner.
    var signatureTarget by remember { mutableStateOf<FormWidget?>(null) }
    var choiceDialogWidget by remember { mutableStateOf<FormWidget?>(null) }
    var showOpenMenu by remember { mutableStateOf(false) }
    var showScanCamera by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var formBannerDismissed by remember(uiState.fileName) { mutableStateOf(false) }
    var formScanning by remember(uiState.fileName) { mutableStateOf(false) }
    var formSkipDismissed by remember(uiState.fileName) { mutableStateOf(false) }
    var showSignaturePicker by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var pendingSignatureSpot by remember { mutableStateOf<Offset?>(null) }
    var pendingSignaturePage by remember { mutableStateOf(0) }

    var pendingImageRect by remember { mutableStateOf(Rect(0f, 0f, 0.25f, 0.18f)) }
    var pendingImagePage by remember { mutableStateOf(0) }

    var showBoxTextDialog by remember { mutableStateOf(false) }
    var boxTextInput by remember { mutableStateOf("") }
    var boxCountInput by remember { mutableStateOf("6") }
    var pendingBoxTextPage by remember { mutableStateOf(0) }
    var editingBoxTextId by remember { mutableStateOf<String?>(null) }

    var onAddBoxTextRequested: (Offset, Int) -> Unit = { offset, pIdx ->
        pendingBoxTextPage = pIdx
        boxTextInput = ""
        boxCountInput = "6"
        editingBoxTextId = null
        pendingSignatureSpot = offset
        showBoxTextDialog = true
    }

    var onEditBoxTextRequested: (Annotation.BoxTextAnnotation) -> Unit = { ann ->
        pendingBoxTextPage = ann.pageIndex
        boxTextInput = ann.text
        boxCountInput = ann.boxCount.toString()
        editingBoxTextId = ann.id
        showBoxTextDialog = true
    }

    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    fun unselectAllTextboxes() {
        selectedAnnotationId = null
    }

    fun placeSignature(uriString: String) {
        val page = pendingSignaturePage
        val targetWidth = 0.28f
        var bitmapAspect = 2.5f
        try {
            val uri = Uri.parse(uriString)
            val inputStream = if (uri.scheme == "file") {
                val path = uri.path
                if (path != null) java.io.FileInputStream(java.io.File(path)) else null
            } else {
                context.contentResolver.openInputStream(uri)
            }
            inputStream?.use { stream ->
                val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeStream(stream, null, options)
                if (options.outWidth > 0 && options.outHeight > 0) {
                    bitmapAspect = options.outWidth.toFloat() / options.outHeight.toFloat()
                }
            }
        } catch (_: Exception) {}

        val pageSize = uiState.pageSizes.getOrNull(page)
        val pageAspect = if (pageSize != null && pageSize.height > 0) {
            pageSize.width.toFloat() / pageSize.height.toFloat()
        } else 1f

        val target = signatureTarget
        signatureTarget = null
        // Signing a form field: fit the signature inside the field's box, keeping its aspect ratio.
        val calculatedWidth = if (target != null) {
            minOf(target.width * 0.95f, target.height * 0.9f * bitmapAspect / pageAspect)
        } else targetWidth
        val calculatedHeight = (calculatedWidth / bitmapAspect) * pageAspect
        val spot = if (target != null) {
            Offset(target.x + target.width / 2f, target.y + target.height / 2f)
        } else pendingSignatureSpot ?: Offset(0.55f, 0.78f)

        val annotation = Annotation.ImageAnnotation(
            pageIndex = page,
            uriString = uriString,
            x = (spot.x - calculatedWidth / 2f).coerceIn(0f, 1f - calculatedWidth),
            y = (spot.y - calculatedHeight / 2f).coerceIn(0f, 1f - calculatedHeight),
            width = calculatedWidth,
            height = calculatedHeight
        )
        viewModel.addAnnotation(page, annotation)
        selectedAnnotationId = annotation.id
    }

    LaunchedEffect(Unit) {
        viewModel.loadSavedSignatures(context)
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val name = getFileName(context, it) ?: "Document.pdf"
            viewModel.loadPdfFromUri(context, it, name)
        }
    }

    val scanScope = rememberCoroutineScope()
    var scanTipVisible by remember { mutableStateOf(false) }
    var scanChecking by remember { mutableStateOf(false) }
    // A finished scan waiting for the user to decide because some pages look blurry.
    var pendingScan by remember { mutableStateOf<Pair<Uri, List<Int>>?>(null) }

    fun openScan(pdfUri: Uri) {
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd_HHmm", java.util.Locale.US).format(java.util.Date())
        viewModel.loadPdfFromUri(context, pdfUri, "Scan_$stamp.pdf")
        snackbarMessage = "Scan opened. Sign or annotate, then tap Save."
    }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val scan = com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
                .fromActivityResultIntent(result.data)
            val pdfUri = scan?.pdf?.uri
            if (pdfUri == null) {
                snackbarMessage = "The scan didn't produce a PDF. Please try again."
            } else {
                val pageImages = scan.pages?.map { it.imageUri }.orEmpty()
                scanChecking = true
                scanScope.launch {
                    val blurry = withContext(Dispatchers.Default) {
                        pageImages.mapIndexedNotNull { i, uri ->
                            if (com.press.pdfeditor.util.ImageSharpness.analyze(context, uri)?.blurry == true) i + 1 else null
                        }
                    }
                    scanChecking = false
                    if (blurry.isEmpty()) openScan(pdfUri) else pendingScan = pdfUri to blurry
                }
            }
        }
    }

    fun startScan() {
        val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<android.app.Activity>().firstOrNull()
        if (activity == null) {
            snackbarMessage = "Scanner unavailable"
            return
        }
        val options = com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(25)
            .setResultFormats(
                com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_PDF,
                com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.RESULT_FORMAT_JPEG
            )
            .setScannerMode(com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        com.google.mlkit.vision.documentscanner.GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { sender -> scanLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
            .addOnFailureListener {
                snackbarMessage = "Document scanner isn't available on this device (it needs Google Play services). " +
                    "You can still open a PDF with the folder button."
            }
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        uri?.let { destUri ->
            viewModel.saveAnnotatedPdf(context, destUri) { success, error ->
                snackbarMessage = if (success) {
                    "PDF saved successfully!"
                } else {
                    "Failed to save PDF: $error"
                }
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { imgUri ->
            val persisted = viewModel.persistImage(context, imgUri)
            var bitmapAspect = 1f
            try {
                val parsed = Uri.parse(persisted)
                val inputStream = if (parsed.scheme == "file") {
                    val path = parsed.path
                    if (path != null) java.io.FileInputStream(java.io.File(path)) else null
                } else {
                    context.contentResolver.openInputStream(parsed)
                }
                inputStream?.use { stream ->
                    val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeStream(stream, null, options)
                    if (options.outWidth > 0 && options.outHeight > 0) {
                        bitmapAspect = options.outWidth.toFloat() / options.outHeight.toFloat()
                    }
                }
            } catch (_: Exception) {}

            val pageSize = uiState.pageSizes.getOrNull(pendingImagePage)
            val pageAspect = if (pageSize != null && pageSize.height > 0) {
                pageSize.width.toFloat() / pageSize.height.toFloat()
            } else 1f

            val width = pendingImageRect.width.coerceAtLeast(0.18f)
            val height = (width / bitmapAspect) * pageAspect

            val annotation = Annotation.ImageAnnotation(
                pageIndex = pendingImagePage,
                uriString = persisted,
                x = pendingImageRect.left.coerceIn(0f, 1f - width),
                y = pendingImageRect.top.coerceIn(0f, 1f - height),
                width = width,
                height = height
            )
            viewModel.addAnnotation(pendingImagePage, annotation)
            selectedAnnotationId = annotation.id
        }
    }

    if (showScanCamera) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            com.press.pdfeditor.ui.screens.DocumentScanScreen(
                onFinished = { uri ->
                    showScanCamera = false
                    openScan(uri)
                },
                onCancel = { showScanCamera = false }
            )
        }
    }

    if (scanTipVisible) {
        AlertDialog(
            onDismissRequest = { scanTipVisible = false },
            title = { Text("Quick scan tips") },
            text = {
                Text(
                    "• Put the page on a flat, well-lit surface.\n" +
                        "• If the scanner takes the photo too early, tap Manual, hold steady for a second, then press the shutter.\n" +
                        "• After each shot you can Retake it.\n\n" +
                        "Blurry pages are detected automatically and you'll be offered a rescan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scanTipVisible = false
                    context.getSharedPreferences("scanner", Context.MODE_PRIVATE).edit().putBoolean("tip_seen", true).apply()
                    startScan()
                }) { Text("Start scanning") }
            },
            dismissButton = { TextButton(onClick = { scanTipVisible = false }) { Text("Cancel") } }
        )
    }

    pendingScan?.let { (pdfUri, pages) ->
        val which = if (pages.size == 1) "Page ${pages[0]} looks" else "Pages ${pages.joinToString(", ")} look"
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Scan may be blurry") },
            text = { Text("$which blurry, which can make the text hard to read. Rescan for a clearer result?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingScan = null
                    startScan()
                }) { Text("Rescan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingScan = null
                    openScan(pdfUri)
                }) { Text("Keep anyway") }
            }
        )
    }

    if (scanChecking) {
        AlertDialog(
            onDismissRequest = { },
            confirmButton = { },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Checking scan quality…")
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        if (uiState.pageCount == 0) {
            viewModel.loadSamplePdf(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = uiState.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        if (uiState.pageCount > 0) {
                            Text(
                                text = "Page ${uiState.currentPage + 1} of ${uiState.pageCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        pendingSignaturePage = uiState.currentPage
                        pendingSignatureSpot = null
                        showSignaturePicker = true
                    }) {
                        Icon(Icons.Default.Gesture, contentDescription = "Signatures")
                    }
                    Box {
                        IconButton(onClick = { showOpenMenu = true }) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Open or scan")
                        }
                        DropdownMenu(expanded = showOpenMenu, onDismissRequest = { showOpenMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Open PDF file") },
                                leadingIcon = { Icon(Icons.Default.FolderOpen, contentDescription = null) },
                                onClick = {
                                    showOpenMenu = false
                                    openDocumentLauncher.launch(arrayOf("application/pdf"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Scan document") },
                                leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                onClick = {
                                    showOpenMenu = false
                                    showScanCamera = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Quick scan (auto-detect edges)") },
                                leadingIcon = { Icon(Icons.Default.DocumentScanner, contentDescription = null) },
                                onClick = {
                                    showOpenMenu = false
                                    val prefs = context.getSharedPreferences("scanner", Context.MODE_PRIVATE)
                                    if (prefs.getBoolean("tip_seen", false)) startScan() else scanTipVisible = true
                                }
                            )
                        }
                    }
                    IconButton(onClick = {
                        val defaultName = "Annotated_${uiState.fileName}"
                        saveDocumentLauncher.launch(defaultName)
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Save PDF")
                    }
                    IconButton(onClick = { viewModel.undoLastAnnotation() }) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Clear annotations on this page") },
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    unselectAllTextboxes()
                                    viewModel.clearCurrentPageAnnotations()
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .imePadding()
            ) {
                if (uiState.activeTool == ToolType.EDIT_TEXT) {
                    val selectedRun = uiState.textRuns.values.flatten().find { it.id == uiState.selectedTextRunId }
                    var editText by remember(selectedRun?.id) { mutableStateOf(selectedRun?.text ?: "") }
                    val applyEdit = {
                        if (selectedRun != null && selectedRun.editable && editText != selectedRun.text && !uiState.isApplyingEdit) {
                            viewModel.commitTextEdit(context, selectedRun, editText) { ok, msg ->
                                snackbarMessage = if (ok) msg ?: "Text updated" else "Edit failed: $msg"
                            }
                        }
                    }
                    if (selectedRun == null) {
                        Text(
                            text = if (uiState.textRuns[uiState.currentPage]?.isEmpty() == true)
                                "No editable text on this page. Scanned pages are images, so Edit Text can't change them yet. " +
                                    "Use Text or Boxes to add writing."
                            else "Tap highlighted text on the page to edit it",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            val fontInfo = buildString {
                                append("${selectedRun.fontSize.toInt()}pt")
                                selectedRun.fontName?.substringAfter('+')?.let { append(" · $it") }
                            }
                            Text(
                                text = if (selectedRun.editable) "Editing page ${selectedRun.pageIndex + 1} · $fontInfo"
                                else "This text can't be edited (it's drawn inside a form or pattern)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = editText,
                                    onValueChange = { editText = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    enabled = selectedRun.editable && !uiState.isApplyingEdit,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { applyEdit() })
                                )
                                if (uiState.isApplyingEdit) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                } else {
                                    IconButton(onClick = { viewModel.selectTextRun(null) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                                    }
                                    Button(
                                        enabled = selectedRun.editable && editText != selectedRun.text,
                                        onClick = { applyEdit() }
                                    ) { Text("Apply") }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                } else if (uiState.activeTool == ToolType.FILL_FORM) {
                    val widget = uiState.formWidgets?.values?.flatten()?.find { it.id == uiState.selectedFormWidgetId }
                    var formText by remember(widget?.id, widget?.value) { mutableStateOf(widget?.value ?: "") }
                    val reportForm: (Boolean, String?) -> Unit = { ok, msg ->
                        if (!ok) snackbarMessage = "Couldn't update field: $msg"
                    }
                    val isText = widget != null && widget.type == FormFieldType.TEXT && !widget.readOnly
                    // Applies pending text (if any), then moves to the neighbouring field. The target is
                    // resolved first because the field list is reloaded after every edit.
                    val goTo = { delta: Int ->
                        val target = viewModel.adjacentFormWidget(widget?.id, delta)
                        if (isText && widget != null && formText != widget.value) {
                            viewModel.applyFormEdit(context, FormEdit.SetText(widget.fieldName, formText)) { ok, msg ->
                                reportForm(ok, msg)
                                if (ok) viewModel.selectFormWidget(target?.id)
                            }
                        } else {
                            viewModel.selectFormWidget(target?.id)
                        }
                    }
                    val fieldCount = uiState.formWidgets?.values?.sumOf { it.size } ?: 0
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            text = when {
                                widget == null -> if (uiState.formWidgets == null) "Loading form…" else "Tap a field to fill it · $fieldCount fields"
                                else -> {
                                    // One field drawn in several places shares a single value by PDF design.
                                    val places = uiState.formWidgets?.values?.sumOf { list ->
                                        list.count { it.fieldName == widget.fieldName }
                                    } ?: 1
                                    widget.fieldName.substringAfterLast('.') +
                                        (if (widget.required) " *" else "") +
                                        (if (places > 1 && widget.type != FormFieldType.RADIO) " · same field appears $places times, they share one value" else "")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isText && widget != null) {
                                OutlinedTextField(
                                    value = formText,
                                    onValueChange = { v -> formText = if (widget.maxLength > 0) v.take(widget.maxLength) else v },
                                    modifier = Modifier.weight(1f),
                                    singleLine = !widget.multiline,
                                    maxLines = if (widget.multiline) 4 else 1,
                                    enabled = !uiState.isApplyingEdit,
                                    visualTransformation = if (widget.password) PasswordVisualTransformation() else VisualTransformation.None,
                                    keyboardOptions = KeyboardOptions(imeAction = if (widget.multiline) ImeAction.Default else ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { goTo(1) })
                                )
                            } else {
                                Text(
                                    text = when (widget?.type) {
                                        FormFieldType.CHECKBOX, FormFieldType.RADIO -> "Tap the box on the page to toggle it"
                                        FormFieldType.CHOICE -> "Tap the field on the page to choose an option"
                                        FormFieldType.SIGNATURE -> "Tap the field on the page to sign"
                                        else -> if (widget?.readOnly == true) "This field is read-only" else ""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (uiState.isApplyingEdit) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                IconButton(onClick = { goTo(-1) }, enabled = fieldCount > 0) {
                                    Icon(Icons.Default.ArrowBack, contentDescription = "Previous field")
                                }
                                IconButton(onClick = { goTo(1) }, enabled = fieldCount > 0) {
                                    Icon(Icons.Default.ArrowForward, contentDescription = "Next field")
                                }
                                if (isText && widget != null) {
                                    Button(
                                        enabled = formText != widget.value,
                                        onClick = {
                                            viewModel.applyFormEdit(context, FormEdit.SetText(widget.fieldName, formText), reportForm)
                                        }
                                    ) { Text("Apply") }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                } else if (uiState.activeTool != ToolType.VIEW) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val colors = listOf(Color.Black, Color.Red, Color.Blue, Color.Green, Color.Yellow, Color.Magenta)
                            for (c in colors) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .then(
                                            if (uiState.currentColor == c) {
                                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else Modifier
                                        )
                                        .clickable { viewModel.setColor(c) }
                                )
                            }
                        }

                        if (uiState.activeTool == ToolType.PEN || uiState.activeTool == ToolType.HIGHLIGHTER) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${uiState.strokeWidth.toInt()}px",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = uiState.strokeWidth,
                                    onValueChange = { viewModel.setStrokeWidth(it) },
                                    valueRange = 2f..24f,
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        } else if (uiState.activeTool == ToolType.TEXT) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${uiState.currentFontSize.toInt()}pt",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = uiState.currentFontSize,
                                    onValueChange = { newSize ->
                                        viewModel.setFontSize(newSize)
                                        selectedAnnotationId?.let { selId ->
                                            viewModel.updateTextFontSize(uiState.currentPage, selId, newSize)
                                        }
                                    },
                                    valueRange = 10f..40f,
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                ToolStrip(
                    activeTool = uiState.activeTool,
                    onSelect = { tool ->
                        viewModel.setTool(tool)
                        unselectAllTextboxes()
                    },
                    onOpenPages = {
                        unselectAllTextboxes()
                        showPageManager = true
                    },
                    pagesEnabled = uiState.pageCount > 0,
                    hasForm = uiState.hasForm
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    unselectAllTextboxes()
                },
            contentAlignment = Alignment.Center
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator()
            } else if (uiState.pageCount == 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No PDF loaded")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { openDocumentLauncher.launch(arrayOf("application/pdf")) }) {
                        Text("Open PDF File")
                    }
                }
            } else {
                val listState = rememberLazyListState()

                // Keep the selected text visible (e.g. above the keyboard) while it is being edited.
                LaunchedEffect(uiState.selectedTextRunId, uiState.selectedFormWidgetId, listState.layoutInfo.viewportSize.height) {
                    val run = uiState.textRuns.values.flatten().find { it.id == uiState.selectedTextRunId }
                    val widget = uiState.formWidgets?.values?.flatten()?.find { it.id == uiState.selectedFormWidgetId }
                    val (pageIdx, top, height) = when {
                        run != null -> Triple(run.pageIndex, run.y, run.height)
                        widget != null -> Triple(widget.pageIndex, widget.y, widget.height)
                        else -> return@LaunchedEffect
                    }
                    val item = listState.layoutInfo.visibleItemsInfo.find { it.index == pageIdx }
                    if (item == null) {
                        // Target page isn't on screen (e.g. Next jumped to another page).
                        listState.animateScrollToItem(pageIdx)
                        return@LaunchedEffect
                    }
                    val viewport = listState.layoutInfo.viewportSize.height
                    val runTop = (top * item.size).toInt()
                    val runBottom = ((top + height) * item.size).toInt()
                    val runTopOnScreen = item.offset + runTop
                    val runBottomOnScreen = item.offset + runBottom
                    if (runTopOnScreen < 0 || runBottomOnScreen > viewport) {
                        listState.animateScrollToItem(pageIdx, (runTop - viewport / 3).coerceAtLeast(0))
                    }
                }

                LaunchedEffect(listState) {
                    snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
                        viewModel.setCurrentPage(index)
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.pageCount) { pageIndex ->
                        PdfPageView(
                            pageIndex = pageIndex,
                            viewModel = viewModel,
                            uiState = uiState,
                            selectedAnnotationId = selectedAnnotationId,
                            onSelectAnnotation = { selectedAnnotationId = it },
                            onSpotTapped = { spot, pIdx ->
                                pendingSignatureSpot = spot
                                pendingSignaturePage = pIdx

                                val selId = selectedAnnotationId
                                if (selId != null) {
                                    val allAnns = uiState.annotations.values.flatten()
                                    val selAnn = allAnns.find { it.id == selId }
                                    if (selAnn is Annotation.ImageAnnotation) {
                                        viewModel.removeAnnotation(selAnn.pageIndex, selAnn.id)
                                        val moved = selAnn.copy(
                                            pageIndex = pIdx,
                                            x = spot.x.coerceIn(0f, 1f - selAnn.width),
                                            y = spot.y.coerceIn(0f, 1f - selAnn.height)
                                        )
                                        viewModel.addAnnotation(pIdx, moved)
                                        selectedAnnotationId = moved.id
                                    }
                                }
                            },
                            onAddTextBoxRequested = { offset, pIdx ->
                                val currentAnnotations = uiState.annotations[pIdx] ?: emptyList()
                                for (ann in currentAnnotations) {
                                    if (ann is Annotation.TextAnnotation && ann.text.isEmpty()) {
                                        viewModel.removeAnnotation(pIdx, ann.id)
                                    }
                                }

                                unselectAllTextboxes()

                                val annotation = Annotation.TextAnnotation(
                                    pageIndex = pIdx,
                                    text = "",
                                    x = offset.x,
                                    y = offset.y,
                                    width = 0.34f,
                                    height = 0.08f,
                                    color = uiState.currentColor,
                                    fontSize = uiState.currentFontSize
                                )
                                viewModel.addAnnotation(pIdx, annotation)
                                selectedAnnotationId = annotation.id
                            },
                            onEditTextRequested = { annotation ->
                                editingAnnotationId = annotation.id
                                pendingTextPage = annotation.pageIndex
                                textInput = annotation.text
                                currentLetterSpacing = annotation.letterSpacing
                                currentLineHeight = annotation.lineHeightMultiplier
                                showTextDialog = true
                            },
                            onAddImageBoxRequested = { rect, pIdx ->
                                pendingImageRect = rect
                                pendingImagePage = pIdx
                                imagePickerLauncher.launch("image/*")
                            },
                            onAddBoxTextRequested = onAddBoxTextRequested,
                            onEditBoxTextRequested = onEditBoxTextRequested,
                            onFormWidgetTapped = { w ->
                                viewModel.selectFormWidget(w.id)
                                val report: (Boolean, String?) -> Unit = { ok, msg ->
                                    if (!ok) snackbarMessage = "Couldn't update field: $msg"
                                }
                                when {
                                    w.readOnly -> snackbarMessage = "This field is read-only"
                                    w.type == FormFieldType.CHECKBOX ->
                                        viewModel.applyFormEdit(context, FormEdit.SetChecked(w.fieldName, !w.checked), report)
                                    w.type == FormFieldType.RADIO ->
                                        if (!w.checked && w.onValue != null) {
                                            viewModel.applyFormEdit(context, FormEdit.SelectRadio(w.fieldName, w.onValue), report)
                                        }
                                    w.type == FormFieldType.CHOICE -> choiceDialogWidget = w
                                    w.type == FormFieldType.SIGNATURE -> {
                                        pendingSignaturePage = w.pageIndex
                                        signatureTarget = w
                                        showSignaturePicker = true
                                    }
                                    else -> Unit // text: edited in the bar below
                                }
                            }
                        )
                    }
                }
            }

            val skippedMb = uiState.formScanSkippedMb
            if (skippedMb != null && !uiState.hasForm && !formSkipDismissed && !uiState.isLoading) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
                        Text(
                            text = "Large file ($skippedMb MB)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Form-field detection was skipped to keep the app fast and avoid running out of memory. " +
                                "You can still fill this document with the Text and Boxes tools, or try scanning anyway " +
                                "(it may take a while).",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (formScanning) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("  Scanning…", style = MaterialTheme.typography.bodySmall)
                            } else {
                                TextButton(onClick = { formSkipDismissed = true }) { Text("Dismiss") }
                                TextButton(onClick = {
                                    formScanning = true
                                    viewModel.scanForForm { found, error ->
                                        formScanning = false
                                        snackbarMessage = when {
                                            error != null -> error
                                            found -> "Fillable form found"
                                            else -> "No fillable fields found in this file"
                                        }
                                        if (!found) formSkipDismissed = true
                                    }
                                }) { Text("Scan anyway") }
                            }
                        }
                    }
                }
            }

            if (uiState.hasForm && uiState.activeTool != ToolType.FILL_FORM && !formBannerDismissed && !uiState.isLoading) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Assignment, contentDescription = null)
                        Text(
                            text = "Fillable form detected",
                            modifier = Modifier.padding(horizontal = 12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(onClick = {
                            viewModel.setTool(ToolType.FILL_FORM)
                            unselectAllTextboxes()
                        }) { Text("Fill form") }
                        IconButton(onClick = { formBannerDismissed = true }) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss")
                        }
                    }
                }
            }

            snackbarMessage?.let { msg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { snackbarMessage = null }) {
                            Text("Dismiss")
                        }
                    }
                ) {
                    Text(msg)
                }
            }
        }
    }

    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Edit Text Box") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("Enter text") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Font Size: ${uiState.currentFontSize.toInt()}pt",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = uiState.currentFontSize,
                            onValueChange = { newSize ->
                                viewModel.setFontSize(newSize)
                                editingAnnotationId?.let { editId ->
                                    viewModel.updateTextFontSize(pendingTextPage, editId, newSize)
                                }
                            },
                            valueRange = 10f..40f,
                            modifier = Modifier.width(140.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Spacing: ${String.format("%.1f", currentLetterSpacing)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = currentLetterSpacing,
                            onValueChange = { newSpacing ->
                                currentLetterSpacing = newSpacing
                                editingAnnotationId?.let { editId ->
                                    viewModel.updateTextLetterSpacing(pendingTextPage, editId, newSpacing)
                                }
                            },
                            valueRange = 0f..5f,
                            modifier = Modifier.width(140.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Line Height: ${String.format("%.1f", currentLineHeight)}x",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = currentLineHeight,
                            onValueChange = { newLineHeight ->
                                currentLineHeight = newLineHeight
                                editingAnnotationId?.let { editId ->
                                    viewModel.updateTextLineHeight(pendingTextPage, editId, newLineHeight)
                                }
                            },
                            valueRange = 0.8f..2.5f,
                            modifier = Modifier.width(140.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val editId = editingAnnotationId
                        if (editId != null) {
                            viewModel.updateTextContent(pendingTextPage, editId, textInput)
                            viewModel.updateTextLetterSpacing(pendingTextPage, editId, currentLetterSpacing)
                            viewModel.updateTextLineHeight(pendingTextPage, editId, currentLineHeight)
                        }
                        showTextDialog = false
                        editingAnnotationId = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTextDialog = false
                        editingAnnotationId = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBoxTextDialog) {
        AlertDialog(
            onDismissRequest = { showBoxTextDialog = false },
            title = { Text(if (editingBoxTextId == null) "Create Character Box Input" else "Edit Character Box Input") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = boxTextInput,
                        onValueChange = { newVal ->
                            val count = boxCountInput.toIntOrNull() ?: 6
                            boxTextInput = if (newVal.length > count) newVal.take(count) else newVal
                        },
                        label = { Text("Enter text (max boxes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = boxCountInput,
                        onValueChange = { boxCountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Number of boxes (e.g. 6)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Font Size: ${uiState.currentFontSize.toInt()}pt",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = uiState.currentFontSize,
                            onValueChange = { newSize ->
                                viewModel.setFontSize(newSize)
                            },
                            valueRange = 10f..40f,
                            modifier = Modifier.width(140.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val count = boxCountInput.toIntOrNull()?.coerceIn(1, 30) ?: 6
                        val clampedText = if (boxTextInput.length > count) boxTextInput.take(count) else boxTextInput
                        val editId = editingBoxTextId
                        if (editId == null) {
                            val spot = pendingSignatureSpot ?: Offset(0.2f, 0.2f)
                            val width = (count * 0.03f).coerceIn(0.12f, 0.95f)
                            val annotation = Annotation.BoxTextAnnotation(
                                pageIndex = pendingBoxTextPage,
                                text = clampedText,
                                boxCount = count,
                                x = spot.x.coerceIn(0f, 1f - width),
                                y = spot.y.coerceIn(0f, 1f - 0.04f),
                                width = width,
                                height = 0.04f,
                                color = uiState.currentColor,
                                fontSize = uiState.currentFontSize
                            )
                            viewModel.addAnnotation(pendingBoxTextPage, annotation)
                            selectedAnnotationId = annotation.id
                        } else {
                            viewModel.updateBoxCount(pendingBoxTextPage, editId, count)
                            viewModel.updateBoxTextContent(pendingBoxTextPage, editId, clampedText)
                        }
                        showBoxTextDialog = false
                        editingBoxTextId = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showBoxTextDialog = false
                        editingBoxTextId = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    choiceDialogWidget?.let { w ->
        AlertDialog(
            onDismissRequest = { choiceDialogWidget = null },
            title = { Text(w.fieldName.substringAfterLast('.')) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    w.options.forEachIndexed { i, option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    choiceDialogWidget = null
                                    val export = w.optionValues.getOrElse(i) { option }
                                    viewModel.applyFormEdit(context, FormEdit.SetChoice(w.fieldName, export)) { ok, msg ->
                                        if (!ok) snackbarMessage = "Couldn't update field: $msg"
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = option == w.value, onClick = null)
                            Text(option, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choiceDialogWidget = null }) { Text("Cancel") } }
        )
    }

    if (showPageManager) {
        PageManagerScreen(
            viewModel = viewModel,
            uiState = uiState,
            onDismiss = { showPageManager = false }
        )
    }

    if (showSignaturePicker) {
        SignaturePickerDialog(
            uiState = uiState,
            onDismiss = {
                showSignaturePicker = false
                signatureTarget = null
            },
            onCreateNew = {
                showSignaturePicker = false
                showSignaturePad = true
            },
            onSelectSignature = { uriString ->
                placeSignature(uriString)
                showSignaturePicker = false
            },
            onDeleteSignature = { uriString ->
                viewModel.deleteSignature(context, uriString)
            }
        )
    }

    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = {
                showSignaturePad = false
                signatureTarget = null
            },
            onSave = { bitmap ->
                viewModel.saveSignature(context, bitmap) { uriString ->
                    placeSignature(uriString)
                    showSignaturePad = false
                }
            }
        )
    }
}

private data class ToolEntry(val tool: ToolType, val icon: ImageVector, val label: String)

private val toolEntries = listOf(
    ToolEntry(ToolType.VIEW, Icons.Default.PanTool, "View"),
    ToolEntry(ToolType.EDIT_TEXT, Icons.Default.EditNote, "Edit Text"),
    ToolEntry(ToolType.FILL_FORM, Icons.Default.Assignment, "Form"),
    ToolEntry(ToolType.PEN, Icons.Default.Edit, "Pen"),
    ToolEntry(ToolType.HIGHLIGHTER, Icons.Default.Highlight, "Highlight"),
    ToolEntry(ToolType.TEXT, Icons.Default.TextFields, "Text"),
    ToolEntry(ToolType.BOX_TEXT, Icons.Default.BorderAll, "Boxes"),
    ToolEntry(ToolType.IMAGE, Icons.Default.Image, "Image"),
    ToolEntry(ToolType.ERASER, Icons.Default.Clear, "Erase")
)

/** Horizontally scrollable tool picker; fits any number of tools without crowding. */
@Composable
private fun ToolStrip(
    activeTool: ToolType,
    onSelect: (ToolType) -> Unit,
    onOpenPages: () -> Unit,
    pagesEnabled: Boolean,
    hasForm: Boolean
) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .horizontalScroll(scroll)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (entry in toolEntries.filter { it.tool != ToolType.FILL_FORM || hasForm }) {
            val selected = entry.tool == activeTool
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .clickable { onSelect(entry.tool) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = entry.label,
                    tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Not a drawing tool: opens the page manager.
        Column(
            modifier = Modifier
                .width(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(enabled = pagesEnabled, onClick = onOpenPages)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (pagesEnabled) 1f else 0.38f)
            Icon(Icons.Default.GridView, contentDescription = "Pages", tint = tint)
            Text("Pages", style = MaterialTheme.typography.labelSmall, maxLines = 1, color = tint)
        }
    }
}

@Composable
fun SignaturePickerDialog(
    uiState: PdfUiState,
    onDismiss: () -> Unit,
    onCreateNew: () -> Unit,
    onSelectSignature: (String) -> Unit,
    onDeleteSignature: (String) -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved Signatures") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateNew,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Gesture, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Draw New Signature")
                }

                if (uiState.savedSignatures.isEmpty()) {
                    Text(
                        text = "No saved signatures yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.savedSignatures.size) { index ->
                            val uriString = uiState.savedSignatures[index]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSignature(uriString) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val bitmap = remember(uriString) {
                                        try {
                                            val uri = Uri.parse(uriString)
                                            val inputStream = context.contentResolver.openInputStream(uri)
                                            val bmp = android.graphics.BitmapFactory.decodeStream(inputStream)
                                            inputStream?.close()
                                            bmp
                                        } catch (_: Exception) {
                                            null
                                        }
                                    }

                                    if (bitmap != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Signature",
                                            modifier = Modifier
                                                .height(50.dp)
                                                .width(120.dp),
                                            contentScale = ContentScale.Fit,
                                            filterQuality = FilterQuality.High
                                        )
                                    } else {
                                        Text("Signature ${index + 1}")
                                    }

                                    IconButton(onClick = { onDeleteSignature(uriString) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit
) {
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw Signature") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { padSize = it }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    val stroke = mutableListOf<Offset>()
                                    filterAndAddPoint(down.position, stroke)
                                    currentStroke = stroke.toList()

                                    do {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (change.pressed) {
                                            val historical = change.historical
                                            for (h in historical) {
                                                filterAndAddPoint(h.position, stroke)
                                            }
                                            filterAndAddPoint(change.position, stroke)
                                            change.consume()
                                            currentStroke = stroke.toList()
                                        }
                                    } while (event.changes.any { it.pressed })

                                    if (stroke.size > 1) {
                                        strokes = strokes + listOf(stroke.toList())
                                    }
                                    currentStroke = emptyList()
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val allStrokes = if (currentStroke.size > 1) strokes + listOf(currentStroke) else strokes
                            for (points in allStrokes) {
                                if (points.isNotEmpty()) {
                                    //val path = createComposeSmoothPath(points)
                                    val path = smoothPath(points)
                                    drawPath(
                                        path = path,
                                        color = Color.Black,
                                        style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = {
                    strokes = emptyList()
                    currentStroke = emptyList()
                }) {
                    Text("Clear Pad")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = strokes.isNotEmpty(),
                onClick = {
                    val width = padSize.width.coerceAtLeast(1)
                    val height = padSize.height.coerceAtLeast(1)
                    val scale = 4f
                    val bitmap = Bitmap.createBitmap(
                        (width * scale).toInt(),
                        (height * scale).toInt(),
                        Bitmap.Config.ARGB_8888
                    )
                    val canvas = android.graphics.Canvas(bitmap)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.BLACK
                        strokeWidth = 6f * scale
                        style = android.graphics.Paint.Style.STROKE
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        strokeJoin = android.graphics.Paint.Join.ROUND
                        isAntiAlias = true
                        isDither = true
                    }
//                    for (points in strokes) {
//                        if (points.isNotEmpty()) {
//                            val path = createAndroidSmoothPath(points, scale)
//                            canvas.drawPath(path, paint)
//                        }
//                    }
//                    onSave(bitmap)

                    onSave(renderSignature(strokes))
                }
            ) {
                Text("Save Signature")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PdfPageView(
    pageIndex: Int,
    viewModel: PdfViewModel,
    uiState: PdfUiState,
    selectedAnnotationId: String?,
    onSelectAnnotation: (String?) -> Unit,
    onSpotTapped: (Offset, Int) -> Unit,
    onAddTextBoxRequested: (Offset, Int) -> Unit,
    onEditTextRequested: (Annotation.TextAnnotation) -> Unit,
    onAddImageBoxRequested: (Rect, Int) -> Unit,
    onAddBoxTextRequested: (Offset, Int) -> Unit,
    onEditBoxTextRequested: (Annotation.BoxTextAnnotation) -> Unit,
    onFormWidgetTapped: (FormWidget) -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    var currentPathPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    var layoutWidth by remember { mutableStateOf(1f) }
    var layoutHeight by remember { mutableStateOf(1f) }

    var scale by remember(pageIndex) { mutableStateOf(1f) }
    var offsetX by remember(pageIndex) { mutableStateOf(0f) }
    var offsetY by remember(pageIndex) { mutableStateOf(0f) }

    // The gesture handler below is only restarted when the tool/zoom changes, so read these via
    // updated state; otherwise a finished stroke would use the color/width from when the tool was picked.
    val latestTool by rememberUpdatedState(uiState.activeTool)
    val latestColor by rememberUpdatedState(uiState.currentColor)
    val latestStrokeWidth by rememberUpdatedState(uiState.strokeWidth)
    val latestLayoutWidth by rememberUpdatedState(layoutWidth)
    val latest_onSpotTapped by rememberUpdatedState(onSpotTapped)
    val latest_onAddTextBoxRequested by rememberUpdatedState(onAddTextBoxRequested)
    val latest_onAddImageBoxRequested by rememberUpdatedState(onAddImageBoxRequested)
    val latest_onAddBoxTextRequested by rememberUpdatedState(onAddBoxTextRequested)
    val latest_onFormWidgetTapped by rememberUpdatedState(onFormWidgetTapped)

    val pageSize = uiState.pageSizes.getOrNull(pageIndex) ?: PdfPageSize(595, 842)
    val aspect = pageSize.width.toFloat() / pageSize.height.toFloat()

    LaunchedEffect(pageIndex, pageSize.width, pageSize.height, uiState.documentVersion) {
        withContext(Dispatchers.IO) {
            bitmap = viewModel.renderPageToBitmap(pageIndex, 1400)
        }
    }

    LaunchedEffect(pageIndex, uiState.activeTool, uiState.documentVersion) {
        if (uiState.activeTool == ToolType.FILL_FORM) viewModel.loadFormWidgets()
        if (uiState.activeTool == ToolType.EDIT_TEXT) viewModel.loadTextRuns(pageIndex)
    }

    val mapScreenToNormalized: (Offset) -> Offset = { screenOffset ->
        val w = layoutWidth.coerceAtLeast(1f)
        val h = layoutHeight.coerceAtLeast(1f)
        val s = scale.coerceAtLeast(1f)
        val cx = w / 2f
        val cy = h / 2f
        val xLocal = ((screenOffset.x - offsetX) - cx) / s + cx
        val yLocal = ((screenOffset.y - offsetY) - cy) / s + cy
        Offset(
            (xLocal / w).coerceIn(0f, 1f),
            (yLocal / h).coerceIn(0f, 1f)
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .shadow(4.dp, RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    layoutWidth = size.width.toFloat().coerceAtLeast(1f)
                    layoutHeight = size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(Unit) {
                    detectTwoFingerZoom { zoomChange, panChange ->
                        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                        scale = newScale
                        if (scale <= 1f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            val maxOffsetX = (layoutWidth * (scale - 1f)) / 2f
                            val maxOffsetY = (layoutHeight * (scale - 1f)) / 2f
                            offsetX = (offsetX + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
                            offsetY = (offsetY + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                        }
                    }
                }
                .pointerInput(uiState.activeTool, scale > 1.05f) {
                    when (uiState.activeTool) {
                        ToolType.PEN, ToolType.HIGHLIGHTER -> {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val norm = mapScreenToNormalized(offset)
                                    currentPathPoints = listOf(norm)
                                },
                                onDrag = { change, _ ->
                                    val norm = mapScreenToNormalized(change.position)
                                    currentPathPoints = currentPathPoints + norm
                                },
                                onDragEnd = {
                                    if (currentPathPoints.isNotEmpty()) {
                                        val annotation = Annotation.PathAnnotation(
                                            pageIndex = pageIndex,
                                            points = currentPathPoints,
                                            color = if (latestTool == ToolType.HIGHLIGHTER) {
                                                latestColor.copy(alpha = 0.4f)
                                            } else {
                                                latestColor
                                            },
                                            strokeWidth = if (latestTool == ToolType.HIGHLIGHTER) {
                                                (latestStrokeWidth * 2.5f) / latestLayoutWidth
                                            } else {
                                                latestStrokeWidth / latestLayoutWidth
                                            },
                                            isHighlighter = latestTool == ToolType.HIGHLIGHTER
                                        )
                                        viewModel.addAnnotation(pageIndex, annotation)
                                        currentPathPoints = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    currentPathPoints = emptyList()
                                }
                            )
                        }
                        ToolType.TEXT -> {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && !up.isConsumed) {
                                    val norm = mapScreenToNormalized(up.position)
                                    latest_onAddTextBoxRequested(norm, pageIndex)
                                }
                            }
                        }
                        ToolType.BOX_TEXT -> {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && !up.isConsumed) {
                                    val norm = mapScreenToNormalized(up.position)
                                    latest_onAddBoxTextRequested(norm, pageIndex)
                                }
                            }
                        }
                        ToolType.VIEW -> {
                            if (scale > 1.05f) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        val maxOffsetX = (layoutWidth * (scale - 1f)) / 2f
                                        val maxOffsetY = (layoutHeight * (scale - 1f)) / 2f
                                        val newOffsetX = (offsetX + dragAmount.x).coerceIn(-maxOffsetX, maxOffsetX)
                                        val newOffsetY = (offsetY + dragAmount.y).coerceIn(-maxOffsetY, maxOffsetY)
                                        if (newOffsetX != offsetX || newOffsetY != offsetY) {
                                            change.consume()
                                            offsetX = newOffsetX
                                            offsetY = newOffsetY
                                        }
                                    }
                                )
                            } else {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    val up = waitForUpOrCancellation()
                                    if (up != null && !up.isConsumed) {
                                        val norm = mapScreenToNormalized(up.position)
                                        latest_onSpotTapped(norm, pageIndex)
                                    }
                                }
                            }
                        }
                        ToolType.IMAGE -> {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    dragStartOffset = offset
                                    dragCurrentOffset = offset
                                },
                                onDrag = { change, _ ->
                                    dragCurrentOffset = change.position
                                },
                                onDragEnd = {
                                    val start = dragStartOffset
                                    val current = dragCurrentOffset
                                    dragStartOffset = null
                                    dragCurrentOffset = null

                                    if (start != null && current != null) {
                                        val startNorm = mapScreenToNormalized(start)
                                        val currNorm = mapScreenToNormalized(current)
                                        val x = min(startNorm.x, currNorm.x)
                                        val y = min(startNorm.y, currNorm.y)
                                        val width = max(0.08f, abs(currNorm.x - startNorm.x))
                                        val height = max(0.06f, abs(currNorm.y - startNorm.y))
                                        val rect = Rect(x, y, x + width, y + height)
                                        latest_onAddImageBoxRequested(rect, pageIndex)
                                    }
                                },
                                onDragCancel = {
                                    dragStartOffset = null
                                    dragCurrentOffset = null
                                }
                            )
                        }
                        ToolType.FILL_FORM -> {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && !up.isConsumed) {
                                    val norm = mapScreenToNormalized(up.position)
                                    val w = viewModel.findFormWidgetAt(pageIndex, norm.x, norm.y)
                                    if (w != null) latest_onFormWidgetTapped(w) else viewModel.selectFormWidget(null)
                                }
                            }
                        }
                        ToolType.EDIT_TEXT -> {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && !up.isConsumed) {
                                    val norm = mapScreenToNormalized(up.position)
                                    viewModel.selectTextRun(viewModel.findTextRunAt(pageIndex, norm.x, norm.y)?.id)
                                }
                            }
                        }
                        ToolType.ERASER -> {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && !up.isConsumed) {
                                    val norm = mapScreenToNormalized(up.position)
                                    viewModel.eraseAt(pageIndex, norm.x, norm.y)
                                }
                            }
                        }
                    }
                }
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
        ) {
            val imgBitmap = bitmap ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            androidx.compose.foundation.Image(
                bitmap = imgBitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                if (uiState.activeTool == ToolType.FILL_FORM) {
                    for (w in uiState.formWidgets?.get(pageIndex).orEmpty()) {
                        val topLeft = Offset(w.x * size.width, w.y * size.height)
                        val boxSize = androidx.compose.ui.geometry.Size(w.width * size.width, w.height * size.height)
                        val base = when {
                            w.readOnly -> Color(0xFF9E9E9E)
                            w.type == FormFieldType.SIGNATURE -> Color(0xFFFF9800)
                            w.required -> Color(0xFFE53935)
                            else -> Color(0xFF2196F3)
                        }
                        val selected = w.id == uiState.selectedFormWidgetId
                        drawRect(base.copy(alpha = if (selected) 0.30f else 0.12f), topLeft, boxSize)
                        drawRect(base, topLeft, boxSize, style = Stroke(width = (if (selected) 2.5.dp else 1.dp).toPx()))
                    }
                }
                if (uiState.activeTool == ToolType.EDIT_TEXT) {
                    for (run in uiState.textRuns[pageIndex].orEmpty()) {
                        val topLeft = Offset(run.x * size.width, run.y * size.height)
                        val runSize = androidx.compose.ui.geometry.Size(run.width * size.width, run.height * size.height)
                        if (run.id == uiState.selectedTextRunId) {
                            drawRect(Color(0x552196F3), topLeft, runSize)
                            drawRect(Color(0xFF2196F3), topLeft, runSize, style = Stroke(width = 2.dp.toPx()))
                        } else {
                            drawRect(Color(0x66FFB300), topLeft, runSize, style = Stroke(width = 1.dp.toPx()))
                        }
                    }
                }
                val annotations = uiState.annotations[pageIndex] ?: emptyList()
                for (ann in annotations) {
                    if (ann is Annotation.PathAnnotation) {
                        val pts = ann.points
                        if (pts.isNotEmpty()) {
                            val screenPts = pts.map { Offset(it.x * size.width, it.y * size.height) }
                            val path = smoothPath(screenPts)
                            drawPath(
                                path = path,
                                color = ann.color,
                                style = Stroke(
                                    width = ann.strokeWidth * size.width,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                if (currentPathPoints.isNotEmpty()) {
                    val screenCurrentPts = currentPathPoints.map { Offset(it.x * size.width, it.y * size.height) }
                    val activePath = smoothPath(screenCurrentPts)
                    drawPath(
                        path = activePath,
                        color = if (uiState.activeTool == ToolType.HIGHLIGHTER) {
                            uiState.currentColor.copy(alpha = 0.4f)
                        } else {
                            uiState.currentColor
                        },
                        style = Stroke(
                            width = if (uiState.activeTool == ToolType.HIGHLIGHTER) {
                                uiState.strokeWidth * 2.5f
                            } else {
                                uiState.strokeWidth
                            },
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                val start = dragStartOffset
                val current = dragCurrentOffset
                if (start != null && current != null && uiState.activeTool == ToolType.IMAGE) {
                    val x = min(start.x, current.x)
                    val y = min(start.y, current.y)
                    val w = max(60f, abs(current.x - start.x))
                    val h = max(40f, abs(current.y - start.y))
                    drawRect(
                        color = Color.Blue.copy(alpha = 0.3f),
                        topLeft = Offset(x, y),
                        size = Size(w, h)
                    )
                    drawRect(
                        color = Color.Blue,
                        topLeft = Offset(x, y),
                        size = Size(w, h),
                        style = Stroke(width = 3f)
                    )
                }
            }

            val annotations = uiState.annotations[pageIndex] ?: emptyList()
            val pagePointsWidth = pageSize.width.toFloat().coerceAtLeast(1f)
            for (ann in annotations) {
                if (ann is Annotation.TextAnnotation) {
                    val isSelected = ann.id == selectedAnnotationId
                    val isEmpty = ann.text.isEmpty()
                    val targetPixels = ann.fontSize * (layoutWidth / pagePointsWidth)
                    val fontSp = with(density) { targetPixels.toSp() }
                    val lineCount = max(1, ann.text.split("\n").size + (ann.text.length / 25))
                    val computedMinHeight = (lineCount * ann.fontSize * 1.2f * ann.lineHeightMultiplier * (layoutWidth / pagePointsWidth) * density.density + 16f).coerceAtLeast(35f)

                    ResizableAnnotationBox(
                        annotationId = ann.id,
                        x = ann.x,
                        y = ann.y,
                        width = ann.width,
                        height = ann.height,
                        layoutWidth = layoutWidth,
                        layoutHeight = layoutHeight,
                        scale = scale,
                        isSelected = isEmpty || isSelected,
                        canDrag = uiState.activeTool != ToolType.VIEW,
                        selectionBackground = Color(0xFFFFF9C4).copy(alpha = 0.5f),
                        minWidth = 10f,
                        minHeight = computedMinHeight,
                        onSelect = { onSelectAnnotation(ann.id) },
                        onClick = { if (isEmpty || isSelected) onEditTextRequested(ann) },
                        onPositionChangeEnd = { x, y -> viewModel.updateAnnotationPosition(pageIndex, ann.id, x, y) },
                        onSizeChangeEnd = { w, h -> viewModel.updateAnnotationSize(pageIndex, ann.id, w, h) },
                        onDelete = { viewModel.removeAnnotation(pageIndex, ann.id) }
                    ) {
                        Text(
                            text = if (isEmpty) "Type here..." else ann.text,
                            color = if (isEmpty) Color.Gray else ann.color,
                            fontSize = fontSp,
                            letterSpacing = (ann.letterSpacing / 10f).em,
                            lineHeight = fontSp * (1.2f * ann.lineHeightMultiplier),
                            style = TextStyle(
                                fontFamily = FontFamily.Default,
                                fontWeight = FontWeight.Normal,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Top,
                                    trim = LineHeightStyle.Trim.None
                                ),
                                lineBreak = LineBreak.Simple,
                                hyphens = Hyphens.None
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isEmpty || isSelected) {
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer(clip = false)
                            ) {
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                drawLine(
                                    color = Color.Blue,
                                    start = Offset(0f, -150f),
                                    end = Offset(0f, size.height + 150f),
                                    strokeWidth = 2f,
                                    pathEffect = dashEffect
                                )
                                drawLine(
                                    color = Color.Blue,
                                    start = Offset(size.width, -150f),
                                    end = Offset(size.width, size.height + 150f),
                                    strokeWidth = 2f,
                                    pathEffect = dashEffect
                                )
                            }
                        }
                    }
                } else if (ann is Annotation.ImageAnnotation) {
                    val isSelected = ann.id == selectedAnnotationId
                    val stampBitmap = remember(ann.uriString) {
                        try {
                            val uri = Uri.parse(ann.uriString)
                            val inputStream = context.contentResolver.openInputStream(uri)
                            val bmp = android.graphics.BitmapFactory.decodeStream(inputStream)
                            inputStream?.close()
                            bmp
                        } catch (_: Exception) {
                            null
                        }
                    }

                    val bitmapRatio = if (stampBitmap != null && stampBitmap.height > 0) {
                        stampBitmap.width.toFloat() / stampBitmap.height.toFloat()
                    } else 1f

                    ResizableAnnotationBox(
                        annotationId = ann.id,
                        x = ann.x,
                        y = ann.y,
                        width = ann.width,
                        height = ann.height,
                        layoutWidth = layoutWidth,
                        layoutHeight = layoutHeight,
                        scale = scale,
                        isSelected = isSelected,
                        canDrag = uiState.activeTool != ToolType.VIEW,
                        lockAspectRatio = true,
                        aspectRatio = bitmapRatio,
                        minWidth = 30f,
                        minHeight = 20f,
                        onSelect = { onSelectAnnotation(ann.id) },
                        onPositionChangeEnd = { x, y -> viewModel.updateAnnotationPosition(pageIndex, ann.id, x, y) },
                        onSizeChangeEnd = { w, h -> viewModel.updateAnnotationSize(pageIndex, ann.id, w, h) },
                        onDelete = { viewModel.removeAnnotation(pageIndex, ann.id) }
                    ) {
                        if (stampBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = stampBitmap.asImageBitmap(),
                                contentDescription = "Signature or Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds,
                                filterQuality = FilterQuality.High
                            )
                        }
                    }
                } else if (ann is Annotation.BoxTextAnnotation) {
                    val isSelected = ann.id == selectedAnnotationId
                    val count = ann.boxCount.coerceAtLeast(1)
                    val targetPixels = ann.fontSize * (layoutWidth / pagePointsWidth)
                    val fontSp = with(density) { targetPixels.toSp() }

                    ResizableAnnotationBox(
                        annotationId = ann.id,
                        x = ann.x,
                        y = ann.y,
                        width = ann.width,
                        height = ann.height,
                        layoutWidth = layoutWidth,
                        layoutHeight = layoutHeight,
                        scale = scale,
                        isSelected = isSelected,
                        canDrag = uiState.activeTool != ToolType.VIEW,
                        minWidth = (count * 10f).coerceAtLeast(30f),
                        minHeight = 14f,
                        onSelect = { onSelectAnnotation(ann.id) },
                        onClick = { onEditBoxTextRequested(ann) },
                        onPositionChangeEnd = { x, y -> viewModel.updateAnnotationPosition(pageIndex, ann.id, x, y) },
                        onSizeChangeEnd = { w, h -> viewModel.updateAnnotationSize(pageIndex, ann.id, w, h) },
                        onDelete = { viewModel.removeAnnotation(pageIndex, ann.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (c in 0 until count) {
                                val char = ann.text.getOrNull(c)?.toString() ?: ""
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(1.dp, ann.color)
                                            } else Modifier
                                        )
                                        .background(Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = char,
                                        color = ann.color,
                                        fontSize = fontSp,
                                        maxLines = 1,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
            ) {
                Text(
                    text = "${pageIndex + 1}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun getFileName(context: android.content.Context, uri: Uri): String? {
    var name: String? = null
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    cursor?.use {
        if (it.moveToFirst()) {
            val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1) {
                name = it.getString(nameIndex)
            }
        }
    }
    return name
}

private fun filterAndAddPoint1(
    rawPoint: Offset,
    currentList: MutableList<Offset>,
    minDistSq: Float = 0.5f
) {
    if (currentList.isEmpty()) {
        currentList.add(rawPoint)
        return
    }

    val last = currentList.last()
    val dx = rawPoint.x - last.x
    val dy = rawPoint.y - last.y

    if (dx * dx + dy * dy < minDistSq) return

    currentList.add(rawPoint)
}

private fun createComposeSmoothPath(
    points: List<Offset>,
    scaleX: Float = 1f,
    scaleY: Float = 1f
): Path {
    val path = Path()
    if (points.isEmpty()) return path

    path.moveTo(points[0].x * scaleX, points[0].y * scaleY)
    if (points.size == 1) return path
    if (points.size == 2) {
        path.lineTo(points[1].x * scaleX, points[1].y * scaleY)
        return path
    }

    val p0 = Offset(2 * points[0].x - points[1].x, 2 * points[0].y - points[1].y)
    val pn = Offset(2 * points.last().x - points[points.size - 2].x, 2 * points.last().y - points[points.size - 2].y)
    val pts = ArrayList<Offset>(points.size + 2).apply {
        add(p0)
        addAll(points)
        add(pn)
    }

    val eps = 1e-4f
    for (i in 1 until pts.size - 2) {
        val pPrev = pts[i - 1]
        val pCurr = pts[i]
        val pNext = pts[i + 1]
        val pNext2 = pts[i + 2]

        val d1 = sqrt(hypot(pCurr.x - pPrev.x, pCurr.y - pPrev.y)).coerceAtLeast(eps)
        val d2 = sqrt(hypot(pNext.x - pCurr.x, pNext.y - pCurr.y)).coerceAtLeast(eps)
        val d3 = sqrt(hypot(pNext2.x - pNext.x, pNext2.y - pNext.y)).coerceAtLeast(eps)

        val t0 = 0f
        val t1 = t0 + d1
        val t2 = t1 + d2
        val t3 = t2 + d3

        val dt01 = (t1 - t0).coerceAtLeast(eps)
        val dt12 = (t2 - t1).coerceAtLeast(eps)
        val dt23 = (t3 - t2).coerceAtLeast(eps)
        val dt02 = (t2 - t0).coerceAtLeast(eps)
        val dt13 = (t3 - t1).coerceAtLeast(eps)

        val c1x = (2f * pCurr.x + pNext.x) / 3f + (dt12 / 3f) * ((pCurr.x - pPrev.x) / dt01 - (pNext.x - pPrev.x) / dt02)
        val c1y = (2f * pCurr.y + pNext.y) / 3f + (dt12 / 3f) * ((pCurr.y - pPrev.y) / dt01 - (pNext.y - pPrev.y) / dt02)

        val c2x = (2f * pNext.x + pCurr.x) / 3f - (dt12 / 3f) * ((pNext2.x - pNext.x) / dt23 - (pNext2.x - pCurr.x) / dt13)
        val c2y = (2f * pNext.y + pCurr.y) / 3f - (dt12 / 3f) * ((pNext2.y - pNext.y) / dt23 - (pNext2.y - pCurr.y) / dt13)

        path.cubicTo(
            c1x * scaleX, c1y * scaleY,
            c2x * scaleX, c2y * scaleY,
            pNext.x * scaleX, pNext.y * scaleY
        )
    }

    return path
}

private fun createAndroidSmoothPath(
    points: List<Offset>,
    scale: Float
): android.graphics.Path {
    val path = android.graphics.Path()
    if (points.isEmpty()) return path

    path.moveTo(points[0].x * scale, points[0].y * scale)
    if (points.size == 1) return path
    if (points.size == 2) {
        path.lineTo(points[1].x * scale, points[1].y * scale)
        return path
    }

    val p0 = Offset(2 * points[0].x - points[1].x, 2 * points[0].y - points[1].y)
    val pn = Offset(2 * points.last().x - points[points.size - 2].x, 2 * points.last().y - points[points.size - 2].y)
    val pts = ArrayList<Offset>(points.size + 2).apply {
        add(p0)
        addAll(points)
        add(pn)
    }

    val eps = 1e-4f
    for (i in 1 until pts.size - 2) {
        val pPrev = pts[i - 1]
        val pCurr = pts[i]
        val pNext = pts[i + 1]
        val pNext2 = pts[i + 2]

        val d1 = sqrt(hypot(pCurr.x - pPrev.x, pCurr.y - pPrev.y)).coerceAtLeast(eps)
        val d2 = sqrt(hypot(pNext.x - pCurr.x, pNext.y - pCurr.y)).coerceAtLeast(eps)
        val d3 = sqrt(hypot(pNext2.x - pNext.x, pNext2.y - pNext.y)).coerceAtLeast(eps)

        val t0 = 0f
        val t1 = t0 + d1
        val t2 = t1 + d2
        val t3 = t2 + d3

        val dt01 = (t1 - t0).coerceAtLeast(eps)
        val dt12 = (t2 - t1).coerceAtLeast(eps)
        val dt23 = (t3 - t2).coerceAtLeast(eps)
        val dt02 = (t2 - t0).coerceAtLeast(eps)
        val dt13 = (t3 - t1).coerceAtLeast(eps)

        val c1x = (2f * pCurr.x + pNext.x) / 3f + (dt12 / 3f) * ((pCurr.x - pPrev.x) / dt01 - (pNext.x - pPrev.x) / dt02)
        val c1y = (2f * pCurr.y + pNext.y) / 3f + (dt12 / 3f) * ((pCurr.y - pPrev.y) / dt01 - (pNext.y - pPrev.y) / dt02)

        val c2x = (2f * pNext.x + pCurr.x) / 3f - (dt12 / 3f) * ((pNext2.x - pNext.x) / dt23 - (pNext2.x - pCurr.x) / dt13)
        val c2y = (2f * pNext.y + pCurr.y) / 3f - (dt12 / 3f) * ((pNext2.y - pNext.y) / dt23 - (pNext2.y - pCurr.y) / dt13)

        path.cubicTo(
            c1x * scale, c1y * scale,
            c2x * scale, c2y * scale,
            pNext.x * scale, pNext.y * scale
        )
    }

    return path
}


fun renderSignature(strokes: List<List<Offset>>, strokeWidth: Float = 8f, scale: Float = 4f): Bitmap {
    val pad = strokeWidth * 2
    val all = strokes.flatten()
    val minX = all.minOf { it.x } - pad; val minY = all.minOf { it.y } - pad
    val maxX = all.maxOf { it.x } + pad; val maxY = all.maxOf { it.y } + pad
    val w = ((maxX - minX) * scale).toInt().coerceAtLeast(1)
    val h = ((maxY - minY) * scale).toInt().coerceAtLeast(1)

    val image = ImageBitmap(w, h)
    val canvas = androidx.compose.ui.graphics.Canvas(image)
    val paint = Paint().apply {
        color = Color.Black
        style = PaintingStyle.Stroke
        this.strokeWidth = strokeWidth * scale
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
        isAntiAlias = true
    }
    for (s in strokes) {
        val scaled = s.map { Offset((it.x - minX) * scale, (it.y - minY) * scale) }
        canvas.drawPath(smoothPath(scaled), paint)
    }
    return image.asAndroidBitmap()
}

private fun filterAndAddPoint(raw: Offset, list: MutableList<Offset>, minDist: Float = 3f) {
    val last = list.lastOrNull()
    if (last == null) { list.add(raw); return }
    if ((raw - last).getDistance() < minDist) return
    val a = 0.5f // 0..1, lower = smoother but laggier
    list.add(Offset(last.x + (raw.x - last.x) * a, last.y + (raw.y - last.y) * a))
}

private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    if (points.size < 3) {
        points.drop(1).forEach { path.lineTo(it.x, it.y) }
        return path
    }
    for (i in 1 until points.size - 1) {
        val p = points[i]
        val n = points[i + 1]
        path.quadraticTo(p.x, p.y, (p.x + n.x) / 2f, (p.y + n.y) / 2f)
    }
    points.last().let { path.lineTo(it.x, it.y) }
    return path
}

private suspend fun PointerInputScope.detectTwoFingerZoom(
    onZoomPan: (zoomChange: Float, panChange: Offset) -> Unit
) {
    awaitEachGesture {
        var hasTwoFingers = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.size >= 2) {
                hasTwoFingers = true
                break
            }
        } while (event.changes.any { it.pressed })

        if (!hasTwoFingers) return@awaitEachGesture

        var previousDistance = -1f
        var previousCentroid = Offset.Zero

        do {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size >= 2) {
                val p1 = pressed[0].position
                val p2 = pressed[1].position
                val currentDistance = (p1 - p2).getDistance()
                val currentCentroid = (p1 + p2) / 2f

                if (previousDistance > 0f && currentDistance > 0f) {
                    val zoomChange = currentDistance / previousDistance
                    val panChange = currentCentroid - previousCentroid
                    onZoomPan(zoomChange, panChange)
                    pressed.forEach { it.consume() }
                }

                previousDistance = currentDistance
                previousCentroid = currentCentroid
            } else {
                break
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
fun ResizableAnnotationBox(
    annotationId: String,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    layoutWidth: Float,
    layoutHeight: Float,
    scale: Float = 1f,
    isSelected: Boolean,
    canDrag: Boolean = true,
    lockAspectRatio: Boolean = false,
    aspectRatio: Float = 1f,
    minWidth: Float = 30f,
    minHeight: Float = 20f,
    selectionBackground: Color = Color.Blue.copy(alpha = 0.1f),
    onSelect: () -> Unit,
    onPositionChangeEnd: (x: Float, y: Float) -> Unit,
    onSizeChangeEnd: (width: Float, height: Float) -> Unit,
    onDelete: () -> Unit,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var boxX by remember(annotationId) { mutableStateOf(x * layoutWidth) }
    var boxY by remember(annotationId) { mutableStateOf(y * layoutHeight) }
    var boxWidth by remember(annotationId) { mutableStateOf(max(width * layoutWidth, minWidth)) }
    var boxHeight by remember(annotationId) { mutableStateOf(max(height * layoutHeight, minHeight)) }

    LaunchedEffect(x, y, width, height, layoutWidth) {
        boxX = x * layoutWidth
        boxY = y * layoutHeight
        boxWidth = max(width * layoutWidth, minWidth)
        boxHeight = max(height * layoutHeight, minHeight)
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(boxX.toInt(), boxY.toInt()) }
            .size(
                width = with(LocalDensity.current) { boxWidth.toDp() },
                height = with(LocalDensity.current) { boxHeight.toDp() }
            )
            .then(
                if (isSelected) {
                    Modifier
                        .background(selectionBackground, RoundedCornerShape(4.dp))
                        .border(1.dp, Color.Blue, RoundedCornerShape(4.dp))
                } else Modifier
            )
            .then(
                if (isSelected || canDrag) {
                    Modifier.pointerInput(annotationId, scale) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                boxX += dragAmount.x / scale
                                boxY += dragAmount.y / scale
                                change.consume()
                            },
                            onDragEnd = {
                                onPositionChangeEnd(boxX / layoutWidth, boxY / layoutHeight)
                            }
                        )
                    }
                } else Modifier
            )
            .clickable {
                onSelect()
                onClick?.invoke()
            },
        contentAlignment = Alignment.TopStart
    ) {
        content()

        if (isSelected) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Delete Annotation",
                    tint = Color.DarkGray,
                    modifier = Modifier.size(14.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .background(Color.Blue, RoundedCornerShape(2.dp))
                    .pointerInput(annotationId + "_resize", scale) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                if (lockAspectRatio) {
                                    val newWidth = (boxWidth + dragAmount.x / scale).coerceAtLeast(minWidth)
                                    boxWidth = newWidth
                                    boxHeight = newWidth / aspectRatio.coerceAtLeast(0.01f)
                                } else {
                                    boxWidth = (boxWidth + dragAmount.x / scale).coerceAtLeast(minWidth)
                                    boxHeight = (boxHeight + dragAmount.y / scale).coerceAtLeast(minHeight)
                                }
                                change.consume()
                            },
                            onDragEnd = {
                                onSizeChangeEnd(boxWidth / layoutWidth, boxHeight / layoutHeight)
                            }
                        )
                    }
            )
        }
    }
}