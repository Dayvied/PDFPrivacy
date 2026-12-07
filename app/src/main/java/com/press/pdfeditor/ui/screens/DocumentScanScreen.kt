package com.press.pdfeditor.ui.screens

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.PointF
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import com.press.pdfeditor.util.ImageSharpness
import com.press.pdfeditor.util.ScanImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.hypot
import kotlin.math.roundToInt

private fun Context.findActivityLifecycleOwner(): LifecycleOwner? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<LifecycleOwner>().firstOrNull()

private suspend fun <T> ListenableFuture<T>.await(context: Context): T = suspendCancellableCoroutine { cont ->
    addListener({
        try { cont.resume(get()) } catch (e: Exception) { cont.resumeWithException(e) }
    }, ContextCompat.getMainExecutor(context))
}

/**
 * Full-screen document scanner: camera with continuous autofocus, tap-to-focus and a shutter that waits for focus,
 * then a corner-adjust step (perspective correction + clean-up), repeated per page, finishing as one PDF.
 */
@Composable
fun DocumentScanScreen(onFinished: (Uri) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }
    LaunchedEffect(Unit) { if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA) }

    val pages = remember { mutableStateListOf<File>() }
    var pending by remember { mutableStateOf<File?>(null) }
    var building by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    fun leave() { if (pages.isEmpty()) onCancel() else confirmDiscard = true }

    BackHandler(enabled = !building) {
        if (pending != null) { pending?.delete(); pending = null } else leave()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when {
            !hasPermission -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Camera access is needed to scan documents.", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (permissionDenied) {
                    Text(
                        "Permission was denied. You can allow it in the app's system settings, or use the quick scanner instead.",
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) { Text("Allow camera") }
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
            pending != null -> CropStage(
                file = pending!!,
                pageNumber = pages.size + 1,
                onRetake = { pending?.delete(); pending = null },
                onAdd = { processed -> pending?.delete(); pending = null; pages.add(processed) }
            )
            else -> CameraStage(
                pages = pages,
                onCaptured = { pending = it },
                onDone = {
                    building = true
                    scope.launch {
                        val out = File(context.cacheDir, "scan_${System.currentTimeMillis()}.pdf")
                        withContext(Dispatchers.IO) { ScanImage.buildPdf(pages.toList(), out) }
                        building = false
                        onFinished(Uri.fromFile(out))
                    }
                },
                onClose = { leave() }
            )
        }
        if (building) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(12.dp))
                    Text("Creating PDF…", color = Color.White)
                }
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard scan?") },
            text = { Text("You have ${pages.size} scanned page${if (pages.size == 1) "" else "s"}. Leaving now will discard them.") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; onCancel() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Keep scanning") } }
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Camera
// ------------------------------------------------------------------------------------------------

@Composable
private fun CameraStage(
    pages: List<File>,
    onCaptured: (File) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = remember { context.findActivityLifecycleOwner() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var flashOn by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var focusRing by remember { mutableStateOf<Offset?>(null) }
    var blurry by remember { mutableStateOf<File?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val owner = lifecycleOwner
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                provider.unbindAll()
                if (owner != null) {
                    camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                }
            } catch (e: Exception) {
                cameraError = "Couldn't start the camera: ${e.localizedMessage}"
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { runCatching { providerFuture.get().unbindAll() } }
    }

    LaunchedEffect(flashOn) {
        imageCapture.flashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
    }
    LaunchedEffect(focusRing) {
        if (focusRing != null) { delay(1200); focusRing = null }
    }

    suspend fun focusAt(point: androidx.camera.core.MeteringPoint): Boolean {
        val cam = camera ?: return false
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(4, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        return withTimeoutOrNull(2500) {
            runCatching { cam.cameraControl.startFocusAndMetering(action).await(context).isFocusSuccessful }.getOrDefault(false)
        } ?: false
    }

    suspend fun takePhoto(): File = suspendCancellableCoroutine { cont ->
        val file = File(context.cacheDir, "shot_${System.currentTimeMillis()}.jpg")
        imageCapture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) { cont.resume(file) }
                override fun onError(exception: ImageCaptureException) { cont.resumeWithException(exception) }
            }
        )
    }

    fun shoot() {
        if (busy || camera == null) return
        busy = true
        scope.launch {
            try {
                status = "Focusing…"
                focusAt(previewView.meteringPointFactory.createPoint(previewView.width / 2f, previewView.height / 2f))
                status = "Hold steady…"
                delay(250)
                val file = takePhoto()
                status = "Checking sharpness…"
                val sharp = withContext(Dispatchers.Default) {
                    ScanImage.loadOriented(file, 1000)?.let { ImageSharpness.analyze(it).blurry.not() } ?: true
                }
                if (sharp) onCaptured(file) else blurry = file
            } catch (e: Exception) {
                cameraError = "Couldn't take the photo: ${e.localizedMessage}"
            } finally {
                status = null
                busy = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White) }
                Spacer(Modifier.weight(1f))
                Text(
                    if (pages.isEmpty()) "Scan document" else "${pages.size} page${if (pages.size == 1) "" else "s"} scanned",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { flashOn = !flashOn }) {
                    Icon(
                        if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = if (flashOn) "Flash on" else "Flash off",
                        tint = Color.White
                    )
                }
            }

            // Preview with tap-to-focus
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().pointerInput(camera) {
                        detectTapGestures { offset ->
                            focusRing = offset
                            scope.launch { focusAt(previewView.meteringPointFactory.createPoint(offset.x, offset.y)) }
                        }
                    }
                )
                focusRing?.let { ring ->
                    val r = with(LocalDensity.current) { 36.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((ring.x - r).roundToInt(), (ring.y - r).roundToInt()) }
                            .size(72.dp)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
                Text(
                    status ?: "Tap the page to focus. Fill the frame, hold steady, then press the button.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Bottom controls
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    pages.lastOrNull()?.let { last ->
                        val thumb by produceState<Bitmap?>(null, last) {
                            value = withContext(Dispatchers.IO) { ScanImage.loadOriented(last, 200) }
                        }
                        Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).border(2.dp, Color.White, RoundedCornerShape(8.dp))) {
                            thumb?.let { Image(it.asImageBitmap(), contentDescription = "Last page", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (busy) Color.Gray else Color.White)
                        .pointerInput(busy, camera) { detectTapGestures { shoot() } },
                    contentAlignment = Alignment.Center
                ) {
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp, color = Color.Black)
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (pages.isNotEmpty()) Button(onClick = onDone, enabled = !busy) { Text("Done") }
                }
            }
        }
    }

    blurry?.let { file ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("That shot looks blurry") },
            text = { Text("Hold the phone steady, tap the page to focus, and try again. Or use this shot anyway.") },
            confirmButton = { TextButton(onClick = { blurry = null; onCaptured(file) }) { Text("Use anyway") } },
            dismissButton = { TextButton(onClick = { file.delete(); blurry = null }) { Text("Retake") } }
        )
    }
    cameraError?.let { msg ->
        AlertDialog(
            onDismissRequest = { cameraError = null },
            title = { Text("Camera problem") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { cameraError = null }) { Text("OK") } }
        )
    }
}

