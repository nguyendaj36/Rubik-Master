package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.SolveRecord
import com.example.domain.model.PuzzleCatalog
import com.example.domain.solver.ChallengeDifficulty
import com.example.domain.solver.ScrambleGenerator
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

private enum class TimerPhase { IDLE, INSPECTING, RUNNING }
private enum class ChartRange(val labelVi: String, val labelEn: String, val days: Int) {
    DAY("Hôm nay", "Today", 1),
    WEEK("7 ngày", "7 days", 7),
    MONTH("30 ngày", "30 days", 30)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimerStatsScreen(
    solveRecords: List<SolveRecord>,
    inspectionSecondsSetting: Int,
    targetTimeMs: Long,
    onSaveSolve: (
        puzzleId: String,
        dimension: Int,
        scramble: String,
        durationMs: Long,
        inspectionUsedMs: Long,
        penalty: String,
        completed: Boolean
    ) -> Unit,
    onUpdatePenalty: (SolveRecord, String) -> Unit,
    onToggleFavorite: (SolveRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val puzzleIds = listOf("cube_2x2", "cube_3x3", "cube_4x4", "cube_5x5", "pyraminx", "skewb", "megaminx")
    var selectedPuzzleId by remember { mutableStateOf("cube_3x3") }
    var currentScramble by remember(selectedPuzzleId) {
        mutableStateOf(generateScrambleTextFor(selectedPuzzleId))
    }

    var phase by remember { mutableStateOf(TimerPhase.IDLE) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var inspectionRemainingMs by remember { mutableLongStateOf(inspectionSecondsSetting * 1000L) }
    var inspectionUsedMs by remember { mutableLongStateOf(0L) }
    var chartRange by remember { mutableStateOf(ChartRange.WEEK) }

    LaunchedEffect(phase) {
        if (phase == TimerPhase.INSPECTING) {
            val start = System.currentTimeMillis()
            val totalMs = inspectionSecondsSetting * 1000L
            while (phase == TimerPhase.INSPECTING) {
                val used = System.currentTimeMillis() - start
                inspectionUsedMs = used
                inspectionRemainingMs = (totalMs - used).coerceAtLeast(0L)
                if (inspectionRemainingMs == 0L) {
                    // Auto transition to running once inspection hits 0
                    elapsedMs = 0L
                    phase = TimerPhase.RUNNING
                    break
                }
                delay(40L)
            }
        } else if (phase == TimerPhase.RUNNING) {
            val start = System.currentTimeMillis()
            while (phase == TimerPhase.RUNNING) {
                elapsedMs = System.currentTimeMillis() - start
                delay(16L)
            }
        }
    }

    val filteredRecords = remember(solveRecords, selectedPuzzleId) {
        solveRecords.filter { it.puzzleId == selectedPuzzleId }
    }

    val effectiveTimes = remember(filteredRecords) {
        filteredRecords.mapNotNull { rec ->
            if (!rec.completed || rec.penalty == "DNF") null
            else rec.durationMs + if (rec.penalty == "+2") 2000L else 0L
        }
    }

    val bestSingle = effectiveTimes.minOrNull()
    val currentAo5 = computeWcaAverage(filteredRecords.take(5))
    val currentAo12 = computeWcaAverage(filteredRecords.take(12))
    val completionRate = if (filteredRecords.isEmpty()) 100 else {
        (filteredRecords.count { it.completed && it.penalty != "DNF" } * 100) / filteredRecords.size
    }

    val nowMs = System.currentTimeMillis()
    val chartPoints = remember(filteredRecords, chartRange, nowMs) {
        val cutoff = nowMs - chartRange.days * 86_400_000L
        filteredRecords
            .filter { r ->
                val ts = r.createdAt?.toDate()?.time ?: nowMs
                ts >= cutoff && r.completed && r.penalty != "DNF"
            }
            .reversed()
            .map { it.durationMs + if (it.penalty == "+2") 2000L else 0L }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(s.t("Đồng hồ Speedcubing & Thống kê", "Speedcubing Timer & Stats"), fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("timer_settings_button")) {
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
            // Puzzle Filter Chips
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                puzzleIds.forEach { pid ->
                    val info = PuzzleCatalog.findById(pid)
                    FilterChip(
                        selected = selectedPuzzleId == pid,
                        onClick = {
                            if (phase == TimerPhase.IDLE) {
                                selectedPuzzleId = pid
                                currentScramble = generateScrambleTextFor(pid)
                            }
                        },
                        label = { Text(info.name) }
                    )
                }
            }

            // Scramble Strip
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scramble WCA:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = currentScramble,
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(
                        onClick = { if (phase == TimerPhase.IDLE) currentScramble = generateScrambleTextFor(selectedPuzzleId) },
                        modifier = Modifier.testTag("timer_new_scramble_button")
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = s.t("Scramble mới", "New Scramble"))
                    }
                }
            }

            // Giant Tap-to-Control Timer Pad
            val padColor = when (phase) {
                TimerPhase.IDLE -> MaterialTheme.colorScheme.surface
                TimerPhase.INSPECTING -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                TimerPhase.RUNNING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            }
            val padBorder = when (phase) {
                TimerPhase.IDLE -> MaterialTheme.colorScheme.outline
                TimerPhase.INSPECTING -> MaterialTheme.colorScheme.secondary
                TimerPhase.RUNNING -> MaterialTheme.colorScheme.primary
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(padColor)
                    .clickable {
                        when (phase) {
                            TimerPhase.IDLE -> {
                                elapsedMs = 0L
                                inspectionUsedMs = 0L
                                if (inspectionSecondsSetting > 0) {
                                    inspectionRemainingMs = inspectionSecondsSetting * 1000L
                                    phase = TimerPhase.INSPECTING
                                } else {
                                    phase = TimerPhase.RUNNING
                                }
                            }
                            TimerPhase.INSPECTING -> {
                                elapsedMs = 0L
                                phase = TimerPhase.RUNNING
                            }
                            TimerPhase.RUNNING -> {
                                phase = TimerPhase.IDLE
                                val dim = PuzzleCatalog.findById(selectedPuzzleId).defaultDimension
                                onSaveSolve(selectedPuzzleId, dim, currentScramble, elapsedMs, inspectionUsedMs, "none", true)
                                currentScramble = generateScrambleTextFor(selectedPuzzleId)
                            }
                        }
                    }
                    .testTag("speed_timer_pad"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, padBorder),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {}
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val mainText = when (phase) {
                        TimerPhase.INSPECTING -> "${(inspectionRemainingMs + 999) / 1000}"
                        else -> formatDurationMs(elapsedMs)
                    }
                    Text(
                        text = mainText,
                        style = MaterialTheme.typography.displayLarge,
                        color = when (phase) {
                            TimerPhase.INSPECTING -> MaterialTheme.colorScheme.secondary
                            TimerPhase.RUNNING -> MaterialTheme.colorScheme.primary
                            TimerPhase.IDLE -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (phase) {
                            TimerPhase.IDLE -> if (inspectionSecondsSetting > 0)
                                s.t("Chạm để bắt đầu Inspection (${inspectionSecondsSetting}s)", "Tap to start Inspection (${inspectionSecondsSetting}s)")
                            else
                                s.t("Chạm để bắt đầu bấm giờ", "Tap to start timer")
                            TimerPhase.INSPECTING -> s.t("Đang quan sát — Chạm lần nữa để tính giờ giải", "Inspecting — Tap again to start solve")
                            TimerPhase.RUNNING -> s.t("Đang giải — Chạm bất kỳ đâu để dừng", "Solving — Tap anywhere to stop")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Latest Solve Quick Penalty Actions
            val latest = filteredRecords.firstOrNull()
            if (latest != null && phase == TimerPhase.IDLE) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        s.t("Lượt gần nhất: ${displayRecordTime(latest)}", "Latest: ${displayRecordTime(latest)}"),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = latest.penalty == "+2",
                        onClick = {
                            onUpdatePenalty(latest, if (latest.penalty == "+2") "none" else "+2")
                        },
                        label = { Text("+2") }
                    )
                    FilterChip(
                        selected = latest.penalty == "DNF",
                        onClick = {
                            onUpdatePenalty(latest, if (latest.penalty == "DNF") "none" else "DNF")
                        },
                        label = { Text("DNF") }
                    )
                }
            }

            // Statistics Grid
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricBox(s.t("Single tốt nhất", "Best Single"), bestSingle?.let(::formatDurationMs) ?: "--", Modifier.weight(1f))
                StatMetricBox(s.t("Ao5 hiện tại", "Current Ao5"), currentAo5?.let(::formatDurationMs) ?: "--", Modifier.weight(1f))
                StatMetricBox(s.t("Ao12 hiện tại", "Current Ao12"), currentAo12?.let(::formatDurationMs) ?: "--", Modifier.weight(1f))
                StatMetricBox(s.t("Hoàn thành", "Completed"), "$completionRate%", Modifier.weight(1f))
            }

            // Custom Canvas Progress Chart
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.t("Biểu đồ tiến bộ", "Progress Chart"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        SingleChoiceSegmentedButtonRow {
                            ChartRange.entries.forEachIndexed { i, r ->
                                SegmentedButton(
                                    selected = chartRange == r,
                                    onClick = { chartRange = r },
                                    shape = SegmentedButtonDefaults.itemShape(i, ChartRange.entries.size)
                                ) {
                                    Text(if (s.isEn) r.labelEn else r.labelVi, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    if (chartPoints.size < 2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.t(
                                    "Hoàn thành tối thiểu 2 lượt giải để hiển thị biểu đồ xu hướng.",
                                    "Complete at least 2 solves to display the trend chart."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        SolveProgressChart(
                            pointsMs = chartPoints,
                            targetTimeMs = targetTimeMs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                        )
                    }
                }
            }

            // Skill Analysis & Recommendations
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.t("Phân tích & Đề xuất luyện tập", "Insights & Training Tips"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = buildRecommendationVi(filteredRecords, currentAo5, targetTimeMs, completionRate),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Solve History List for selected puzzle
            Text(s.t("Lịch sử lượt giải (${filteredRecords.size})", "Solve History (${filteredRecords.size})"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (filteredRecords.isEmpty()) {
                Text(
                    s.t(
                        "Chưa có lượt giải nào cho khối này. Hãy chạm vào đồng hồ phía trên để bắt đầu!",
                        "No solves recorded for this puzzle yet. Tap the timer pad above to start!"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                filteredRecords.take(25).forEach { rec ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayRecordTime(rec),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rec.penalty == "DNF" || !rec.completed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rec.scramble.ifBlank { rec.mode },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Row {
                                IconButton(onClick = { onToggleFavorite(rec) }) {
                                    Icon(
                                        imageVector = if (rec.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Yêu thích",
                                        tint = if (rec.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteRecord(rec.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Xóa lượt giải", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

@Composable
private fun SolveProgressChart(
    pointsMs: List<Long>,
    targetTimeMs: Long,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val targetColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Canvas(modifier = modifier.padding(top = 8.dp, bottom = 8.dp, start = 4.dp, end = 4.dp)) {
        val minVal = (minOf(pointsMs.minOrNull() ?: 0L, targetTimeMs) * 0.85f)
        val maxVal = (maxOf(pointsMs.maxOrNull() ?: 1000L, targetTimeMs) * 1.1f).coerceAtLeast(minVal + 500f)
        val span = (maxVal - minVal).coerceAtLeast(1f)

        // Horizontal grid lines
        for (i in 0..2) {
            val y = size.height * (i / 2f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        // Target reference dashed line
        val targetY = size.height - ((targetTimeMs - minVal) / span) * size.height
        drawLine(
            color = targetColor,
            start = Offset(0f, targetY.coerceIn(0f, size.height)),
            end = Offset(size.width, targetY.coerceIn(0f, size.height)),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )

        val stepX = size.width / (pointsMs.size - 1).coerceAtLeast(1)
        val path = Path()
        val coords = pointsMs.mapIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - ((v - minVal) / span) * size.height
            Offset(x, y)
        }
        coords.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
        coords.forEach { pt ->
            drawCircle(color = lineColor, radius = 6f, center = pt)
        }
    }
}

private fun generateScrambleTextFor(puzzleId: String): String = when (puzzleId) {
    "cube_2x2" -> ScrambleGenerator.generateNxNScramble(2, ChallengeDifficulty.EXPERT).notationString
    "cube_3x3" -> ScrambleGenerator.generateNxNScramble(3, ChallengeDifficulty.EXPERT).notationString
    "cube_4x4" -> ScrambleGenerator.generateNxNScramble(4, ChallengeDifficulty.EXPERT).notationString
    "cube_5x5" -> ScrambleGenerator.generateNxNScramble(5, ChallengeDifficulty.EXPERT).notationString
    "pyraminx" -> ScrambleGenerator.generatePyraminxScramble(ChallengeDifficulty.EXPERT).notationString
    "skewb" -> ScrambleGenerator.generateSkewbScramble(ChallengeDifficulty.EXPERT).notationString
    "megaminx" -> ScrambleGenerator.generateMegaminxScrambleString()
    else -> ScrambleGenerator.generateNxNScramble(3, ChallengeDifficulty.EXPERT).notationString
}

private fun displayRecordTime(rec: SolveRecord): String = when {
    !rec.completed || rec.penalty == "DNF" -> "DNF"
    rec.penalty == "+2" -> "${formatDurationMs(rec.durationMs + 2000L)} (+2)"
    else -> formatDurationMs(rec.durationMs)
}

private fun computeWcaAverage(records: List<SolveRecord>): Long? {
    if (records.size < 5) return null
    val mapped = records.map { r ->
        if (!r.completed || r.penalty == "DNF") Long.MAX_VALUE
        else r.durationMs + if (r.penalty == "+2") 2000L else 0L
    }
    if (mapped.count { it == Long.MAX_VALUE } >= 2) return null
    val sorted = mapped.sorted()
    val trimmed = sorted.drop(1).dropLast(1)
    return trimmed.sum() / trimmed.size
}

private fun buildRecommendationVi(
    records: List<SolveRecord>,
    ao5: Long?,
    targetMs: Long,
    completionRate: Int
): String {
    if (records.size < 3) {
        return "Hãy hoàn thành thêm ít nhất 3–5 lượt bấm giờ để hệ thống phân tích độ ổn định và đề xuất bài luyện phù hợp."
    }
    if (completionRate < 85) {
        return "Tỷ lệ DNF đang cao (${100 - completionRate}%). Gợi ý: Giảm tốc độ xoay ở bước OLL/PLL cuối và kiểm tra kỹ 2 mặt cuối trước khi dừng đồng hồ."
    }
    if (ao5 != null && ao5 <= targetMs) {
        return "Tuyệt vời! Ao5 (${formatDurationMs(ao5)}) đã đạt mục tiêu (${formatDurationMs(targetMs)}). Hãy hạ mục tiêu xuống 15% và luyện thêm Look-Ahead trong Học viện."
    }
    return "Ao5 hiện tại là ${ao5?.let(::formatDurationMs) ?: "--"} so với mục tiêu ${formatDurationMs(targetMs)}. Đề xuất: Luyện 10 phút nhóm công thức F2L & OLL Sune trong Thư viện Công thức để giảm thời gian dừng."
}
