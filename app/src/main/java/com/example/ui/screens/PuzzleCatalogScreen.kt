package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PuzzleCatalog
import com.example.domain.model.PuzzleCategory
import com.example.domain.model.PuzzleInfo
import com.example.domain.model.SolverSupportStatus
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PuzzleCatalogScreen(
    selectedPuzzleId: String,
    selectedDimension: Int,
    onSelectPuzzle: (puzzleId: String, customDimension: Int?) -> Unit,
    onOpenManual: () -> Unit,
    onOpenCamera: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PuzzleCategory?>(null) }
    var detailPuzzle by remember { mutableStateOf<PuzzleInfo?>(null) }
    var customNxNDim by remember { mutableIntStateOf(selectedDimension.coerceIn(6, 10)) }

    val filteredPuzzles = remember(searchQuery, selectedCategory) {
        PuzzleCatalog.allPuzzles.filter { p ->
            val matchesCat = selectedCategory == null || p.category == selectedCategory
            val matchesQ = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.geometryVi.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQ
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.t("Danh mục Rubik & Biến thể", "Puzzles & Variants Catalog"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("catalog_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(s.t("Tìm loại Rubik (3×3, Pyraminx, Mirror...)", "Search puzzle (3×3, Pyraminx, Mirror...)")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("Tất cả (${PuzzleCatalog.allPuzzles.size})") }
                )
                PuzzleCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.labelVi) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredPuzzles, key = { it.id }) { puzzle ->
                    val isSelected = puzzle.id == selectedPuzzleId
                    PuzzleCatalogCard(
                        puzzle = puzzle,
                        isSelected = isSelected,
                        customDim = customNxNDim,
                        onCustomDimChange = { customNxNDim = it },
                        onInspectInfo = { detailPuzzle = puzzle },
                        onUseManual = {
                            val dim = if (puzzle.id == "cube_nxn") customNxNDim else puzzle.defaultDimension
                            onSelectPuzzle(puzzle.id, dim)
                            onOpenManual()
                        },
                        onUseCamera = {
                            onSelectPuzzle(puzzle.id, puzzle.defaultDimension)
                            onOpenCamera()
                        }
                    )
                }
            }
        }
    }

    if (detailPuzzle != null) {
        val info = detailPuzzle!!
        ModalBottomSheet(onDismissRequest = { detailPuzzle = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(info.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    StatusBadge(info.solverStatus)
                }
                InfoRow("Số mặt", "${info.faceCount} mặt")
                InfoRow("Cấu trúc hình học", info.geometryVi)
                InfoRow("Cách nhập trạng thái", info.inputMethodVi)
                InfoRow("Quét camera", if (info.cameraSupported) "Có hỗ trợ lưới quét trực tiếp" else "Không hỗ trợ quét camera (dùng nhập tay / scramble)")
                InfoRow("Hệ thống giải & Giới hạn", info.resourceNoteVi)
                InfoRow("Ký hiệu mẫu", info.notationSample)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (info.solverStatus != SolverSupportStatus.PLANNED) {
                        Button(
                            onClick = {
                                val dim = if (info.id == "cube_nxn") customNxNDim else info.defaultDimension
                                onSelectPuzzle(info.id, dim)
                                detailPuzzle = null
                                onOpenManual()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Mở trong không gian 3D")
                        }
                    }
                    OutlinedButton(onClick = { detailPuzzle = null }, modifier = Modifier.weight(1f)) {
                        Text("Đóng")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PuzzleCatalogCard(
    puzzle: PuzzleInfo,
    isSelected: Boolean,
    customDim: Int,
    onCustomDimChange: (Int) -> Unit,
    onInspectInfo: () -> Unit,
    onUseManual: () -> Unit,
    onUseCamera: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.ViewInAr, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(puzzle.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (isSelected) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Đang chọn",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onInspectInfo) {
                    Icon(Icons.Default.Info, contentDescription = "Chi tiết ${puzzle.name}")
                }
            }

            StatusBadge(puzzle.solverStatus)

            Text(
                text = puzzle.geometryVi,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (puzzle.id == "cube_nxn") {
                Column {
                    Text(
                        text = "Chọn kích thước N×N tùy chỉnh: ${customDim}×${customDim}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = customDim.toFloat(),
                        onValueChange = { onCustomDimChange(it.roundToInt().coerceIn(6, 10)) },
                        valueRange = 6f..10f,
                        steps = 3
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (puzzle.cameraSupported) {
                    OutlinedButton(
                        onClick = onUseCamera,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Quét")
                    }
                }
                if (puzzle.solverStatus != SolverSupportStatus.PLANNED) {
                    Button(
                        onClick = onUseManual,
                        modifier = Modifier.weight(1f).testTag("select_puzzle_${puzzle.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (puzzle.solverStatus == SolverSupportStatus.FULL) "Nhập & Giải" else "Mở 3D")
                    }
                } else {
                    OutlinedButton(
                        onClick = onInspectInfo,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Xem cấu trúc")
                    }
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: SolverSupportStatus) {
    val c = Color(status.badgeHex)
    Surface(
        color = c.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = status.labelVi,
            color = c,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
