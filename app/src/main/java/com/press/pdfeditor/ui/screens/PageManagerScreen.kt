package com.press.pdfeditor.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.press.pdfeditor.util.PageOps
import com.press.pdfeditor.viewmodel.PdfUiState
import com.press.pdfeditor.viewmodel.PdfViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen page manager: select pages, then rotate, move, delete, extract, or append pages from
 * another PDF. Structural changes are applied to the real PDF; overlay annotations follow their pages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageManagerScreen(
    viewModel: PdfViewModel,
    uiState: PdfUiState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); message = null }
    }

    // Selection indices can go stale after the page count changes (delete/undo/merge).
    LaunchedEffect(uiState.pageCount) { selected = selected.filter { it < uiState.pageCount }.toSet() }

    val report: (Boolean, String?) -> Unit = { ok, msg -> if (!ok || msg != null) message = msg ?: "Something went wrong" }
    val busy = uiState.isApplyingEdit

    val extractLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.extractPages(context, selected, uri) { ok, msg ->
                message = if (ok) "Saved ${selected.size} page(s)" else "Extract failed: $msg"
            }
        }
    }
    val appendLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.appendPdf(context, uri) { ok, msg ->
                message = if (ok) "Pages added at the end" else "Merge failed: $msg"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Pages (${uiState.pageCount})")
                            if (selected.isNotEmpty()) {
                                Text("${selected.size} selected", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                selected = if (selected.size == uiState.pageCount) emptySet()
                                else (0 until uiState.pageCount).toSet()
                            },
                            enabled = !busy
                        ) { Icon(Icons.Default.SelectAll, contentDescription = "Select all") }
                        IconButton(
                            onClick = { viewModel.undoDocumentChange(report) },
                            enabled = !busy && uiState.documentHistorySize > 0
                        ) { Icon(Icons.Default.Undo, contentDescription = "Undo page change") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                )
            },
            bottomBar = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val hasSel = selected.isNotEmpty() && !busy
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PageAction(Icons.Default.RotateLeft, "Rotate left", hasSel) {
                            viewModel.rotatePages(context, selected, 3, report)
                        }
                        PageAction(Icons.Default.RotateRight, "Rotate right", hasSel) {
                            viewModel.rotatePages(context, selected, 1, report)
                        }
                        PageAction(Icons.Default.ArrowBack, "Move earlier", hasSel) {
                            val order = PageOps.move(uiState.pageCount, selected, -1)
                            val newSel = order.withIndex().filter { it.value in selected }.map { it.index }.toSet()
                            viewModel.reorderPages(context, order) { ok, msg -> if (ok) selected = newSel else report(ok, msg) }
                        }
                        PageAction(Icons.Default.ArrowForward, "Move later", hasSel) {
                            val order = PageOps.move(uiState.pageCount, selected, 1)
                            val newSel = order.withIndex().filter { it.value in selected }.map { it.index }.toSet()
                            viewModel.reorderPages(context, order) { ok, msg -> if (ok) selected = newSel else report(ok, msg) }
                        }
                        PageAction(Icons.Default.Delete, "Delete", hasSel) { confirmDelete = true }
                        PageAction(Icons.Default.SaveAlt, "Extract", hasSel) {
                            extractLauncher.launch("extracted_pages.pdf")
                        }
                        PageAction(Icons.Default.NoteAdd, "Add PDF", !busy) {
                            appendLauncher.launch(arrayOf("application/pdf"))
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.surfaceVariant)) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items((0 until uiState.pageCount).toList(), key = { it }) { index ->
                        PageThumbnail(
                            viewModel = viewModel,
                            index = index,
                            version = uiState.documentVersion,
                            aspect = uiState.pageSizes.getOrNull(index)
                                ?.let { it.width.toFloat() / it.height.toFloat() } ?: 0.7f,
                            selected = index in selected,
                            onClick = { selected = if (index in selected) selected - index else selected + index }
                        )
                    }
                }
                if (busy) CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${selected.size} page(s)?") },
            text = { Text("You can undo this from the Pages screen.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deletePages(context, selected) { ok, msg ->
                        if (ok) selected = emptySet() else report(ok, msg)
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PageAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@Composable
private fun PageThumbnail(
    viewModel: PdfViewModel,
    index: Int,
    version: Int,
    aspect: Float,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, index, version) {
        value = withContext(Dispatchers.IO) { viewModel.renderPageToBitmap(index, 320) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect.coerceIn(0.3f, 3f))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null
        ) {
            Box(Modifier.fillMaxSize()) {
                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Page ${index + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                if (selected) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp)
                    )
                }
            }
        }
        Text(
            text = "${index + 1}",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