// ------------------------------------------------------------------------------------------------
// Corner adjust
// ------------------------------------------------------------------------------------------------

@Composable
private fun CropStage(file: File, pageNumber: Int, onRetake: () -> Unit, onAdd: (File) -> Unit) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val base by produceState<Bitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { ScanImage.loadOriented(file, 2400) }
    }
    var rotation by remember { mutableStateOf(0) }
    var look by remember { mutableStateOf(ScanImage.ScanLook.AUTO) }
    var brightness by remember { mutableStateOf(0f) }
    var showResult by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    val defaultCorners = listOf(Offset(0.06f, 0.06f), Offset(0.94f, 0.06f), Offset(0.94f, 0.94f), Offset(0.06f, 0.94f))
    var corners by remember { mutableStateOf(defaultCorners) }

    val shown = remember(base, rotation) {
        base?.let { if (rotation == 0) it else ScanImage.rotate(it, rotation.toFloat()) }
    }

    // Live preview of the finished page (small, recomputed shortly after any change).
    val preview by produceState<Bitmap?>(null, shown, corners, look, brightness, showResult) {
        val src = shown
        if (!showResult || src == null) { value = null; return@produceState }
        delay(150)
        value = withContext(Dispatchers.Default) {
            ScanImage.render(src, corners.map { PointF(it.x, it.y) }, look, brightness, 900)
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Text(
            if (showResult) "Page $pageNumber · how it will look" else "Page $pageNumber · drag the corners to the page edges",
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
        )
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                labelColor = Color.White,
                selectedContainerColor = Color.White,
                selectedLabelColor = Color.Black
            )
            FilterChip(selected = !showResult, onClick = { showResult = false }, label = { Text("Crop") }, colors = tabColors)
            FilterChip(selected = showResult, onClick = { showResult = true }, label = { Text("Result") }, colors = tabColors)
        }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            val bmp = shown
            if (bmp == null) {
                CircularProgressIndicator(color = Color.White)
            } else if (showResult) {
                val result = preview
                if (result == null) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    Image(result.asImageBitmap(), contentDescription = "Result preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
            } else {
                val maxW = with(density) { maxWidth.toPx() }
                val maxH = with(density) { maxHeight.toPx() }
                val scale = minOf(maxW / bmp.width, maxH / bmp.height)
                val w = bmp.width * scale
                val h = bmp.height * scale
                val handleHit = with(density) { 44.dp.toPx() }
                val handleR = with(density) { 12.dp.toPx() }
                val strokeW = with(density) { 2.dp.toPx() }
                val accent = MaterialTheme.colorScheme.primary
                Box(modifier = Modifier.size(with(density) { w.toDp() }, with(density) { h.toDp() })) {
                    Image(bmp.asImageBitmap(), contentDescription = "Captured page", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                    var active by remember(shown) { mutableStateOf(-1) }
                    Canvas(
                        modifier = Modifier.fillMaxSize().pointerInput(shown) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val px = corners.map { Offset(it.x * w, it.y * h) }
                                    val nearest = px.indices.minByOrNull { hypot(px[it].x - start.x, px[it].y - start.y) } ?: -1
                                    active = if (nearest >= 0 && hypot(px[nearest].x - start.x, px[nearest].y - start.y) <= handleHit) nearest else -1
                                },
                                onDragEnd = { active = -1 },
                                onDragCancel = { active = -1 }
                            ) { change, drag ->
                                if (active >= 0) {
                                    change.consume()
                                    val c = corners.toMutableList()
                                    c[active] = Offset(
                                        (c[active].x + drag.x / w).coerceIn(0f, 1f),
                                        (c[active].y + drag.y / h).coerceIn(0f, 1f)
                                    )
                                    corners = c
                                }
                            }
                        }
                    ) {
                        val px = corners.map { Offset(it.x * size.width, it.y * size.height) }
                        val outside = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
                            moveTo(px[0].x, px[0].y); lineTo(px[1].x, px[1].y); lineTo(px[2].x, px[2].y); lineTo(px[3].x, px[3].y); close()
                        }
                        drawPath(outside, Color.Black.copy(alpha = 0.45f))
                        val quad = Path().apply {
                            moveTo(px[0].x, px[0].y); lineTo(px[1].x, px[1].y); lineTo(px[2].x, px[2].y); lineTo(px[3].x, px[3].y); close()
                        }
                        drawPath(quad, accent, style = Stroke(width = strokeW))
                        px.forEachIndexed { i, p ->
                            drawCircle(Color.White, radius = handleR, center = p)
                            drawCircle(accent, radius = handleR, center = p, style = Stroke(width = strokeW * 1.5f))
                            if (i == active) drawCircle(accent.copy(alpha = 0.25f), radius = handleR * 2.2f, center = p)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val chipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                labelColor = Color.White,
                selectedContainerColor = Color.White,
                selectedLabelColor = Color.Black
            )
            listOf(
                ScanImage.ScanLook.AUTO to "Auto (no shadows)",
                ScanImage.ScanLook.BW to "B&W",
                ScanImage.ScanLook.ORIGINAL to "Original"
            ).forEach { (l, label) ->
                FilterChip(selected = look == l, onClick = { look = l; showResult = true }, label = { Text(label) }, colors = chipColors)
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = { rotation = (rotation + 90) % 360; corners = defaultCorners },
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Default.RotateRight, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Rotate")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Darker", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
            androidx.compose.material3.Slider(
                value = brightness,
                onValueChange = { brightness = it; showResult = true },
                valueRange = -1f..1f,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                )
            )
            Text("Lighter", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onRetake,
                modifier = Modifier.weight(1f),
                enabled = !working,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.7f))
            ) { Text("Retake") }
            Button(
                onClick = {
                    val src = shown ?: return@Button
                    working = true
                    scope.launch {
                        val out = withContext(Dispatchers.Default) {
                            val warped = ScanImage.render(src, corners.map { PointF(it.x, it.y) }, look, brightness)
                            val f = File(file.parentFile, "page_${System.currentTimeMillis()}.jpg")
                            ScanImage.saveJpeg(warped, f)
                            warped.recycle()
                            f
                        }
                        working = false
                        onAdd(out)
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = shown != null && !working
            ) {
                if (working) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White) else Text("Add page")
            }
        }
    }
}
