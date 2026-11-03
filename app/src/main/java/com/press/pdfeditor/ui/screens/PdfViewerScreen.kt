package com.press.pdfeditor.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.press.pdfeditor.model.Annotation
import com.press.pdfeditor.model.ToolType
import com.press.pdfeditor.viewmodel.PdfUiState
import com.press.pdfeditor.viewmodel.PdfViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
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

    var pendingImageRect by remember { mutableStateOf(Rect(0f, 0f, 150f, 150f)) }
    var pendingImagePage by remember { mutableStateOf(0) }

    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    fun unselectAllTextboxes() {
        selectedAnnotationId = null
    }

    // Load signatures on startup
    LaunchedEffect(Unit) {
        viewModel.loadSavedSignatures(context)
    }

    // File pickers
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
            val annotation = Annotation.ImageAnnotation(
                pageIndex = pendingImagePage,
                uriString = imgUri.toString(),
                x = pendingImageRect.left,
                y = pendingImageRect.top,
                width = pendingImageRect.width,
                height = pendingImageRect.height
            )
            viewModel.addAnnotation(pendingImagePage, annotation)
            selectedAnnotationId = annotation.id
        }
    }

    // Load sample PDF on first start if no file loaded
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
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    if (event.changes.any { it.pressed }) {
                                                        viewModel.setColor(c)
                                                    }
                                                }
                                            }
                                        }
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
                                            viewModel.updateTextFontSize(pendingTextPage, selId, newSize)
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
                        label = { Text("Clear") }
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
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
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
                                            x = spot.x,
                                            y = spot.y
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
                                    width = 200f,
                                    height = 60f,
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

    // Text Annotation Dialog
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

    // Signature Picker Dialog
    if (showSignaturePicker) {
        SignaturePickerDialog(
            uiState = uiState,
            onDismiss = { showSignaturePicker = false },
            onCreateNew = {
                showSignaturePicker = false
                showSignaturePad = true
            },
            onSelectSignature = { uriString ->
                val page = pendingSignaturePage
                val spot = pendingSignatureSpot
                val annotation = Annotation.ImageAnnotation(
                    pageIndex = page,
                    uriString = uriString,
                    x = spot?.x ?: 0.3f,
                    y = spot?.y ?: 0.4f,
                    width = 180f,
                    height = 90f
                )
                viewModel.addAnnotation(page, annotation)
                selectedAnnotationId = annotation.id
                showSignaturePicker = false
            },
            onDeleteSignature = { uriString ->
                viewModel.deleteSignature(context, uriString)
            }
        )
    }

    // Signature Pad Drawing Dialog
    if (showSignaturePad) {
        SignaturePadDialog(
            onDismiss = { showSignaturePad = false },
            onSave = { bitmap ->
                viewModel.saveSignature(context, bitmap) { uriString ->
                    val page = pendingSignaturePage
                    val spot = pendingSignatureSpot
                    val annotation = Annotation.ImageAnnotation(
                        pageIndex = page,
                        uriString = uriString,
                        x = spot?.x ?: 0.3f,
                        y = spot?.y ?: 0.4f,
                        width = 180f,
                        height = 90f
                    )
                    viewModel.addAnnotation(page, annotation)
                    selectedAnnotationId = annotation.id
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
                                        } catch (_: Exception) { null }
                                    }

                                    if (bitmap != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Signature",
                                            modifier = Modifier
                                                .height(50.dp)
                                                .width(120.dp)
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
    var pathPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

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
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        pathPoints = pathPoints + offset
                                    },
                                    onDrag = { change, _ ->
                                        pathPoints = pathPoints + change.position
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (pathPoints.size > 1) {
                                val path = Path().apply {
                                    moveTo(pathPoints[0].x, pathPoints[0].y)
                                    for (i in 1 until pathPoints.size) {
                                        lineTo(pathPoints[i].x, pathPoints[i].y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = Color.Black,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { pathPoints = emptyList() }) {
                    Text("Clear Pad")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pathPoints.size > 1) {
                        val bitmap = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bitmap)
                        val paint = android.graphics.Paint().apply {
                            color = android.graphics.Color.BLACK
                            strokeWidth = 10f
                            style = android.graphics.Paint.Style.STROKE
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                            isAntiAlias = true
                        }
                        for (i in 0 until pathPoints.size - 1) {
                            val p1 = pathPoints[i]
                            val p2 = pathPoints[i + 1]
                            canvas.drawLine(p1.x * 2.5f, p1.y * 2.5f, p2.x * 2.5f, p2.y * 2.5f, paint)
                        }
                        onSave(bitmap)
                    }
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
    var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    var currentPathPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(pageIndex) {
        withContext(Dispatchers.IO) {
            bitmap = viewModel.renderPageToBitmap(pageIndex, 1190, 1684)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(595f / 842f)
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
                .pointerInput(uiState.activeTool) {
                    when (uiState.activeTool) {
                        ToolType.PEN, ToolType.HIGHLIGHTER -> {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPathPoints = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    currentPathPoints = currentPathPoints + change.position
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
                                                uiState.strokeWidth * 2.5f
                                            } else {
                                                uiState.strokeWidth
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
                                    val normalizedX = offset.x / size.width.toFloat()
                                    val normalizedY = offset.y / size.height.toFloat()
                                    val spot = Offset(normalizedX, normalizedY)
                                    onSpotTapped(spot, pageIndex)
                                }
                            )
                        }
                        ToolType.VIEW -> {
                            detectTapGestures(
                                onTap = { offset ->
                                    val normalizedX = offset.x / size.width.toFloat()
                                    val normalizedY = offset.y / size.height.toFloat()
                                    val spot = Offset(normalizedX, normalizedY)
                                    onSpotTapped(spot, pageIndex)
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
                                        val x = min(start.x, current.x)
                                        val y = min(start.y, current.y)
                                        val width = max(60f, abs(current.x - start.x))
                                        val height = max(40f, abs(current.y - start.y))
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
                        else -> {}
                    }
                }
        ) {
            val imgBitmap = bitmap ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            androidx.compose.foundation.Image(
                bitmap = imgBitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier.fillMaxSize()
            )

            // Canvas for rendering freehand paths
            Canvas(modifier = Modifier.fillMaxSize()) {
                val annotations = uiState.annotations[pageIndex] ?: emptyList()
                for (ann in annotations) {
                    if (ann is Annotation.PathAnnotation) {
                        val pts = ann.points
                        if (pts.size > 1) {
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = ann.color,
                                style = Stroke(
                                    width = ann.strokeWidth,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                // Draw active path being dragged
                if (currentPathPoints.size > 1) {
                    val activePath = Path().apply {
                        moveTo(currentPathPoints[0].x, currentPathPoints[0].y)
                        for (i in 1 until currentPathPoints.size) {
                            lineTo(currentPathPoints[i].x, currentPathPoints[i].y)
                        }
                    }
                    drawPath(
                        path = activePath,
                        color = if (uiState.activeTool == ToolType.HIGHLIGHTER) {
                            uiState.currentColor.copy(alpha = 0.4f)
                        } else {
                            uiState.currentColor
                        },
                        style = Stroke(
                            width = if (uiState.activeTool == ToolType.HIGHLIGHTER) uiState.strokeWidth * 2.5f else uiState.strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Draw active drag bounding box preview for image tool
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
                        size = androidx.compose.ui.geometry.Size(w, h)
                    )
                    drawRect(
                        color = Color.Blue,
                        topLeft = Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(w, h),
                        style = Stroke(width = 3f)
                    )
                }
            }

            // Render interactive Text & Image / Signature Annotations over the page
            val annotations = uiState.annotations[pageIndex] ?: emptyList()
            for (ann in annotations) {
                if (ann is Annotation.TextAnnotation) {
                    val screenX = ann.x * layoutWidth
                    val screenY = ann.y * layoutHeight

                    var boxX by remember(ann.id) { mutableStateOf(screenX) }
                    var boxY by remember(ann.id) { mutableStateOf(screenY) }

                    var boxWidth by remember(ann.id, ann.width) { mutableStateOf(ann.width) }
                    var boxHeight by remember(ann.id, ann.height) { mutableStateOf(ann.height) }
                    var isSelected by remember { mutableStateOf(false) }
                    isSelected = (ann.id == selectedAnnotationId)
                    val isEmpty = ann.text.isEmpty()

                    if (!isEmpty && !isSelected) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(boxX.toInt(), boxY.toInt()) }
                                .pointerInput(ann.id) {
                                    detectDragGestures(
                                        onDrag = { change, dragAmount ->
                                            boxX += dragAmount.x
                                            boxY += dragAmount.y
                                            change.consume()
                                        },
                                        onDragEnd = {
                                            val normX = boxX / layoutWidth
                                            val normY = boxY / layoutHeight
                                            viewModel.updateAnnotationPosition(pageIndex, ann.id, normX, normY)
                                        }
                                    )
                                }
                                .clickable {
                                    isSelected = true
                                    onSelectAnnotation(ann.id)
                                },
                            contentAlignment = Alignment.TopStart
                        ) {
                            Text(
                                text = ann.text,
                                color = ann.color,
                                fontSize = (ann.fontSize * (layoutWidth / 595f)).sp
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(boxX.toInt(), boxY.toInt()) }
                                .width(boxWidth.dp)
                                .height(boxHeight.dp)
                                .background(Color(0xFFFFF9C4).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .border(1.dp, Color.Blue, RoundedCornerShape(4.dp))
                                .pointerInput(ann.id) {
                                    detectDragGestures(
                                        onDrag = { change, dragAmount ->
                                            boxX += dragAmount.x
                                            boxY += dragAmount.y
                                            change.consume()
                                        },
                                        onDragEnd = {
                                            val normX = boxX / layoutWidth
                                            val normY = boxY / layoutHeight
                                            viewModel.updateAnnotationPosition(pageIndex, ann.id, normX, normY)
                                        }
                                    )
                                }
                                .clickable {
                                    onEditTextRequested(ann)
                                },
                            contentAlignment = Alignment.TopStart
                        ) {
                            Text(
                                text = if (isEmpty) "Type here..." else ann.text,
                                color = if (isEmpty) Color.Gray else ann.color,
                                fontSize = (ann.fontSize * (layoutWidth / 595f)).sp,
                                maxLines = 5
                            )

                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer(clip = false)
                            ) {
                                val dashEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                val startY = -150f
                                val endY = size.height + 150f

                                drawLine(
                                    color = Color.Blue,
                                    start = Offset(0f, startY),
                                    end = Offset(0f, endY),
                                    strokeWidth = 2f,
                                    pathEffect = dashEffect
                                )

                                drawLine(
                                    color = Color.Blue,
                                    start = Offset(size.width, startY),
                                    end = Offset(size.width, endY),
                                    strokeWidth = 2f,
                                    pathEffect = dashEffect
                                )
                            }

                            if (isEmpty || isSelected) {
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
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .background(Color.Blue, RoundedCornerShape(2.dp))
                                    .pointerInput(ann.id + "_resize") {
                                        detectDragGestures(
                                            onDrag = { change, dragAmount ->
                                                boxWidth += dragAmount.x
                                                boxHeight += dragAmount.y
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                viewModel.updateAnnotationSize(pageIndex, ann.id, boxWidth, boxHeight)
                                            }
                                        )
                                    }
                            )
                        }
                    }
                } else if (ann is Annotation.ImageAnnotation) {
                    val isSelected = (ann.id == selectedAnnotationId)

                    val screenX = if (ann.x <= 1.0f) ann.x * layoutWidth else ann.x
                    val screenY = if (ann.y <= 1.0f) ann.y * layoutHeight else ann.y

                    var boxX by remember(ann.id) { mutableStateOf(screenX) }
                    var boxY by remember(ann.id) { mutableStateOf(screenY) }
                    var boxWidth by remember(ann.id, ann.width) { mutableStateOf(ann.width) }
                    var boxHeight by remember(ann.id, ann.height) { mutableStateOf(ann.height) }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(boxX.toInt(), boxY.toInt()) }
                            .width(boxWidth.dp)
                            .height(boxHeight.dp)
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(Color.Blue.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                        .border(1.dp, Color.Blue, RoundedCornerShape(4.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(ann.id) {
                                detectDragGestures(
                                    onDrag = { change, dragAmount ->
                                        boxX += dragAmount.x
                                        boxY += dragAmount.y
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        val normX = boxX / layoutWidth
                                        val normY = boxY / layoutHeight
                                        viewModel.updateAnnotationPosition(pageIndex, ann.id, normX, normY)
                                    }
                                )
                            }
                            .clickable {
                                onSelectAnnotation(ann.id)
                            },
                        contentAlignment = Alignment.TopStart
                    ) {
                        val bitmap = remember(ann.uriString) {
                            try {
                                val uri = Uri.parse(ann.uriString)
                                val inputStream = context.contentResolver.openInputStream(uri)
                                val bmp = android.graphics.BitmapFactory.decodeStream(inputStream)
                                inputStream?.close()
                                bmp
                            } catch (_: Exception) { null }
                        }

                        if (bitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Signature or Image",
                                modifier = Modifier.fillMaxSize()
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
                                                boxWidth += dragAmount.x
                                                boxHeight += dragAmount.y
                                                change.consume()
                                            },
                                            onDragEnd = {
                                                viewModel.updateAnnotationSize(pageIndex, ann.id, boxWidth, boxHeight)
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
