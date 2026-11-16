package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.NxNCubeState
import com.example.domain.solver.SolveResult
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.viewer3d.InteractiveNxN3DCube
import com.example.ui.viewer3d.InteractivePyraminx3DView
import com.example.ui.viewer3d.InteractiveSkewb3DView
import com.example.ui.viewmodel.SolverUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SolveResultScreen(
    solverState: SolverUiState,
    palette: CubeColorPalette,
    onSaveToCloud: (name: String, result: SolveResult) -> Unit,
    onApplyDeviationResolve: (currentNxN: NxNCubeState, deviationNotation: String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val success = solverState as? SolverUiState.Success
    val result = success?.result

    var currentStep by remember(result) { mutableIntStateOf(0) }
    var isPlaying by remember(result) { mutableStateOf(false) }
    var stepDurationMs by remember { mutableFloatStateOf(750f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var resetCamTrigger by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDeviationSheet by remember { mutableStateOf(false) }

    val animProgress = remember { Animatable(0f) }
    var animatingStepIndex by remember(result) { mutableIntStateOf(-1) }

    val moves = result?.moves ?: emptyList()

    val currentNxNState = remember(success, currentStep) {
        success?.initialNxN?.applyMoves(moves.take(currentStep))
    }
    val currentPyrState = remember(success, currentStep) {
        success?.initialPyr?.applyMoves(moves.take(currentStep).map { it.notation })
    }
    val currentSkewbState = remember(success, currentStep) {
        success?.initialSkewb?.applyMoves(moves.take(currentStep).map { it.notation })
    }

    fun stepForwardAnimated() {
        if (currentStep >= moves.size || animatingStepIndex != -1) return
        scope.launch {
            val targetIdx = currentStep
            animatingStepIndex = targetIdx
            animProgress.snapTo(0f)
            animProgress.animateTo(1f, animationSpec = tween((stepDurationMs * 0.72f).toInt().coerceAtLeast(180)))
            currentStep = (targetIdx + 1).coerceAtMost(moves.size)
            animatingStepIndex = -1
            animProgress.snapTo(0f)
        }
    }

    LaunchedEffect(isPlaying, currentStep, moves.size) {
        if (isPlaying) {
            if (currentStep >= moves.size) {
                isPlaying = false
            } else {
                animatingStepIndex = currentStep
                animProgress.snapTo(0f)
                animProgress.animateTo(1f, animationSpec = tween((stepDurationMs * 0.72f).toInt().coerceAtLeast(180)))
                currentStep = (currentStep + 1).coerceAtMost(moves.size)
                animatingStepIndex = -1
                animProgress.snapTo(0f)
                delay((stepDurationMs * 0.25f).toLong().coerceAtLeast(80L))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.t("Hướng dẫn Giải 3D", "3D Solve Guide"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("solve_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    if (result != null) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(result.notationString()))
                                onNotify(s.t("Đã sao chép chuỗi công thức (${moves.size} bước)", "Copied solution (${moves.size} moves)"))
                            },
                            modifier = Modifier.testTag("copy_solution_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = s.t("Sao chép lời giải", "Copy solution"))
                        }
                        IconButton(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.testTag("save_solution_button")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = s.t("Lưu cấu hình & lời giải", "Save cube & solution"))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (result == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.t("Chưa có lời giải nào được chọn.", "No solution selected."), style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onBack) { Text(s.t("Quay lại nhập Rubik", "Back to Input")) }
                }
            }
            return@Scaffold
        }

        val activeMove = when {
            animatingStepIndex in moves.indices -> moves[animatingStepIndex]
            currentStep in moves.indices -> moves[currentStep]
            else -> null
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Verification & Optimality Disclosure Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.t(
                                "${result.moveCountFor(result.metricUsed)} bước (${result.metricUsed.code})",
                                "${result.moveCountFor(result.metricUsed)} moves (${result.metricUsed.code})"
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = s.t("Đã kiểm chứng", "Verified"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = "${result.algorithmName} · ${result.computeTimeMs} ms · HTM: ${result.htmCount} / QTM: ${result.qtmCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = result.optimalityLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Interactive 3D Simulation Viewer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                when {
                    currentNxNState != null -> InteractiveNxN3DCube(
                        state = currentNxNState,
                        palette = palette,
                        activeMove = activeMove,
                        animationProgress = if (animatingStepIndex != -1) animProgress.value else 0f,
                        zoomScale = zoomScale,
                        resetTrigger = resetCamTrigger
                    )
                    currentPyrState != null -> InteractivePyraminx3DView(
                        state = currentPyrState,
                        palette = palette,
                        zoomScale = zoomScale
                    )
                    currentSkewbState != null -> InteractiveSkewb3DView(
                        state = currentSkewbState,
                        palette = palette,
                        zoomScale = zoomScale
                    )
                }

                // Step counter pill
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Bước $currentStep / ${moves.size}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Reset Camera button
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clickable { resetCamTrigger++ }
                ) {
                    Text(
                        text = "Đặt lại góc nhìn",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Current / Next Move Explanation Card
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val nextMove = moves.getOrNull(currentStep)
                    if (nextMove != null) {
                        Text(
                            text = "Bước tiếp theo: ${nextMove.notation}  ${if (nextMove.stage.isNotBlank()) "· ${nextMove.stage}" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = nextMove.explanationVi, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Text(
                            text = "Hoàn thành! Khối Rubik đã trở về trạng thái hoàn chỉnh.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // Transport Playback Controls
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { isPlaying = false; currentStep = 0 }, modifier = Modifier.testTag("step_start_button")) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Về đầu")
                }
                IconButton(onClick = { isPlaying = false; currentStep = (currentStep - 1).coerceAtLeast(0) }, modifier = Modifier.testTag("step_prev_button")) {
                    Icon(Icons.Default.FastRewind, contentDescription = "Lùi 1 bước")
                }
                Button(
                    onClick = {
                        if (currentStep >= moves.size && !isPlaying) currentStep = 0
                        isPlaying = !isPlaying
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("step_play_pause_button")
                ) {
                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPlaying) "Tạm dừng" else "Tự chạy")
                }
                IconButton(onClick = { isPlaying = false; stepForwardAnimated() }, modifier = Modifier.testTag("step_next_button")) {
                    Icon(Icons.Default.FastForward, contentDescription = "Bước tiếp theo")
                }
                IconButton(onClick = { isPlaying = false; currentStep = moves.size }, modifier = Modifier.testTag("step_end_button")) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Tới cuối")
                }
                IconButton(onClick = { isPlaying = false; currentStep = 0; isPlaying = true }, modifier = Modifier.testTag("step_replay_button")) {
                    Icon(Icons.Default.Replay, contentDescription = "Phát lại từ đầu")
                }
            }

            // Speed & Zoom Sliders
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tốc độ: ${(stepDurationMs / 100f).roundToInt() / 10f}s/bước",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = stepDurationMs,
                        onValueChange = { stepDurationMs = it },
                        valueRange = 300f..1600f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Thu phóng: ${(zoomScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = zoomScale,
                        onValueChange = { zoomScale = it },
                        valueRange = 0.75f..1.35f
                    )
                }
            }

            // Interactive Clickable Move Sequence Strip
            Text("Chuỗi công thức từng bước", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(moves) { index, move ->
                    val isDone = index < currentStep
                    val isCurrent = index == currentStep
                    Surface(
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            isDone -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clickable {
                                isPlaying = false
                                currentStep = index
                            }
                    ) {
                        Text(
                            text = move.notation,
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isCurrent -> MaterialTheme.colorScheme.onPrimary
                                isDone -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Stage Breakdown (for Beginner & Reduction solvers)
            if (result.stages.size > 1) {
                Text("Chi tiết theo giai đoạn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                result.stages.forEach { st ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${st.name} (${st.moves.size} bước)", fontWeight = FontWeight.Bold)
                            Text(st.descriptionVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = st.moves.joinToString(" ") { it.notation },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Real-World Checkpoint / Re-solve from Deviation (only for NxN)
            if (currentNxNState != null) {
                OutlinedButton(
                    onClick = { showDeviationSheet = !showDeviationSheet },
                    modifier = Modifier.fillMaxWidth().testTag("deviation_toggle_button")
                ) {
                    Icon(Icons.Default.SyncProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Xoay nhầm trên khối thật? Cập nhật & giải lại từ đây")
                }

                if (showDeviationSheet) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Chọn thao tác bạn vừa lỡ xoay nhầm tại bước $currentStep để tính lại lộ trình:",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("U", "U'", "R", "R'", "F", "F'", "L", "L'", "D", "D'").forEach { dev ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            isPlaying = false
                                            showDeviationSheet = false
                                            onApplyDeviationResolve(currentNxNState, dev)
                                        },
                                        label = { Text(dev, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showSaveDialog && result != null) {
        var saveName by remember(result) { mutableStateOf("Rubik ${result.dimension}×${result.dimension} (${result.htmCount} ${s.t("bước", "moves")})") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(s.t("Lưu cấu hình & Lời giải", "Save Cube & Solution")) },
            text = {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = { Text(s.t("Tên ghi nhớ", "Label")) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveToCloud(saveName, result)
                    showSaveDialog = false
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(s.cancel) }
            }
        )
    }
}
