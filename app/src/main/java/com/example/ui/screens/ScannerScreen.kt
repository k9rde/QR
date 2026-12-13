package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppSettings
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.theme.DeepNavyCanvas
import com.example.ui.theme.ElectricTeal
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
fun ScannerScreen(
    settings: AppSettings,
    batchSessionCount: Int,
    lastBatchBanner: String?,
    onBarcodeDetected: (Barcode, Boolean) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onSubmitManualCode: (String) -> Unit,
    onResetBatch: () -> Unit,
    onGoToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalGlassConfig.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(onPickGalleryUri) }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var useFrontCamera by remember(settings.useFrontCamera) { mutableStateOf(settings.useFrontCamera) }
    var linearZoom by remember { mutableFloatStateOf(0f) }
    var isBatchMode by remember(settings.batchScanDefault) { mutableStateOf(settings.batchScanDefault) }
    var showManualDialog by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val latestBatchMode by rememberUpdatedState(isBatchMode)
    val latestOnBarcodeDetected by rememberUpdatedState(onBarcodeDetected)

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            barcodeScanner.close()
        }
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        boundCamera?.cameraControl?.enableTorch(torchEnabled)
    }

    LaunchedEffect(linearZoom, boundCamera) {
        boundCamera?.cameraControl?.setLinearZoom(linearZoom.coerceIn(0f, 1f))
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            val previewView = remember { PreviewView(context) }

            DisposableEffect(lifecycleOwner, useFrontCamera) {
                var isDisposed = false
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val listener = Runnable {
                    if (isDisposed) return@Runnable
                    runCatching {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { analysis ->
                                analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null) {
                                        val inputImage = InputImage.fromMediaImage(
                                            mediaImage,
                                            imageProxy.imageInfo.rotationDegrees
                                        )
                                        barcodeScanner.process(inputImage)
                                            .addOnSuccessListener { barcodes ->
                                                barcodes.firstOrNull()?.let { first ->
                                                    latestOnBarcodeDetected(first, latestBatchMode)
                                                }
                                            }
                                            .addOnCompleteListener {
                                                imageProxy.close()
                                            }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                            }

                        val selector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }

                        cameraProvider.unbindAll()
                        val cam = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            analyzer
                        )
                        boundCamera = cam
                        cam.cameraControl.enableTorch(torchEnabled)
                        cam.cameraControl.setLinearZoom(linearZoom)
                    }
                }
                cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))
                onDispose {
                    isDisposed = true
                    runCatching {
                        cameraProviderFuture.get().unbindAll()
                    }
                }
            }

            val scaleDetector = remember(context) {
                ScaleGestureDetector(
                    context,
                    object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        override fun onScale(detector: ScaleGestureDetector): Boolean {
                            val delta = (detector.scaleFactor - 1f) * 0.85f
                            linearZoom = (linearZoom + delta).coerceIn(0f, 1f)
                            return true
                        }
                    }
                )
            }

            AndroidView(
                factory = {
                    previewView.apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        setOnTouchListener { v, event ->
                            scaleDetector.onTouchEvent(event)
                            if (!scaleDetector.isInProgress && event.action == MotionEvent.ACTION_UP && event.pointerCount == 1) {
                                val factory = meteringPointFactory
                                val point = factory.createPoint(event.x, event.y)
                                val action = FocusMeteringAction.Builder(point).build()
                                boundCamera?.cameraControl?.startFocusAndMetering(action)
                                v.performClick()
                            }
                            true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Reticle + Dimmed Surround Overlay
            ScannerViewfinderOverlay(
                reducedMotion = glass.reducedMotion,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission Request Card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    accentBorder = SkyCyan,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(SkyCyan.copy(alpha = 0.16f))
                                .border(1.dp, SkyCyan.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "إذن الكاميرا مطلوب للمسح المباشر",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "امنح التطبيق إذن الكاميرا لقراءة جميع رموز الباركود و QR فوراً، أو امسح من صورة في المعرض أو أدخل الرمز يدوياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        LiquidGlassPrimaryButton(
                            text = "منح إذن الكاميرا",
                            icon = Icons.Rounded.QrCodeScanner,
                            modifier = Modifier.fillMaxWidth().testTag("grant_camera_button"),
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyCyan)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("من المعرض")
                            }
                            OutlinedButton(
                                onClick = { showManualDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricTeal)
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إدخال يدوي")
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Liquid Glass Toolbar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            tint = SkyCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "الماسح الفوري",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            enabled = hasCameraPermission && !useFrontCamera,
                            modifier = Modifier.size(48.dp).testTag("flash_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "الفلاش",
                                tint = if (torchEnabled) SkyCyan else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                useFrontCamera = !useFrontCamera
                                if (useFrontCamera) torchEnabled = false
                            },
                            enabled = hasCameraPermission,
                            modifier = Modifier.size(48.dp).testTag("flip_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cameraswitch,
                                contentDescription = "تبديل الكاميرا",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.size(48.dp).testTag("gallery_scan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "مسح من المعرض",
                                tint = ElectricTeal
                            )
                        }
                        IconButton(
                            onClick = { showManualDialog = true },
                            modifier = Modifier.size(48.dp).testTag("manual_entry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "إدخال يدوي",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Batch mode status banner
            AnimatedVisibility(visible = isBatchMode) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = ElectricTeal,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = onGoToHistory
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "وضع المسح المتواصل نشط • تم حفظ $batchSessionCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricTeal
                            )
                            if (!lastBatchBanner.isNullOrBlank()) {
                                Text(
                                    text = lastBatchBanner,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(onClick = onResetBatch) {
                            Text("تصفير", color = SkyCyan)
                        }
                    }
                }
            }
        }

        // Bottom Controls Above Floating Nav Bar
        if (hasCameraPermission) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "التقريب",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Slider(
                            value = linearZoom,
                            onValueChange = { linearZoom = it },
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("camera_zoom_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = SkyCyan,
                                activeTrackColor = SkyCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                        LiquidGlassPill(
                            text = "متواصل",
                            icon = Icons.Rounded.DynamicFeed,
                            selected = isBatchMode,
                            accentColor = ElectricTeal,
                            onClick = { isBatchMode = !isBatchMode }
                        )
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        ManualBarcodeDialog(
            onDismiss = { showManualDialog = false },
            onSubmit = { text ->
                showManualDialog = false
                onSubmitManualCode(text)
            }
        )
    }
}

@Composable
private fun ScannerViewfinderOverlay(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "laser")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserY"
    )

    BoxWithConstraints(modifier = modifier) {
        val boxSide = (minOf(maxWidth, maxHeight) * 0.68f).coerceIn(220.dp, 310.dp)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.46f))

            val sidePx = boxSide.toPx()
            val left = (size.width - sidePx) / 2f
            val top = (size.height - sidePx) / 2f - 28.dp.toPx()
            val cornerRadius = 26.dp.toPx()

            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(sidePx, sidePx),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                blendMode = BlendMode.Clear
            )

            // Crisp corner brackets
            val bracketLen = 34.dp.toPx()
            val strokeW = 4.dp.toPx()
            val bracketColor = SkyCyan

            // Top-Left
            drawLine(bracketColor, Offset(left, top + cornerRadius), Offset(left, top + bracketLen), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + cornerRadius, top), Offset(left + bracketLen, top), strokeW, StrokeCap.Round)
            // Top-Right
            drawLine(bracketColor, Offset(left + sidePx, top + cornerRadius), Offset(left + sidePx, top + bracketLen), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + sidePx - cornerRadius, top), Offset(left + sidePx - bracketLen, top), strokeW, StrokeCap.Round)
            // Bottom-Left
            drawLine(bracketColor, Offset(left, top + sidePx - cornerRadius), Offset(left, top + sidePx - bracketLen), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + cornerRadius, top + sidePx), Offset(left + bracketLen, top + sidePx), strokeW, StrokeCap.Round)
            // Bottom-Right
            drawLine(bracketColor, Offset(left + sidePx, top + sidePx - cornerRadius), Offset(left + sidePx, top + sidePx - bracketLen), strokeW, StrokeCap.Round)
            drawLine(bracketColor, Offset(left + sidePx - cornerRadius, top + sidePx), Offset(left + sidePx - bracketLen, top + sidePx), strokeW, StrokeCap.Round)

            // Laser sweep line
            val yPos = top + 16.dp.toPx() + (sidePx - 32.dp.toPx()) * (if (reducedMotion) 0.5f else laserProgress)
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, SkyCyan, ElectricTeal, SkyCyan, Color.Transparent),
                    startX = left + 10.dp.toPx(),
                    endX = left + sidePx - 10.dp.toPx()
                ),
                start = Offset(left + 10.dp.toPx(), yPos),
                end = Offset(left + sidePx - 10.dp.toPx(), yPos),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Text(
            text = "وجّه الكاميرا نحو رمز QR أو الباركود • المسح والحفظ تلقائي",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.90f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = boxSide + 14.dp, start = 24.dp, end = 24.dp)
        )
    }
}

@Composable
private fun ManualBarcodeDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E1D33),
        titleContentColor = Color.White,
        textContentColor = TextSecondary,
        title = { Text("إدخال باركود يدوياً", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "اكتب رقم المنتج أو الرابط أو أي نص لحفظه وتحليله في السجل فوراً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("محتوى الباركود أو الرقم") },
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("manual_barcode_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SkyCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(input) },
                modifier = Modifier.testTag("manual_barcode_submit")
            ) {
                Text("حفظ وعرض", color = SkyCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextMuted)
            }
        }
    )
}
