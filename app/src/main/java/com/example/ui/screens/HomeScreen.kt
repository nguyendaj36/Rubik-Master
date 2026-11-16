package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SavedCube
import com.example.data.model.SolveRecord
import com.example.domain.model.PuzzleCatalog
import com.example.domain.model.PuzzleInfo
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.viewmodel.EditorUiState
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    user: FirebaseUser?,
    editorState: EditorUiState,
    savedCubes: List<SavedCube>,
    solveRecords: List<SolveRecord>,
    completedLessonsCount: Int,
    onSelectQuickPuzzle: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenManual: () -> Unit,
    onOpenChallenge: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenAcademyCourses: () -> Unit,
    onOpenAcademyFormulas: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = LocalAppStrings.current
    val activePuzzle: PuzzleInfo = editorState.activePuzzleInfo
    val quickIds = listOf("cube_2x2", "cube_3x3", "cube_4x4", "cube_5x5", "pyraminx", "skewb")

    val validTimes = solveRecords.filter { it.completed && it.penalty != "DNF" }
        .map { it.durationMs + if (it.penalty == "+2") 2000L else 0L }
    val bestMs = validTimes.minOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (user != null) {
                            user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: s.t("Đã đồng bộ Google", "Google Synced")
                        } else {
                            s.t("Chế độ Khách · Ngoại tuyến", "Guest Mode · Offline")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable(onClick = onOpenSettings)
                        .testTag("home_account_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (user != null) s.t("Tài khoản", "Account") else s.t("Khách", "Guest"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("top_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = s.settings
                    )
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                // Hero Banner Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_banner),
                        contentDescription = "Rubik Master Workspace",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = s.t("Đang chọn: ${activePuzzle.name}", "Selected: ${activePuzzle.name}"),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = activePuzzle.resourceNoteVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            if (activePuzzle.cameraSupported) {
                                Button(
                                    onClick = onOpenCamera,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_scan_button")
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.t("Quét Camera", "Camera Scan"))
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenManual,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_manual_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.t("Nhập 2D / 3D", "2D / 3D Input"))
                            }
                        }
                    }
                }
            }

            // Quick Puzzle Switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.t("Chọn nhanh loại Rubik", "Quick Puzzle Switcher"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clickable(onClick = onOpenCatalog)
                                .testTag("home_catalog_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = s.t("Tất cả (${PuzzleCatalog.allPuzzles.size})", "All (${PuzzleCatalog.allPuzzles.size})"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickIds) { pid ->
                            val p = PuzzleCatalog.findById(pid)
                            FilterChip(
                                selected = editorState.selectedPuzzleId == pid,
                                onClick = { onSelectQuickPuzzle(pid) },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }
            }

            // Summary Stats Row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MiniStatCard(
                        title = s.t("Kỷ lục Single", "Best Single"),
                        value = if (bestMs != null) formatDurationMs(bestMs) else "--:--",
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatCard(
                        title = s.t("Lượt bấm giờ", "Timed Solves"),
                        value = "${solveRecords.size}",
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatCard(
                        title = s.t("Bài học xong", "Lessons Done"),
                        value = "$completedLessonsCount/10",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Feature Hub Cards
            item {
                Text(
                    text = s.t("Trung tâm Tính năng", "Feature Hub"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionTile(
                            title = s.t("Giải Rubik 3D", "3D Cube Solver"),
                            subtitle = s.t("Kiểm tra & hướng dẫn từng bước", "Validate & step-by-step 3D guide"),
                            icon = Icons.Default.AutoAwesome,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenManual,
                            modifier = Modifier.weight(1f).testTag("tile_solve")
                        )
                        ActionTile(
                            title = s.t("Quét Camera", "Camera Scan"),
                            subtitle = s.t("Nhận diện lưới màu N×N", "Detect N×N color grid"),
                            icon = Icons.Default.CameraAlt,
                            accent = Color(0xFF00E676),
                            onClick = onOpenCamera,
                            modifier = Modifier.weight(1f).testTag("tile_camera")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionTile(
                            title = s.t("Thử thách Ngẫu nhiên", "Random Challenge"),
                            subtitle = s.t("7 độ khó & Gợi ý từng cấp", "7 difficulty levels & hints"),
                            icon = Icons.Default.Casino,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenChallenge,
                            modifier = Modifier.weight(1f).testTag("tile_challenge")
                        )
                        ActionTile(
                            title = s.t("Đồng hồ & Thống kê", "Timer & Stats"),
                            subtitle = s.t("Ao5, Ao12, biểu đồ tiến bộ", "Ao5, Ao12, progress charts"),
                            icon = Icons.Default.Timer,
                            accent = Color(0xFF2979FF),
                            onClick = onOpenTimer,
                            modifier = Modifier.weight(1f).testTag("tile_timer")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionTile(
                            title = s.t("Học Rubik (10 bài)", "Learn Rubik (10 lessons)"),
                            subtitle = s.t("Lý thuyết 3D & Trắc nghiệm", "3D lessons & quizzes"),
                            icon = Icons.Default.School,
                            accent = Color(0xFFFF6D00),
                            onClick = onOpenAcademyCourses,
                            modifier = Modifier.weight(1f).testTag("tile_academy")
                        )
                        ActionTile(
                            title = s.t("Thư viện Công thức", "Algorithm Library"),
                            subtitle = "Beginner, CFOP, Roux, Parity",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            accent = Color(0xFFE040FB),
                            onClick = onOpenAcademyFormulas,
                            modifier = Modifier.weight(1f).testTag("tile_formulas")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ActionTile(
                            title = s.t("Lịch sử (${savedCubes.size})", "History (${savedCubes.size})"),
                            subtitle = s.t("Rubik đã lưu & yêu thích", "Saved cubes & favorites"),
                            icon = Icons.Default.History,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenHistory,
                            modifier = Modifier.weight(1f).testTag("tile_history")
                        )
                        ActionTile(
                            title = s.t("Cài đặt & Tài khoản", "Settings & Account"),
                            subtitle = s.t("Tài khoản, Giao diện, Ngôn ngữ", "Account, Theme, Language"),
                            icon = Icons.Default.Settings,
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f).testTag("tile_settings")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

fun formatDurationMs(ms: Long): String {
    if (ms < 0) return "0.00s"
    val totalHundredths = ms / 10
    val hundredths = totalHundredths % 100
    val totalSeconds = totalHundredths / 100
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60
    return if (minutes > 0) {
        String.format("%d:%02d.%02d", minutes, seconds, hundredths)
    } else {
        String.format("%d.%02ds", seconds, hundredths)
    }
}
