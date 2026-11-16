package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.camera.CellAnalysisResult
import com.example.camera.CubeColorAnalyzer
import com.example.camera.FaceScanAnalysis
import com.example.domain.model.CubeColor
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.FaceId
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.viewmodel.ScanSessionUiState
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScanScreen(
    dimension: Int,
    cameraSupported: Boolean,
    scanSession: ScanSessionUiState,
    palette: CubeColorPalette,
    hasSavedTempScan: Boolean,
    onSelectFace: (Int) -> Unit,
    onLiveAnalysis: (FaceScanAnalysis) -> Unit,
    onCaptureFace: (FaceScanAnalysis) -> Unit,
    onCorrectCell: (faceIdx: Int, cellIdx: Int, newColor: CubeColor) -> Unit,
    onRetakeFace: (Int) -> Unit,
    onToggleTorch: () -> Unit,
    onRestoreTempScan: () -> Unit,
    onDoneToManual: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val s = LocalAppStrings.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val result = CubeColorAnalyzer.analyzeBitmap(bmp, dimension, 0)
                onLiveAnalysis(result)
                onCaptureFace(result)
            } catch (_: Exception) {
            }
        }
    }

    var cameraControlRef by remember { mutableStateOf<Camera?>(null) }
    var activePaintColor by remember { mutableStateOf(CubeColor.WHITE) }
    val lastAnalyzeMs = remember { mutableLongStateOf(0L) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    LaunchedEffect(scanSession.isTorchOn, cameraControlRef) {
        try {
            cameraControlRef?.cameraControl?.enableTorch(scanSession.isTorchOn)
        } catch (_: Exception) {
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.t("Quét Camera ${dimension}×${dimension}", "Camera Scan ${dimension}×${dimension}"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("camera_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    if (hasCameraPermission && cameraSupported) {
                        IconButton(onClick = onToggleTorch, modifier = Modifier.testTag("camera_torch_button")) {
                            Icon(
                                imageVector = if (scanSession.isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = s.t("Bật/tắt đèn flash", "Toggle flash")
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!cameraSupported) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            s.t("Biến thể này chưa hỗ trợ quét Camera", "Camera scan is not supported for this variant"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            s.t(
                                "Chỉ các khối lập phương 2×2 đến 5×5 hỗ trợ khung lưới quét camera. Hãy dùng trình nhập màu thủ công 2D/3D.",
                                "Only 2×2 to 5×5 cubes support the camera scan grid. Please use the 2D/3D manual color input."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = onDoneToManual) { Text(s.t("Chuyển sang nhập thủ công", "Switch to Manual Input")) }
                    }
                }
                return@Scaffold
            }

            if (hasSavedTempScan && scanSession.completedFacesCount == 0) {
                OutlinedButton(
                    onClick = onRestoreTempScan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Khôi phục phiên quét chưa hoàn tất trước đó")
                }
            }

            // Face progression selector strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FaceId.entries.forEach { face ->
                    val captured = face.index in scanSession.scannedFaces
                    val selected = face.index == scanSession.activeFaceIndex
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFace(face.index) },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(face.code.toString(), fontWeight = FontWeight.Bold)
                                if (captured) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "Đang hướng dẫn: ${FaceId.entries[scanSession.activeFaceIndex].nameVi} (${scanSession.completedFacesCount}/6 mặt)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            // Camera Preview or Permission Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A0D12))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                            providerFuture.addListener({
                                try {
                                    val cameraProvider = providerFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analyzer = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analyzer.setAnalyzer(analysisExecutor) { proxy ->
                                        val now = System.currentTimeMillis()
                                        if (now - lastAnalyzeMs.longValue >= 380L) {
                                            lastAnalyzeMs.longValue = now
                                            try {
                                                val res = CubeColorAnalyzer.analyzeImageProxy(proxy, dimension)
                                                previewView.post { onLiveAnalysis(res) }
                                            } catch (_: Exception) {
                                            }
                                        }
                                        proxy.close()
                                    }
                                    cameraProvider.unbindAll()
                                    cameraControlRef = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analyzer
                                    )
                                } catch (_: Exception) {
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    // N x N ROI Grid Overlay
                    ScanGridOverlay(
                        dimension = dimension,
                        liveCells = scanSession.latestAnalysis?.cells,
                        palette = palette,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            "Cần quyền Camera để quét trực tiếp từng mặt Rubik",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Bạn cũng có thể chọn ảnh chụp mặt Rubik từ thư viện mà không cần quyền bộ nhớ.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.testTag("grant_camera_button")
                        ) {
                            Text("Cấp quyền Camera")
                        }
                    }
                }
            }

            // Quality / Environment Warning Banner
            val warning = scanSession.latestAnalysis?.warningMessageVi
            if (warning != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(warning, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Capture & Photo Picker Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val analysis = scanSession.latestAnalysis
                        if (analysis != null) {
                            onCaptureFace(analysis)
                        }
                    },
                    enabled = scanSession.latestAnalysis != null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("capture_face_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chụp mặt ${FaceId.entries[scanSession.activeFaceIndex].code}")
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("photo_picker_scan_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chọn ảnh")
                }
            }

            // Captured Face Review & Quick Tap-to-Fix Grid
            val currentCaptured = scanSession.scannedFaces[scanSession.activeFaceIndex]
            if (currentCaptured != null && currentCaptured.size == dimension * dimension) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Kết quả ${FaceId.entries[scanSession.activeFaceIndex].nameVi} (Chạm ô để sửa)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(onClick = { onRetakeFace(scanSession.activeFaceIndex) }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Chụp lại")
                            }
                        }

                        // Color brush picker
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CubeColor.standardColors.forEach { col ->
                                val selected = col == activePaintColor
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.colorFor(col))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Black,
                                            shape = CircleShape
                                        )
                                        .clickable { activePaintColor = col }
                                )
                            }
                        }

                        // N x N editable captured grid
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (r in 0 until dimension) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until dimension) {
                                        val idx = r * dimension + c
                                        val cell = currentCaptured[idx]
                                        val lowConf = cell.confidence < 0.72f
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.colorFor(cell.color))
                                                .border(
                                                    width = if (lowConf) 2.5.dp else 1.dp,
                                                    color = if (lowConf) MaterialTheme.colorScheme.secondary else Color.Black.copy(alpha = 0.5f),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable {
                                                    onCorrectCell(scanSession.activeFaceIndex, idx, activePaintColor)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (lowConf) {
                                                Text("?", fontWeight = FontWeight.Bold, color = Color.Black)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDoneToManual,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("camera_finish_to_manual_button")
            ) {
                Text("Mở lưới kiểm tra & Giải Rubik (${scanSession.completedFacesCount}/6 mặt)")
            }
        }
    }
}

