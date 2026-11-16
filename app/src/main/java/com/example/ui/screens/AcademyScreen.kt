package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LearningProgress
import com.example.domain.academy.FormulaItem
import com.example.domain.academy.LearningCurriculum
import com.example.domain.academy.LessonItem
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewer3d.InteractiveNxN3DCube
import com.example.ui.viewer3d.InteractivePyraminx3DView
import com.example.ui.viewer3d.InteractiveSkewb3DView
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AcademyScreen(
    initialTab: Int = 0, // 0 = Courses, 1 = Formulas
    progressMap: Map<String, LearningProgress>,
    palette: CubeColorPalette,
    onSaveLessonQuiz: (lessonId: String, completed: Boolean, scorePercent: Long) -> Unit,
    onPracticeFormula: (formulaId: String) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedLesson by remember { mutableStateOf<LessonItem?>(null) }
    var selectedFormula by remember { mutableStateOf<FormulaItem?>(null) }

    if (selectedLesson != null) {
        LessonDetailView(
            lesson = selectedLesson!!,
            existingProgress = progressMap[selectedLesson!!.id],
            palette = palette,
            onSubmitQuiz = { score ->
                onSaveLessonQuiz(selectedLesson!!.id, score >= 50L, score)
            },
            onBack = { selectedLesson = null }
        )
        return
    }

    var formulaSearch by remember { mutableStateOf("") }
    var formulaCategory by remember { mutableStateOf<String?>(null) }
    val categories = remember { LearningCurriculum.formulas.map { it.category }.distinct() }
    val completedCount = LearningCurriculum.lessons.count { progressMap[it.id]?.completed == true }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(s.t("Học viện & Thư viện Công thức", "Academy & Algorithm Library"), fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("academy_settings_button")) {
                    Icon(Icons.Default.Settings, contentDescription = s.settings)
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(s.t("Khóa học (10 bài)", "Courses (10 lessons)")) }
                SegmentedButton(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(s.t("Thư viện Công thức", "Algorithms")) }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (activeTab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.t("Tiến độ khóa học", "Course Progress"), fontWeight = FontWeight.Bold)
                                Text(
                                    s.t("$completedCount / ${LearningCurriculum.lessons.size} bài", "$completedCount / ${LearningCurriculum.lessons.size} lessons"),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { completedCount / LearningCurriculum.lessons.size.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                items(LearningCurriculum.lessons, key = { it.id }) { lesson ->
                    val prog = progressMap[lesson.id]
                    val done = prog?.completed == true
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (done) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedLesson = lesson }
                            .testTag("lesson_card_${lesson.order}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            "Bài ${lesson.order}",
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text("${lesson.levelVi} · ${lesson.durationMinutes} phút", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (done) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Hoàn thành", tint = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            Text(lesson.titleVi, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(lesson.summaryVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (prog != null && prog.bestQuizScore > 0) {
                                Text(
                                    "Điểm trắc nghiệm cao nhất: ${prog.bestQuizScore}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val filteredFormulas = remember(formulaSearch, formulaCategory) {
                LearningCurriculum.formulas.filter { f ->
                    val okCat = formulaCategory == null || f.category == formulaCategory
                    val okQ = formulaSearch.isBlank() ||
                        f.name.contains(formulaSearch, ignoreCase = true) ||
                        f.notation.contains(formulaSearch, ignoreCase = true) ||
                        f.purposeVi.contains(formulaSearch, ignoreCase = true)
                    okCat && okQ
                }
            }

            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                OutlinedTextField(
                    value = formulaSearch,
                    onValueChange = { formulaSearch = it },
                    placeholder = { Text(s.t("Tìm công thức (Sune, T-Perm, Parity...)", "Search algorithms (Sune, T-Perm, Parity...)")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = formulaCategory == null,
                        onClick = { formulaCategory = null },
                        label = { Text(s.t("Tất cả", "All")) }
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = formulaCategory == cat,
                            onClick = { formulaCategory = if (formulaCategory == cat) null else cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredFormulas, key = { it.id }) { formula ->
                        val pract = progressMap[formula.id]?.practiceCount ?: 0L
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(formula.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            formula.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = formula.notation,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(formula.purposeVi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        s.t("Đã luyện: $pract lần · ${formula.difficultyVi}", "Practiced: $pract× · ${formula.difficultyVi}"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Button(
                                        onClick = {
                                            selectedFormula = formula
                                            onPracticeFormula(formula.id)
                                        }
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.t("Mô phỏng 3D", "3D Preview"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedFormula != null) {
        FormulaPreviewSheet(
            formula = selectedFormula!!,
            palette = palette,
            onDismiss = { selectedFormula = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonDetailView(
    lesson: LessonItem,
    existingProgress: LearningProgress?,
    palette: CubeColorPalette,
    onSubmitQuiz: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val demoMoves = remember(lesson) { Move.parseSequence(lesson.demoMoves) }
    var demoStep by remember(lesson) { mutableIntStateOf(0) }
    var demoPlaying by remember(lesson) { mutableStateOf(true) }
    val anim = remember { Animatable(0f) }

    LaunchedEffect(demoPlaying, demoStep) {
        if (demoPlaying && demoMoves.isNotEmpty()) {
            if (demoStep >= demoMoves.size) {
                delay(900L)
                demoStep = 0
            } else {
                anim.snapTo(0f)
                anim.animateTo(1f, tween(550))
                demoStep++
                anim.snapTo(0f)
                delay(220L)
            }
        }
    }

    val selectedAnswers = remember(lesson) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember(lesson) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Bài ${lesson.order}: ${lesson.titleVi}", maxLines = 1) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3D Live Demo Cube
            val demoState = remember(demoStep, demoMoves) {
                NxNCubeState.solved(3).applyMoves(demoMoves.take(demoStep))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                InteractiveNxN3DCube(
                    state = demoState,
                    palette = palette,
                    activeMove = demoMoves.getOrNull(demoStep),
                    animationProgress = anim.value
                )
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        "Minh họa: ${lesson.demoMoves}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                OutlinedButton(
                    onClick = { demoStep = 0; demoPlaying = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Chạy lại")
                }
            }

            // Theory Content Blocks
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Nội dung bài học", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    lesson.contentBlocksVi.forEach { block ->
                        Text(block, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            // Interactive Quiz
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Kiểm tra kiến thức", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    lesson.quiz.forEachIndexed { qIdx, q ->
                        Text("${qIdx + 1}. ${q.questionVi}", fontWeight = FontWeight.SemiBold)
                        q.optionsVi.forEachIndexed { optIdx, opt ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { if (!quizSubmitted) selectedAnswers[qIdx] = optIdx }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(
                                    selected = selectedAnswers[qIdx] == optIdx,
                                    onClick = { if (!quizSubmitted) selectedAnswers[qIdx] = optIdx }
                                )
                                Text(opt, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (quizSubmitted) {
                            val isRight = selectedAnswers[qIdx] == q.correctIndex
                            Text(
                                text = if (isRight) "Chính xác! ${q.explanationVi}" else "Chưa đúng. ${q.explanationVi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isRight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Button(
                        onClick = {
                            quizSubmitted = true
                            val correctCount = lesson.quiz.indices.count { selectedAnswers[it] == lesson.quiz[it].correctIndex }
                            val score = if (lesson.quiz.isEmpty()) 100L else (correctCount * 100L) / lesson.quiz.size
                            onSubmitQuiz(score)
                        },
                        enabled = selectedAnswers.size == lesson.quiz.size,
                        modifier = Modifier.fillMaxWidth().testTag("lesson_submit_quiz_button")
                    ) {
                        Text(if (existingProgress?.completed == true) "Nộp lại bài kiểm tra" else "Nộp bài & Hoàn thành")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormulaPreviewSheet(
    formula: FormulaItem,
    palette: CubeColorPalette,
    onDismiss: () -> Unit
) {
    val setupTokens = remember(formula) { formula.setupMoves.split(Regex("\\s+")).filter { it.isNotBlank() } }
    val execTokens = remember(formula) { formula.notation.split(Regex("\\s+")).filter { it.isNotBlank() } }
    var step by remember(formula) { mutableIntStateOf(0) }
    var playing by remember(formula) { mutableStateOf(true) }

    LaunchedEffect(playing, step, formula) {
        if (playing) {
            if (step >= execTokens.size) {
                delay(1000L)
                step = 0
            } else {
                delay(650L)
                step++
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(formula.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                formula.notation,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.primary
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                when (formula.puzzleId) {
                    "pyraminx" -> {
                        val s = PyraminxState.solved().applyMoves(setupTokens + execTokens.take(step))
                        InteractivePyraminx3DView(s, palette)
                    }
                    "skewb" -> {
                        val s = SkewbState.solved().applyMoves(setupTokens + execTokens.take(step))
                        InteractiveSkewb3DView(s, palette)
                    }
                    else -> {
                        val dim = when (formula.puzzleId) {
                            "cube_2x2" -> 2
                            "cube_4x4" -> 4
                            else -> 3
                        }
                        val allMoves = Move.parseSequence((setupTokens + execTokens.take(step)).joinToString(" "))
                        val active = execTokens.getOrNull(step)?.let { Move.parse(it) }
                        InteractiveNxN3DCube(
                            state = NxNCubeState.solved(dim).applyMoves(allMoves),
                            palette = palette,
                            activeMove = active
                        )
                    }
                }
            }
            Text("Bước $step / ${execTokens.size}: ${execTokens.getOrNull(step) ?: "Hoàn tất"}", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { playing = !playing }, modifier = Modifier.weight(1f)) {
                    Text(if (playing) "Tạm dừng" else "Phát tiếp")
                }
                OutlinedButton(onClick = { step = 0; playing = true }, modifier = Modifier.weight(1f)) {
                    Text("Chạy lại")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
