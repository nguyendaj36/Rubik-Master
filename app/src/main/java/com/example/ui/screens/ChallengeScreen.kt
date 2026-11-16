package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.PuzzleCatalog
import com.example.domain.solver.ChallengeDifficulty
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewer3d.InteractiveNxN3DCube
import com.example.ui.viewer3d.InteractivePyraminx3DView
import com.example.ui.viewer3d.InteractiveSkewb3DView
import com.example.ui.viewmodel.ChallengeMode
import com.example.ui.viewmodel.ChallengeUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChallengeScreen(
    state: ChallengeUiState,
    palette: CubeColorPalette,
    onUpdateConfig: (
        puzzleId: String,
        dimension: Int,
        difficulty: ChallengeDifficulty,
        mode: ChallengeMode,
        useTimeLimit: Boolean,
        timeLimitSec: Int,
        showScramble: Boolean,
        allowHints: Boolean
    ) -> Unit,
    onNewChallenge: () -> Unit,
    onRequestHint: () -> Unit,
    onOpenInSolver: () -> Unit,
    onSaveAttempt: (durationMs: Long, completed: Boolean, penalty: String) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    var isRunning by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var startEpochMs by remember { mutableLongStateOf(0L) }
    var lastResultText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isRunning) {
        if (isRunning) {
            startEpochMs = System.currentTimeMillis() - elapsedMs
            while (isRunning) {
                elapsedMs = System.currentTimeMillis() - startEpochMs
                if (state.useTimeLimit && elapsedMs >= state.timeLimitSec * 1000L) {
                    isRunning = false
                    onSaveAttempt(elapsedMs, false, "DNF")
                    lastResultText = s.t(
                        "Hết thời gian giới hạn (${state.timeLimitSec}s) — Đã ghi nhận DNF.",
                        "Time limit reached (${state.timeLimitSec}s) — Recorded DNF."
                    )
                }
                delay(30L)
            }
        }
    }

    val puzzleOptions = listOf("cube_2x2", "cube_3x3", "cube_4x4", "cube_5x5", "pyraminx", "skewb")

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(s.t("Thử thách Ngẫu nhiên", "Random Challenge"), fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("challenge_settings_button")) {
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
            // Mode selector
            Text(s.t("Chế độ thử thách", "Challenge Mode"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ChallengeMode.entries.forEach { m ->
                    FilterChip(
                        selected = state.mode == m,
                        onClick = {
                            val hints = if (m == ChallengeMode.EXPERT) false else state.allowHints
                            onUpdateConfig(
                                state.puzzleId, state.dimension, state.difficulty, m,
                                state.useTimeLimit, state.timeLimitSec, state.showScramble, hints
                            )
                            onNewChallenge()
                        },
                        label = { Text(m.labelVi) }
                    )
                }
            }
            Text(state.mode.descVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Puzzle & Difficulty
            if (state.mode != ChallengeMode.RANDOM_MIX) {
                Text(s.t("Loại Rubik", "Puzzle Type"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    puzzleOptions.forEach { pid ->
                        val p = PuzzleCatalog.findById(pid)
                        FilterChip(
                            selected = state.puzzleId == pid,
                            onClick = {
                                onUpdateConfig(
                                    pid, p.defaultDimension, state.difficulty, state.mode,
                                    state.useTimeLimit, state.timeLimitSec, state.showScramble, state.allowHints
                                )
                                onNewChallenge()
                            },
                            label = { Text(p.name) }
                        )
                    }
                }
            }

            Text(s.t("Độ khó", "Difficulty"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ChallengeDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = state.difficulty == diff,
                        onClick = {
                            onUpdateConfig(
                                state.puzzleId, state.dimension, diff, state.mode,
                                state.useTimeLimit, state.timeLimitSec, state.showScramble, state.allowHints
                            )
                            onNewChallenge()
                        },
                        label = { Text(diff.labelVi) }
                    )
                }
            }
            Text(
                "${state.difficulty.labelVi}: ${state.difficulty.descriptionVi}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Toggles
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.t("Hiện chuỗi Scramble", "Show Scramble"), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = state.showScramble,
                            onCheckedChange = {
                                onUpdateConfig(
                                    state.puzzleId, state.dimension, state.difficulty, state.mode,
                                    state.useTimeLimit, state.timeLimitSec, it, state.allowHints
                                )
                            }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.t("Cho phép gợi ý giải", "Allow Hints"), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = state.allowHints && state.mode != ChallengeMode.EXPERT,
                            enabled = state.mode != ChallengeMode.EXPERT,
                            onCheckedChange = {
                                onUpdateConfig(
                                    state.puzzleId, state.dimension, state.difficulty, state.mode,
                                    state.useTimeLimit, state.timeLimitSec, state.showScramble, it
                                )
                            }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.t("Giới hạn thời gian (${state.timeLimitSec}s)", "Time Limit (${state.timeLimitSec}s)"), style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = state.useTimeLimit,
                            onCheckedChange = {
                                onUpdateConfig(
                                    state.puzzleId, state.dimension, state.difficulty, state.mode,
                                    it, state.timeLimitSec, state.showScramble, state.allowHints
                                )
                            }
                        )
                    }
                    if (state.useTimeLimit) {
                        Slider(
                            value = state.timeLimitSec.toFloat(),
                            onValueChange = {
                                onUpdateConfig(
                                    state.puzzleId, state.dimension, state.difficulty, state.mode,
                                    true, it.roundToInt(), state.showScramble, state.allowHints
                                )
                            },
                            valueRange = 15f..300f
                        )
                    }
                }
            }

            // 3D Challenge Cube Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                when (state.puzzleId) {
                    "pyraminx" -> InteractivePyraminx3DView(state = state.pyraminxState, palette = palette)
                    "skewb" -> InteractiveSkewb3DView(state = state.skewbState, palette = palette)
                    else -> InteractiveNxN3DCube(state = state.nxnState, palette = palette)
                }
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        text = PuzzleCatalog.findById(state.puzzleId).name,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (state.showScramble && state.currentScramble != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Scramble chuẩn:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = state.currentScramble.notationString,
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Challenge Clock & Controls
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp).fillMaxWidth()
                ) {
                    val displayMs = if (state.useTimeLimit) {
                        (state.timeLimitSec * 1000L - elapsedMs).coerceAtLeast(0L)
                    } else elapsedMs

                    Text(
                        text = formatDurationMs(displayMs),
                        style = MaterialTheme.typography.displayLarge,
                        color = if (state.useTimeLimit && displayMs < 10_000L && isRunning)
                            MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!isRunning) {
                            Button(
                                onClick = {
                                    elapsedMs = 0L
                                    lastResultText = null
                                    isRunning = true
                                },
                                modifier = Modifier.weight(1f).testTag("challenge_start_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(s.t("Bắt đầu giải", "Start"))
                            }
                            OutlinedButton(
                                onClick = {
                                    elapsedMs = 0L
                                    lastResultText = null
                                    onNewChallenge()
                                },
                                modifier = Modifier.weight(1f).testTag("challenge_new_button")
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(s.t("Đề mới", "New Scramble"))
                            }
                        } else {
                            Button(
                                onClick = {
                                    isRunning = false
                                    onSaveAttempt(elapsedMs, true, "none")
                                    lastResultText = s.t(
                                        "Hoàn thành trong ${formatDurationMs(elapsedMs)}! Đã lưu vào thống kê.",
                                        "Solved in ${formatDurationMs(elapsedMs)}! Saved to stats."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                modifier = Modifier.weight(1f).testTag("challenge_finish_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(s.t("Hoàn thành", "Finish"))
                            }
                            OutlinedButton(
                                onClick = {
                                    isRunning = false
                                    onSaveAttempt(elapsedMs, false, "DNF")
                                    lastResultText = s.t("Đã ghi nhận DNF.", "Recorded DNF.")
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(s.t("Bỏ cuộc (DNF)", "Give up (DNF)")) }
                        }
                    }

                    if (lastResultText != null) {
                        Text(
                            text = lastResultText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Progressive Hint Box
            if (state.allowHints && state.mode != ChallengeMode.EXPERT) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onRequestHint,
                        enabled = !state.isLoadingHint,
                        modifier = Modifier.weight(1f).testTag("challenge_hint_button")
                    ) {
                        if (state.isLoadingHint) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.hintLevel == 0)
                                s.t("Gợi ý bước đầu", "First Hint")
                            else
                                s.t("Gợi ý thêm (Cấp ${state.hintLevel}/4)", "More Hint (${state.hintLevel}/4)")
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenInSolver,
                        modifier = Modifier.weight(1f).testTag("challenge_open_solver_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.t("Xem giải 3D", "View 3D Solve"))
                    }
                }

                if (state.hintLevel > 0 && state.hintSolution != null) {
                    val sol = state.hintSolution
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Gợi ý Cấp ${state.hintLevel}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            val hintText = when (state.hintLevel) {
                                1 -> "Bước đầu tiên: ${sol.moves.firstOrNull()?.notation ?: "Hoàn tất"} — ${sol.moves.firstOrNull()?.explanationVi ?: ""}"
                                2 -> "3 bước tiếp theo: ${sol.moves.take(3).joinToString(" ") { it.notation }}"
                                3 -> "Giai đoạn đầu (${sol.stages.firstOrNull()?.name ?: "G1"}): ${sol.moves.take(6).joinToString(" ") { it.notation }}..."
                                else -> "Toàn bộ lời giải (${sol.htmCount} bước): ${sol.notationString()}"
                            }
                            Text(hintText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
