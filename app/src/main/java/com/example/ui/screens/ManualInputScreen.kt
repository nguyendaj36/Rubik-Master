package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CubeColor
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.FaceId
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import com.example.domain.model.SolveMode
import com.example.domain.model.SolverSupportStatus
import com.example.domain.model.TurnMetric
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.viewer3d.InteractiveNxN3DCube
import com.example.ui.viewer3d.InteractivePyraminx3DView
import com.example.ui.viewer3d.InteractiveSkewb3DView
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.SolverUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualInputScreen(
    editor: EditorUiState,
    solverState: SolverUiState,
    palette: CubeColorPalette,
    isWideScreen: Boolean = false,
    onPaintSticker: (faceIdx: Int, stickerIdx: Int) -> Unit,
    onSelectPaintColor: (CubeColor) -> Unit,
    onSelectSolveMode: (SolveMode) -> Unit,
    onSelectMetric: (TurnMetric) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearBlank: () -> Unit,
    onResetSolved: () -> Unit,
    onScramble: () -> Unit,
    onSolve: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    var use3DMode by remember { mutableStateOf(false) }
    val puzzle = editor.activePuzzleInfo
    val availableColors = if (editor.selectedPuzzleId == "pyraminx") CubeColor.pyraminxColors else CubeColor.standardColors
    val highlightedStickers = remember(editor.validation) {
        editor.validation.errors.flatMap { it.affectedStickers }.toSet()
    }

    val colorCounts = remember(editor.nxnState, editor.pyraminxState, editor.skewbState, editor.selectedPuzzleId) {
        val map = mutableMapOf<CubeColor, Int>()
        when (editor.selectedPuzzleId) {
            "pyraminx" -> editor.pyraminxState.faces.forEach { f -> f.forEach { c -> map[c] = (map[c] ?: 0) + 1 } }
            "skewb" -> editor.skewbState.faces.forEach { f -> f.forEach { c -> map[c] = (map[c] ?: 0) + 1 } }
            else -> editor.nxnState.faces.forEach { f -> f.forEach { c -> map[c] = (map[c] ?: 0) + 1 } }
        }
        map
    }
    val expectedPerColor = when (editor.selectedPuzzleId) {
        "pyraminx" -> 9
        "skewb" -> 5
        else -> editor.dimension * editor.dimension
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column(modifier = Modifier.clickable(onClick = onOpenCatalog)) {
                    Text(
                        text = if (editor.selectedPuzzleId == "cube_nxn") "Rubik ${editor.dimension}×${editor.dimension}" else puzzle.name,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = s.t("Nhấn để đổi loại Rubik", "Tap to switch puzzle"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            actions = {
                if (puzzle.cameraSupported) {
                    IconButton(onClick = onOpenCamera, modifier = Modifier.testTag("manual_camera_shortcut")) {
                        Icon(Icons.Default.CameraAlt, contentDescription = s.t("Quét Camera", "Camera Scan"))
                    }
                }
                IconButton(onClick = onUndo, enabled = editor.undoStack.isNotEmpty(), modifier = Modifier.testTag("manual_undo_button")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = s.t("Hoàn tác", "Undo"))
                }
                IconButton(onClick = onRedo, enabled = editor.redoStack.isNotEmpty(), modifier = Modifier.testTag("manual_redo_button")) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = s.t("Làm lại", "Redo"))
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("manual_settings_button")) {
                    Icon(Icons.Default.Settings, contentDescription = s.settings)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode Switch (2D Net vs 3D Tap) + Utility Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = !use3DMode,
                        onClick = { use3DMode = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) { Text(s.t("Lưới 2D", "2D Net")) }
                    SegmentedButton(
                        selected = use3DMode,
                        onClick = { use3DMode = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) { Text(s.t("Khối 3D", "3D Cube")) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onScramble, modifier = Modifier.testTag("manual_scramble_button")) {
                        Icon(Icons.Default.Casino, contentDescription = s.t("Xáo trộn", "Scramble"))
                    }
                    IconButton(onClick = onClearBlank, modifier = Modifier.testTag("manual_clear_button")) {
                        Icon(Icons.Default.ClearAll, contentDescription = s.t("Xóa trắng", "Clear"))
                    }
                    IconButton(onClick = onResetSolved, modifier = Modifier.testTag("manual_reset_button")) {
                        Icon(Icons.Default.Refresh, contentDescription = s.t("Về trạng thái giải", "Reset Solved"))
                    }
                }
            }

            // Interactive Canvas: Adaptive side-by-side on wide screen, toggled on compact
            if (isWideScreen) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1f)) {
                        Net2DContainer(editor, palette, highlightedStickers, onPaintSticker)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(300.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Cube3DEditorPreview(editor, palette, highlightedStickers, onPaintSticker)
                    }
                }
            } else if (use3DMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                ) {
                    Cube3DEditorPreview(editor, palette, highlightedStickers, onPaintSticker)
                    Text(
                        text = if (editor.selectedPuzzleId in listOf("pyraminx", "skewb"))
                            s.t("Kéo để xoay khối 3D", "Drag to rotate 3D puzzle")
                        else
                            s.t("Kéo để xoay · Chạm ô để tô màu", "Drag to rotate · Tap sticker to paint"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                    )
                }
            } else {
                Net2DContainer(editor, palette, highlightedStickers, onPaintSticker)
            }

            // Color Palette Picker with live counts
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.t(
                            "Chọn màu tô: ${editor.activeColor.labelVi} (Mỗi màu cần $expectedPerColor ô)",
                            "Paint color: ${editor.activeColor.code} ($expectedPerColor stickers per color)"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        availableColors.forEach { col ->
                            val selected = col == editor.activeColor
                            val count = colorCounts[col] ?: 0
                            val ok = count == expectedPerColor
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectPaintColor(col) }
                                    .padding(4.dp)
                                    .testTag("palette_color_${col.code}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(palette.colorFor(col))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.6f),
                                            shape = CircleShape
                                        )
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "$count/$expectedPerColor",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // Mathematical Validation Status Panel
            if (editor.validation.isValid) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = if (puzzle.solverStatus == SolverSupportStatus.FULL)
                                s.t("Trạng thái hợp lệ về mặt toán học — Sẵn sàng giải!", "Mathematically valid state — Ready to solve!")
                            else
                                s.t(
                                    "Số lượng màu hợp lệ. Hỗ trợ mô hình 3D & xáo trộn (${puzzle.solverStatus.labelVi}).",
                                    "Valid color counts. 3D preview & scrambling supported."
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        editor.validation.errors.forEach { err ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                Text(err.title, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                            }
                            Text(err.detailVi, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                s.t("Gợi ý sửa: ${err.suggestionVi}", "Fix hint: ${err.suggestionVi}"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Solve Mode & Metric Selection
            if (puzzle.supportedModes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.t("Chế độ giải", "Solve Mode"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        puzzle.supportedModes.forEach { mode ->
                            FilterChip(
                                selected = editor.solveMode == mode,
                                onClick = { onSelectSolveMode(mode) },
                                label = { Text(mode.labelVi) }
                            )
                        }
                    }
                    Text(
                        text = editor.solveMode.subtitleVi,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.t("Hệ quy chiếu đếm bước", "Turn Metric"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TurnMetric.HTM, TurnMetric.QTM).forEach { m ->
                            FilterChip(
                                selected = editor.metric == m,
                                onClick = { onSelectMetric(m) },
                                label = { Text(m.code) }
                            )
                        }
                    }
                    Text(
                        text = editor.metric.descriptionVi,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val isSolving = solverState is SolverUiState.Solving
            Button(
                onClick = onSolve,
                enabled = editor.validation.isValid && !isSolving && puzzle.solverStatus == SolverSupportStatus.FULL,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("manual_solve_button")
            ) {
                if (isSolving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(s.t("Đang tính & kiểm chứng lời giải...", "Solving & verifying solution..."))
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (puzzle.solverStatus == SolverSupportStatus.FULL)
                            s.t("Kiểm tra & Giải Rubik ngay", "Validate & Solve Cube")
                        else
                            s.t("Chưa có bộ giải tự động cho biến thể này", "Auto-solver unavailable for this variant"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (solverState is SolverUiState.Error) {
                Text(
                    text = solverState.messageVi,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Cube3DEditorPreview(
    editor: EditorUiState,
    palette: CubeColorPalette,
    highlightedStickers: Set<Pair<Int, Int>>,
    onPaintSticker: (faceIdx: Int, stickerIdx: Int) -> Unit
) {
    when (editor.selectedPuzzleId) {
        "pyraminx" -> InteractivePyraminx3DView(state = editor.pyraminxState, palette = palette)
        "skewb" -> InteractiveSkewb3DView(state = editor.skewbState, palette = palette)
        else -> InteractiveNxN3DCube(
            state = editor.nxnState,
            palette = palette,
            highlightedStickers = highlightedStickers,
            onStickerTap = onPaintSticker
        )
    }
}

@Composable
private fun Net2DContainer(
    editor: EditorUiState,
    palette: CubeColorPalette,
    highlightedStickers: Set<Pair<Int, Int>>,
    onPaintSticker: (faceIdx: Int, stickerIdx: Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            when (editor.selectedPuzzleId) {
                "pyraminx" -> Pyraminx2DNet(editor.pyraminxState, palette, highlightedStickers, onPaintSticker)
                "skewb" -> Skewb2DNet(editor.skewbState, palette, highlightedStickers, onPaintSticker)
                else -> NxN2DNet(editor.nxnState, palette, highlightedStickers, onPaintSticker)
            }
        }
    }
}

@Composable
private fun NxN2DNet(
    state: NxNCubeState,
    palette: CubeColorPalette,
    highlighted: Set<Pair<Int, Int>>,
    onTap: (Int, Int) -> Unit
) {
    // 4x3 face grid:
    // Row 0: [empty, U(0), empty, empty]
    // Row 1: [L(4), F(2), R(1), B(5)]
    // Row 2: [empty, D(3), empty, empty]
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            FaceGrid2D(0, state, palette, highlighted, onTap, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FaceGrid2D(4, state, palette, highlighted, onTap, Modifier.weight(1f))
            FaceGrid2D(2, state, palette, highlighted, onTap, Modifier.weight(1f))
            FaceGrid2D(1, state, palette, highlighted, onTap, Modifier.weight(1f))
            FaceGrid2D(5, state, palette, highlighted, onTap, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            FaceGrid2D(3, state, palette, highlighted, onTap, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun FaceGrid2D(
    faceIdx: Int,
    state: NxNCubeState,
    palette: CubeColorPalette,
    highlighted: Set<Pair<Int, Int>>,
    onTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val n = state.n
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0A0D12))
            .padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (r in 0 until n) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                for (c in 0 until n) {
                    val idx = r * n + c
                    val col = state.faces[faceIdx][idx]
                    val isErr = (faceIdx to idx) in highlighted
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.colorFor(col))
                            .border(
                                width = if (isErr) 2.dp else 0.5.dp,
                                color = if (isErr) Color.Red else Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(3.dp)
                            )
                            .clickable { onTap(faceIdx, idx) }
                            .testTag("sticker_${faceIdx}_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (n % 2 == 1 && r == n / 2 && c == n / 2) {
                            Text(
                                text = FaceId.entries[faceIdx].code.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (col == CubeColor.WHITE || col == CubeColor.YELLOW) Color.Black else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Pyraminx2DNet(
    state: PyraminxState,
    palette: CubeColorPalette,
    highlighted: Set<Pair<Int, Int>>,
    onTap: (Int, Int) -> Unit
) {
    val faceNames = listOf("Trước (F)", "Trái (L)", "Phải (R)", "Đáy (D)")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        for (pairRow in 0..1) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                for (colOffset in 0..1) {
                    val f = pairRow * 2 + colOffset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(faceNames[f], style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        // Row 0: [0]
                        PyrRow(f, listOf(0), state, palette, highlighted, onTap)
                        // Row 1: [1, 2, 3]
                        PyrRow(f, listOf(1, 2, 3), state, palette, highlighted, onTap)
                        // Row 2: [4, 5, 6, 7, 8]
                        PyrRow(f, listOf(4, 5, 6, 7, 8), state, palette, highlighted, onTap)
                    }
                }
            }
        }
    }
}

@Composable
private fun PyrRow(
    faceIdx: Int,
    indices: List<Int>,
    state: PyraminxState,
    palette: CubeColorPalette,
    highlighted: Set<Pair<Int, Int>>,
    onTap: (Int, Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        indices.forEach { idx ->
            val isErr = (faceIdx to idx) in highlighted
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.colorFor(state.faces[faceIdx][idx]))
                    .border(
                        width = if (isErr) 2.dp else 1.dp,
                        color = if (isErr) Color.Red else Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(5.dp)
                    )
                    .clickable { onTap(faceIdx, idx) }
            )
        }
    }
}

@Composable
private fun Skewb2DNet(
    state: SkewbState,
    palette: CubeColorPalette,
    highlighted: Set<Pair<Int, Int>>,
    onTap: (Int, Int) -> Unit
) {
    // Layout 2 rows x 3 faces for crisp touch targets
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        for (rowIdx in 0..1) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0..2) {
                    val f = rowIdx * 3 + c
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(FaceId.entries[f].nameVi, style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(4.dp))
                        // 3x3 mini layout representing TL(1), TR(2), Center(0), BL(4), BR(3)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                SkewbCell(f, 1, state, palette, highlighted, onTap)
                                Spacer(Modifier.size(22.dp))
                                SkewbCell(f, 2, state, palette, highlighted, onTap)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Spacer(Modifier.size(22.dp))
                                SkewbCell(f, 0, state, palette, highlighted, onTap)
                                Spacer(Modifier.size(22.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                SkewbCell(f, 4, state, palette, highlighted, onTap)
                                Spacer(Modifier.size(22.dp))
                                SkewbCell(f, 3, state, palette, highlighted, onTap)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkewbCell(
    faceIdx: Int,
    idx: Int,
    state: SkewbState,
    palette: CubeColorPalette,
    highlighted: Set<Pair<Int, Int>>,
    onTap: (Int, Int) -> Unit
) {
    val isErr = (faceIdx to idx) in highlighted
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(palette.colorFor(state.faces[faceIdx][idx]))
            .border(
                width = if (isErr) 2.dp else 1.dp,
                color = if (isErr) Color.Red else Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(5.dp)
            )
            .clickable { onTap(faceIdx, idx) }
    )
}
