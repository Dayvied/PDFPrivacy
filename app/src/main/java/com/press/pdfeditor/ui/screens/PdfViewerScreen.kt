package com.press.pdfeditor.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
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
    var pendingTextPage by remember { mutableStateOf(0) }
    var editingAnnotationId by remember { mutableStateOf<String?>(null) }
    var selectedAnnotationId by remember { mutableStateOf<String?>(null) }

    var showSignaturePicker by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var pendingSignatureSpot by remember { mutableStateOf<Offset?>(null) }
    var pendingSignaturePage by remember { mutableStateOf(0) }

    var pendingImageRect by remember { mutableStateOf(Rect(0f, 0f, 0.25f, 0.18f)) }
    var pendingImagePage by remember { mutableStateOf(0) }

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

        val calculatedWidth = targetWidth
        val calculatedHeight = (calculatedWidth / bitmapAspect) * pageAspect
        val spot = pendingSignatureSpot ?: Offset(0.55f, 0.78f)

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
                            maxLines = 1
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
                    IconButton(onClick = { showSignaturePicker = true }) {
                        Icon(Icons.Default.Gesture, contentDescription = "Signatures")
                    }
                    IconButton(onClick = { openDocumentLauncher.launch(arrayOf("application/pdf")) }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Open PDF")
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
                    IconButton(onClick = {
                        unselectAllTextboxes()
                        viewModel.clearCurrentPageAnnotations()
                    }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Page")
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
            ) {
                if (uiState.activeTool != ToolType.VIEW) {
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

                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    NavigationBarItem(
                        selected = uiState.activeTool == ToolType.VIEW,
                        onClick = {
                            viewModel.setTool(ToolType.VIEW)
                            unselectAllTextboxes()
                        },
                        icon = { Icon(Icons.Default.PanTool, contentDescription = "View") },
                        label = { Text("View") }
                    )
                    NavigationBarItem(
                        selected = uiState.activeTool == ToolType.PEN,
                        onClick = {
                            viewModel.setTool(ToolType.PEN)
                            unselectAllTextboxes()
                        },
                        icon = { Icon(Icons.Default.Edit, contentDescription = "Pen") },
                        label = { Text("Pen") }
                    )
                    NavigationBarItem(
                        selected = uiState.activeTool == ToolType.HIGHLIGHTER,
                        onClick = {
                            viewModel.setTool(ToolType.HIGHLIGHTER)
                            unselectAllTextboxes()
                        },
                        icon = { Icon(Icons.Default.Highlight, contentDescription = "Highlighter") },
                        label = { Text("Highlight") }
                    )
                    NavigationBarItem(
                        selected = uiState.activeTool == ToolType.TEXT,
                        onClick = {
                            viewModel.setTool(ToolType.TEXT)
                            unselectAllTextboxes()
                        },
                        icon = { Icon(Icons.Default.TextFields, contentDescription = "Text") },
                        label = { Text("Text") }
                    )
                    NavigationBarItem(
                        selected = uiState.activeTool == ToolType.IMAGE,
                        onClick = {
                            viewModel.setTool(ToolType.IMAGE)
                            unselectAllTextboxes()
                        },
                        icon = { Icon(Icons.Default.Image, contentDescription = "Image") },
                        label = { Text("Image") }
                    )
                    NavigationBarItem(
                        selected = uiState.activeTool == ToolType.ERASER,
                        onClick = {
                            viewModel.setTool(ToolType.ERASER)
                            unselectAllTextboxes()
                        },
                        icon = { Icon(Icons.Default.Clear, contentDescription = "Eraser") },
                        label = { Text("Erase") }
                    )
                }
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
                                showTextDialog = true
                            },
                            onAddImageBoxRequested = { rect, pIdx ->
                                pendingImageRect = rect
                                pendingImagePage = pIdx
                                imagePickerLauncher.launch("image/*")
                            }
                        )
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val editId = editingAnnotationId
                        if (editId != null) {
                            viewModel.updateTextContent(pendingTextPage, editId, textInput)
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

    if (showSignaturePicker) {
        SignaturePickerDialog(
            uiState = uiState,
            onDismiss = { showSignaturePicker = false },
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
            onDismiss = { showSignaturePad = false },
            onSave = { bitmap ->
                viewModel.saveSignature(context, bitmap) { uriString ->
                    placeSignature(uriString)
                    showSignaturePad = false
                }
            }
        )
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
    onAddImageBoxRequested: (Rect, Int) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    var currentPathPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    val pageSize = uiState.pageSizes.getOrNull(pageIndex) ?: PdfPageSize(595, 842)
    val aspect = pageSize.width.toFloat() / pageSize.height.toFloat()

    LaunchedEffect(pageIndex, pageSize.width, pageSize.height) {
        withContext(Dispatchers.IO) {
            bitmap = viewModel.renderPageToBitmap(pageIndex, 1400)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .shadow(4.dp, RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        var layoutWidth by remember { mutableStateOf(1f) }
        var layoutHeight by remember { mutableStateOf(1f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    layoutWidth = size.width.toFloat().coerceAtLeast(1f)
                    layoutHeight = size.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(uiState.activeTool, layoutWidth, layoutHeight) {
                    when (uiState.activeTool) {
                        ToolType.PEN, ToolType.HIGHLIGHTER -> {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPathPoints = listOf(
                                        Offset(offset.x / layoutWidth, offset.y / layoutHeight)
                                    )
                                },
                                onDrag = { change, _ ->
                                    currentPathPoints = currentPathPoints + Offset(
                                        change.position.x / layoutWidth,
                                        change.position.y / layoutHeight
                                    )
                                },
                                onDragEnd = {
                                    if (currentPathPoints.isNotEmpty()) {
                                        val annotation = Annotation.PathAnnotation(
                                            pageIndex = pageIndex,
                                            points = currentPathPoints,
                                            color = if (uiState.activeTool == ToolType.HIGHLIGHTER) {
                                                uiState.currentColor.copy(alpha = 0.4f)
                                            } else {
                                                uiState.currentColor
                                            },
                                            strokeWidth = if (uiState.activeTool == ToolType.HIGHLIGHTER) {
                                                (uiState.strokeWidth * 2.5f) / layoutWidth
                                            } else {
                                                uiState.strokeWidth / layoutWidth
                                            },
                                            isHighlighter = uiState.activeTool == ToolType.HIGHLIGHTER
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
                            detectTapGestures(
                                onTap = { offset ->
                                    onAddTextBoxRequested(
                                        Offset(offset.x / layoutWidth, offset.y / layoutHeight),
                                        pageIndex
                                    )
                                }
                            )
                        }
                        ToolType.VIEW -> {
                            detectTapGestures(
                                onTap = { offset ->
                                    onSpotTapped(
                                        Offset(offset.x / layoutWidth, offset.y / layoutHeight),
                                        pageIndex
                                    )
                                }
                            )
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
                                        val x = min(start.x, current.x) / layoutWidth
                                        val y = min(start.y, current.y) / layoutHeight
                                        val width = max(0.08f, abs(current.x - start.x) / layoutWidth)
                                        val height = max(0.06f, abs(current.y - start.y) / layoutHeight)
                                        val rect = Rect(x, y, x + width, y + height)
                                        onAddImageBoxRequested(rect, pageIndex)
                                    }
                                },
                                onDragCancel = {
                                    dragStartOffset = null
                                    dragCurrentOffset = null
                                }
                            )
                        }
                        ToolType.ERASER -> {
                            detectTapGestures(
                                onTap = { offset ->
                                    viewModel.eraseAt(
                                        pageIndex,
                                        offset.x / layoutWidth,
                                        offset.y / layoutHeight
                                    )
                                }
                            )
                        }
                    }
                }
        ) {
            val imgBitmap = bitmap ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            androidx.compose.foundation.Image(
                bitmap = imgBitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val annotations = uiState.annotations[pageIndex] ?: emptyList()
                for (ann in annotations) {
                    if (ann is Annotation.PathAnnotation) {
                        val pts = ann.points
                        if (pts.isNotEmpty()) {
                            //val path = createComposeSmoothPath(pts, size.width, size.height)
                            val path = smoothPath(currentPathPoints)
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
                    //val activePath = createComposeSmoothPath(currentPathPoints, size.width, size.height)
                    val activePath = smoothPath(currentPathPoints)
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
            for (ann in annotations) {
                if (ann is Annotation.TextAnnotation) {
                    var boxX by remember(ann.id) { mutableStateOf(ann.x * layoutWidth) }
                    var boxY by remember(ann.id) { mutableStateOf(ann.y * layoutHeight) }
                    var boxWidth by remember(ann.id) { mutableStateOf(ann.width * layoutWidth) }
                    var boxHeight by remember(ann.id) { mutableStateOf(ann.height * layoutHeight) }

                    LaunchedEffect(ann.x, ann.y, ann.width, ann.height, layoutWidth, layoutHeight) {
                        boxX = ann.x * layoutWidth
                        boxY = ann.y * layoutHeight
                        boxWidth = ann.width * layoutWidth
                        boxHeight = ann.height * layoutHeight
                    }

                    val isSelected = ann.id == selectedAnnotationId
                    val isEmpty = ann.text.isEmpty()
                    val fontSp = with(density) { (ann.fontSize * layoutWidth / 595f).toSp() }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(boxX.toInt(), boxY.toInt()) }
                            .size(
                                width = with(density) { boxWidth.toDp() },
                                height = with(density) { boxHeight.toDp() }
                            )
                            .then(
                                if (isEmpty || isSelected) {
                                    Modifier
                                        .background(Color(0xFFFFF9C4).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                        .border(1.dp, Color.Blue, RoundedCornerShape(4.dp))
                                } else Modifier
                            )
                            .pointerInput(ann.id) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        boxX += dragAmount.x
                                        boxY += dragAmount.y
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        viewModel.updateAnnotationPosition(
                                            pageIndex,
                                            ann.id,
                                            boxX / layoutWidth,
                                            boxY / layoutHeight
                                        )
                                    }
                                )
                            }
                            .clickable {
                                onSelectAnnotation(ann.id)
                                if (isEmpty || isSelected) {
                                    onEditTextRequested(ann)
                                }
                            },
                        contentAlignment = Alignment.TopStart
                    ) {
                        Text(
                            text = if (isEmpty) "Type here..." else ann.text,
                            color = if (isEmpty) Color.Gray else ann.color,
                            fontSize = fontSp,
                            maxLines = 5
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

                            IconButton(
                                onClick = { viewModel.removeAnnotation(pageIndex, ann.id) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete Text Box",
                                    tint = Color.DarkGray,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .background(Color.Blue, RoundedCornerShape(2.dp))
                                    .pointerInput(ann.id + "_resize") {
                                        detectDragGestures(
                                            onDrag = { change, dragAmount ->
                                                boxWidth = (boxWidth + dragAmount.x).coerceAtLeast(30f)
                                                boxHeight = (boxHeight + dragAmount.y).coerceAtLeast(20f)
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                viewModel.updateAnnotationSize(
                                                    pageIndex,
                                                    ann.id,
                                                    boxWidth / layoutWidth,
                                                    boxHeight / layoutHeight
                                                )
                                            }
                                        )
                                    }
                            )
                        }
                    }
                } else if (ann is Annotation.ImageAnnotation) {
                    val isSelected = ann.id == selectedAnnotationId
                    var boxX by remember(ann.id) { mutableStateOf(ann.x * layoutWidth) }
                    var boxY by remember(ann.id) { mutableStateOf(ann.y * layoutHeight) }
                    var boxWidth by remember(ann.id) { mutableStateOf(ann.width * layoutWidth) }
                    var boxHeight by remember(ann.id) { mutableStateOf(ann.height * layoutHeight) }

                    LaunchedEffect(ann.x, ann.y, ann.width, ann.height, layoutWidth, layoutHeight) {
                        boxX = ann.x * layoutWidth
                        boxY = ann.y * layoutHeight
                        boxWidth = ann.width * layoutWidth
                        boxHeight = ann.height * layoutHeight
                    }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(boxX.toInt(), boxY.toInt()) }
                            .size(
                                width = with(density) { boxWidth.toDp() },
                                height = with(density) { boxHeight.toDp() }
                            )
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(Color.Blue.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                        .border(1.dp, Color.Blue, RoundedCornerShape(4.dp))
                                } else Modifier
                            )
                            .pointerInput(ann.id) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        boxX += dragAmount.x
                                        boxY += dragAmount.y
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        viewModel.updateAnnotationPosition(
                                            pageIndex,
                                            ann.id,
                                            boxX / layoutWidth,
                                            boxY / layoutHeight
                                        )
                                    }
                                )
                            }
                            .clickable { onSelectAnnotation(ann.id) },
                        contentAlignment = Alignment.TopStart
                    ) {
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

                        if (stampBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = stampBitmap.asImageBitmap(),
                                contentDescription = "Signature or Image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.High
                            )
                        }

                        if (isSelected) {
                            IconButton(
                                onClick = { viewModel.removeAnnotation(pageIndex, ann.id) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete Signature",
                                    tint = Color.DarkGray,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .background(Color.Blue, RoundedCornerShape(2.dp))
                                    .pointerInput(ann.id + "_resize") {
                                        detectDragGestures(
                                            onDrag = { change, dragAmount ->
                                                val bitmapRatio = if (stampBitmap != null && stampBitmap.height > 0) {
                                                    (stampBitmap.width.toFloat() / stampBitmap.height.toFloat()) * (layoutHeight / layoutWidth)
                                                } else {
                                                    boxWidth / boxHeight.coerceAtLeast(1f)
                                                }
                                                val newWidth = (boxWidth + dragAmount.x).coerceAtLeast(30f)
                                                boxWidth = newWidth
                                                boxHeight = newWidth / bitmapRatio
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                viewModel.updateAnnotationSize(
                                                    pageIndex,
                                                    ann.id,
                                                    boxWidth / layoutWidth,
                                                    boxHeight / layoutHeight
                                                )
                                            }
                                        )
                                    }
                            )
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