@Composable
private fun ScanGridOverlay(
    dimension: Int,
    liveCells: List<CellAnalysisResult>?,
    palette: CubeColorPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val side = minOf(size.width, size.height)
        val roi = side * 0.62f
        val left = (size.width - roi) / 2f
        val top = (size.height - roi) / 2f
        val cell = roi / dimension

        drawRect(
            color = Color(0xFF00E5FF),
            topLeft = Offset(left, top),
            size = Size(roi, roi),
            style = Stroke(width = 4f)
        )

        for (r in 0 until dimension) {
            for (c in 0 until dimension) {
                val x = left + c * cell
                val y = top + r * cell
                drawRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    style = Stroke(width = 2f)
                )
                val idx = r * dimension + c
                val detected = liveCells?.getOrNull(idx)
                if (detected != null) {
                    drawCircle(
                        color = palette.colorFor(detected.color),
                        radius = cell * 0.16f,
                        center = Offset(x + cell / 2f, y + cell / 2f)
                    )
                    drawCircle(
                        color = if (detected.confidence < 0.72f) Color(0xFFFFB300) else Color.Black,
                        radius = cell * 0.16f,
                        center = Offset(x + cell / 2f, y + cell / 2f),
                        style = Stroke(width = 2.5f)
                    )
                }
            }
        }
    }
}
