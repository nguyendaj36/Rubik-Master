package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.camera.CellAnalysisResult
import com.example.camera.FaceScanAnalysis
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.LocalPrefsState
import com.example.data.model.LearningProgress
import com.example.data.model.SavedCube
import com.example.data.model.SolveRecord
import com.example.data.model.UserSettings
import com.example.data.repository.RubikRepository
import com.example.domain.model.CubeColor
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.FaceId
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PuzzleCatalog
import com.example.domain.model.PuzzleInfo
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import com.example.domain.model.SolveMode
import com.example.domain.model.TurnMetric
import com.example.domain.solver.ChallengeDifficulty
import com.example.domain.solver.RubikSolverFacade
import com.example.domain.solver.ScrambleGenerator
import com.example.domain.solver.ScrambleResult
import com.example.domain.solver.SolveResult
import com.example.domain.solver.SolverOutcome
import com.example.domain.validation.CubeValidator
import com.example.domain.validation.ValidationError
import com.example.domain.validation.ValidationResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ChallengeMode(val code: String, val labelVi: String, val descVi: String) {
    SPEED("speed", "Thử thách Tốc độ", "Xáo trộn và bấm giờ thi đấu với giới hạn thời gian"),
    PRACTICE("practice", "Luyện tập Tự do", "Không áp lực thời gian, hỗ trợ gợi ý từng bước"),
    EXPERT("expert", "Chế độ Chuyên gia", "Không gợi ý, scramble chuẩn WCA đầy đủ"),
    RANDOM_MIX("mix", "Ngẫu nhiên Đa khối", "Tự động đổi ngẫu nhiên loại khối Rubik mỗi lượt")
}

sealed interface SolverUiState {
    data object Idle : SolverUiState
    data object Solving : SolverUiState
    data class Success(
        val result: SolveResult,
        val initialNxN: NxNCubeState? = null,
        val initialPyr: PyraminxState? = null,
        val initialSkewb: SkewbState? = null
    ) : SolverUiState
    data class Invalid(val errors: List<ValidationError>) : SolverUiState
    data class Error(val messageVi: String) : SolverUiState
}

data class EditorUiState(
    val selectedPuzzleId: String = "cube_3x3",
    val dimension: Int = 3,
    val nxnState: NxNCubeState = NxNCubeState.solved(3),
    val pyraminxState: PyraminxState = PyraminxState.solved(),
    val skewbState: SkewbState = SkewbState.solved(),
    val activeColor: CubeColor = CubeColor.WHITE,
    val solveMode: SolveMode = SolveMode.FAST,
    val metric: TurnMetric = TurnMetric.HTM,
    val validation: ValidationResult = ValidationResult(true),
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
    val lastSource: String = "manual"
) {
    val activePuzzleInfo: PuzzleInfo
        get() = PuzzleCatalog.findById(selectedPuzzleId)
}

data class ScanSessionUiState(
    val scannedFaces: Map<Int, List<CellAnalysisResult>> = emptyMap(),
    val activeFaceIndex: Int = 0,
    val latestAnalysis: FaceScanAnalysis? = null,
    val isTorchOn: Boolean = false
) {
    val completedFacesCount: Int get() = scannedFaces.size
}

data class ChallengeUiState(
    val puzzleId: String = "cube_3x3",
    val dimension: Int = 3,
    val difficulty: ChallengeDifficulty = ChallengeDifficulty.MEDIUM,
    val mode: ChallengeMode = ChallengeMode.SPEED,
    val useTimeLimit: Boolean = false,
    val timeLimitSec: Int = 60,
    val showScramble: Boolean = true,
    val allowHints: Boolean = true,
    val currentScramble: ScrambleResult? = null,
    val nxnState: NxNCubeState = NxNCubeState.solved(3),
    val pyraminxState: PyraminxState = PyraminxState.solved(),
    val skewbState: SkewbState = SkewbState.solved(),
    val hintLevel: Int = 0,
    val hintSolution: SolveResult? = null,
    val isLoadingHint: Boolean = false
)

class RubikMainViewModel(
    val userId: String,
    private val repository: RubikRepository,
    private val localPrefs: LocalPreferencesRepository
) : ViewModel() {

    val isGuest: Boolean get() = userId == GUEST_USER_ID

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val messages = _messages.asSharedFlow()

    val savedCubes: StateFlow<List<SavedCube>> = (if (isGuest) {
        localPrefs.guestSavedCubesFlow
    } else {
        repository.observeSavedCubes(userId)
    }).catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val solveRecords: StateFlow<List<SolveRecord>> = (if (isGuest) {
        localPrefs.guestSolveRecordsFlow
    } else {
        repository.observeSolveRecords(userId)
    }).catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learningProgress: StateFlow<Map<String, LearningProgress>> = (if (isGuest) {
        localPrefs.guestLearningProgressFlow
    } else {
        repository.observeLearningProgress(userId)
    }).map { list -> list.associateBy { it.lessonId.ifBlank { it.id } } }
        .catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val cloudSettings: StateFlow<UserSettings?> = (if (isGuest) {
        flowOf(null)
    } else {
        repository.observeUserSettings(userId)
    }).catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val localPrefsState: StateFlow<LocalPrefsState> = localPrefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LocalPrefsState())

    private val _editor = MutableStateFlow(EditorUiState())
    val editor: StateFlow<EditorUiState> = _editor.asStateFlow()

    private val _scanSession = MutableStateFlow(ScanSessionUiState())
    val scanSession: StateFlow<ScanSessionUiState> = _scanSession.asStateFlow()

    private val _solverState = MutableStateFlow<SolverUiState>(SolverUiState.Idle)
    val solverState: StateFlow<SolverUiState> = _solverState.asStateFlow()

    private val _challenge = MutableStateFlow(ChallengeUiState())
    val challenge: StateFlow<ChallengeUiState> = _challenge.asStateFlow()

    private var solveJob: Job? = null
    private var hintJob: Job? = null

    init {
        // Generate an initial scramble for the challenge screen
        generateNewChallenge()
        // Sync local metric preference on first load
        viewModelScope.launch {
            localPrefs.preferencesFlow.collect { prefs ->
                val metric = TurnMetric.entries.firstOrNull { it.code == prefs.preferredMetric } ?: TurnMetric.HTM
                _editor.update { it.copy(metric = metric) }
            }
        }
    }

    // --- Puzzle Selection & Manual Editing ---

    fun selectPuzzle(puzzleId: String, customDimension: Int? = null) {
        val info = PuzzleCatalog.findById(puzzleId)
        val dim = (customDimension ?: info.defaultDimension).coerceIn(info.minDimension, info.maxDimension)
        val defaultMode = info.supportedModes.firstOrNull() ?: SolveMode.FAST
        _editor.update { cur ->
            val newNxN = NxNCubeState.solved(dim)
            val newPyr = PyraminxState.solved()
            val newSkewb = SkewbState.solved()
            val v = validateForPuzzle(puzzleId, newNxN, newPyr, newSkewb)
            cur.copy(
                selectedPuzzleId = puzzleId,
                dimension = dim,
                nxnState = newNxN,
                pyraminxState = newPyr,
                skewbState = newSkewb,
                activeColor = if (puzzleId == "pyraminx") CubeColor.GREEN else CubeColor.WHITE,
                solveMode = defaultMode,
                validation = v,
                undoStack = emptyList(),
                redoStack = emptyList(),
                lastSource = "manual"
            )
        }
        _scanSession.value = ScanSessionUiState()
        _solverState.value = SolverUiState.Idle
    }

    fun setPaintColor(color: CubeColor) {
        _editor.update { it.copy(activeColor = color) }
    }

    fun setSolveMode(mode: SolveMode) {
        _editor.update { it.copy(solveMode = mode) }
    }

    fun setTurnMetric(metric: TurnMetric) {
        _editor.update { it.copy(metric = metric) }
    }

    fun paintSticker(faceIdx: Int, stickerIdx: Int) {
        _editor.update { cur ->
            val serializedBefore = serializeCurrent(cur)
            val updated = when (cur.selectedPuzzleId) {
                "pyraminx" -> {
                    val copy = cur.pyraminxState.copyState()
                    if (faceIdx in 0..3 && stickerIdx in 0..8) {
                        copy.faces[faceIdx][stickerIdx] = cur.activeColor
                    }
                    cur.copy(pyraminxState = copy)
                }
                "skewb" -> {
                    val copy = cur.skewbState.copyState()
                    if (faceIdx in 0..5 && stickerIdx in 0..4) {
                        copy.faces[faceIdx][stickerIdx] = cur.activeColor
                    }
                    cur.copy(skewbState = copy)
                }
                else -> {
                    val copy = cur.nxnState.copyState()
                    if (faceIdx in 0..5 && stickerIdx in 0 until cur.dimension * cur.dimension) {
                        copy.faces[faceIdx][stickerIdx] = cur.activeColor
                    }
                    cur.copy(nxnState = copy)
                }
            }
            val valRes = validateForPuzzle(updated.selectedPuzzleId, updated.nxnState, updated.pyraminxState, updated.skewbState)
            updated.copy(
                validation = valRes,
                undoStack = (cur.undoStack + serializedBefore).takeLast(30),
                redoStack = emptyList(),
                lastSource = "manual"
            )
        }
    }

    fun clearToBlankInput() {
        _editor.update { cur ->
            val prev = serializeCurrent(cur)
            val updated = when (cur.selectedPuzzleId) {
                "pyraminx" -> cur.copy(pyraminxState = PyraminxState.empty())
                "skewb" -> cur.copy(skewbState = SkewbState.empty())
                else -> cur.copy(nxnState = NxNCubeState.empty(cur.dimension))
            }
            updated.copy(
                validation = validateForPuzzle(updated.selectedPuzzleId, updated.nxnState, updated.pyraminxState, updated.skewbState),
                undoStack = (cur.undoStack + prev).takeLast(30),
                redoStack = emptyList()
            )
        }
    }

    fun resetToSolved() {
        _editor.update { cur ->
            val prev = serializeCurrent(cur)
            val updated = when (cur.selectedPuzzleId) {
                "pyraminx" -> cur.copy(pyraminxState = PyraminxState.solved())
                "skewb" -> cur.copy(skewbState = SkewbState.solved())
                else -> cur.copy(nxnState = NxNCubeState.solved(cur.dimension))
            }
            updated.copy(
                validation = validateForPuzzle(updated.selectedPuzzleId, updated.nxnState, updated.pyraminxState, updated.skewbState),
                undoStack = (cur.undoStack + prev).takeLast(30),
                redoStack = emptyList()
            )
        }
    }

    fun scrambleEditorCube() {
        _editor.update { cur ->
            val prev = serializeCurrent(cur)
            val updated = when (cur.selectedPuzzleId) {
                "pyraminx" -> cur.copy(pyraminxState = ScrambleGenerator.generateScrambledPyraminx(ChallengeDifficulty.MEDIUM).first)
                "skewb" -> cur.copy(skewbState = ScrambleGenerator.generateScrambledSkewb(ChallengeDifficulty.MEDIUM).first)
                else -> cur.copy(nxnState = ScrambleGenerator.generateScrambledNxN(cur.dimension, ChallengeDifficulty.MEDIUM).first)
            }
            updated.copy(
                validation = validateForPuzzle(updated.selectedPuzzleId, updated.nxnState, updated.pyraminxState, updated.skewbState),
                undoStack = (cur.undoStack + prev).takeLast(30),
                redoStack = emptyList()
            )
        }
    }

    fun undoEdit() {
        val cur = _editor.value
        val last = cur.undoStack.lastOrNull() ?: return
        val currentSer = serializeCurrent(cur)
        val restored = deserializeInto(cur, last) ?: return
        _editor.value = restored.copy(
            undoStack = cur.undoStack.dropLast(1),
            redoStack = (cur.redoStack + currentSer).takeLast(30),
            validation = validateForPuzzle(restored.selectedPuzzleId, restored.nxnState, restored.pyraminxState, restored.skewbState)
        )
    }

    fun redoEdit() {
        val cur = _editor.value
        val next = cur.redoStack.lastOrNull() ?: return
        val currentSer = serializeCurrent(cur)
        val restored = deserializeInto(cur, next) ?: return
        _editor.value = restored.copy(
            undoStack = (cur.undoStack + currentSer).takeLast(30),
            redoStack = cur.redoStack.dropLast(1),
            validation = validateForPuzzle(restored.selectedPuzzleId, restored.nxnState, restored.pyraminxState, restored.skewbState)
        )
    }

    // --- Camera Scan Management ---

    fun selectScanFace(faceIndex: Int) {
        _scanSession.update { it.copy(activeFaceIndex = faceIndex.coerceIn(0, 5)) }
    }

    fun updateLiveAnalysis(analysis: FaceScanAnalysis) {
        _scanSession.update { it.copy(latestAnalysis = analysis) }
    }

    fun captureCurrentFace(analysis: FaceScanAnalysis) {
        val faceIdx = _scanSession.value.activeFaceIndex
        val n = _editor.value.dimension
        if (analysis.cells.size != n * n) return

        _scanSession.update { cur ->
            val updatedMap = cur.scannedFaces.toMutableMap()
            updatedMap[faceIdx] = analysis.cells
            val nextUnscanned = (0 until 6).firstOrNull { it !in updatedMap } ?: faceIdx
            cur.copy(
                scannedFaces = updatedMap,
                activeFaceIndex = nextUnscanned,
                latestAnalysis = analysis
            )
        }

        // Apply scanned face directly to editor state & persist temporary scan
        _editor.update { cur ->
            val copy = cur.nxnState.copyState()
            for (i in 0 until n * n) {
                copy.faces[faceIdx][i] = analysis.cells[i].color
            }
            val valRes = CubeValidator.validateNxN(copy)
            cur.copy(
                nxnState = copy,
                validation = valRes,
                lastSource = "camera"
            )
        }
        viewModelScope.launch {
            localPrefs.saveTempScan(_editor.value.dimension, _editor.value.nxnState.serialize())
        }
        _messages.tryEmit("Đã chụp ${FaceId.entries[faceIdx].nameVi} (${_scanSession.value.completedFacesCount}/6 mặt)")
    }

    fun correctScannedCell(faceIdx: Int, cellIdx: Int, newColor: CubeColor) {
        _scanSession.update { cur ->
            val existing = cur.scannedFaces[faceIdx]?.toMutableList() ?: return@update cur
            if (cellIdx in existing.indices) {
                existing[cellIdx] = existing[cellIdx].copy(color = newColor, confidence = 1.0f)
            }
            val updated = cur.scannedFaces.toMutableMap()
            updated[faceIdx] = existing
            cur.copy(scannedFaces = updated)
        }
        _editor.update { cur ->
            val copy = cur.nxnState.copyState()
            if (faceIdx in 0..5 && cellIdx in 0 until cur.dimension * cur.dimension) {
                copy.faces[faceIdx][cellIdx] = newColor
            }
            cur.copy(nxnState = copy, validation = CubeValidator.validateNxN(copy))
        }
    }

    fun retakeFace(faceIdx: Int) {
        _scanSession.update { cur ->
            val updated = cur.scannedFaces.toMutableMap()
            updated.remove(faceIdx)
            cur.copy(scannedFaces = updated, activeFaceIndex = faceIdx)
        }
    }

    fun toggleTorch() {
        _scanSession.update { it.copy(isTorchOn = !it.isTorchOn) }
    }

    fun restoreTempScanIfAvailable() {
        val prefs = localPrefsState.value
        if (prefs.tempScanState.isBlank()) return
        val dim = prefs.tempScanDimension
        val restored = NxNCubeState.deserialize(dim, prefs.tempScanState) ?: return
        _editor.update { cur ->
            cur.copy(
                selectedPuzzleId = "cube_${dim}x${dim}",
                dimension = dim,
                nxnState = restored,
                validation = CubeValidator.validateNxN(restored),
                lastSource = "camera"
            )
        }
        _messages.tryEmit("Đã khôi phục phiên quét gần nhất (${dim}×${dim}).")
    }

    // --- Solving & Verification ---

    fun solveCurrentPuzzle(onNavigateToResult: () -> Unit = {}) {
        val cur = _editor.value
        solveJob?.cancel()
        _solverState.value = SolverUiState.Solving
        solveJob = viewModelScope.launch {
            val outcome = when (cur.selectedPuzzleId) {
                "pyraminx" -> RubikSolverFacade.solvePyraminx(cur.pyraminxState, cur.metric)
                "skewb" -> RubikSolverFacade.solveSkewb(cur.skewbState, cur.metric)
                "cube_2x2", "cube_3x3", "cube_4x4", "cube_5x5" ->
                    RubikSolverFacade.solveNxN(cur.nxnState, cur.solveMode, cur.metric)
                else -> SolverOutcome.Failed(
                    "${cur.activePuzzleInfo.name} hiện hỗ trợ xem mô hình 3D, xáo trộn và kiểm tra màu. Bộ giải tự động đang trong giai đoạn phát triển."
                )
            }
            when (outcome) {
                is SolverOutcome.Success -> {
                    _solverState.value = SolverUiState.Success(
                        result = outcome.result,
                        initialNxN = if (cur.selectedPuzzleId !in listOf("pyraminx", "skewb")) cur.nxnState.copyState() else null,
                        initialPyr = if (cur.selectedPuzzleId == "pyraminx") cur.pyraminxState.copyState() else null,
                        initialSkewb = if (cur.selectedPuzzleId == "skewb") cur.skewbState.copyState() else null
                    )
                    onNavigateToResult()
                }
                is SolverOutcome.InvalidInput -> {
                    _solverState.value = SolverUiState.Invalid(outcome.errors)
                    _messages.tryEmit(outcome.errors.firstOrNull()?.title ?: "Trạng thái Rubik không hợp lệ")
                }
                is SolverOutcome.Failed -> {
                    _solverState.value = SolverUiState.Error(outcome.messageVi)
                    _messages.tryEmit(outcome.messageVi)
                }
            }
        }
    }

    fun resolveFromCurrentStep(currentNxN: NxNCubeState) {
        _editor.update { cur ->
            cur.copy(
                nxnState = currentNxN.copyState(),
                validation = CubeValidator.validateNxN(currentNxN)
            )
        }
        solveCurrentPuzzle()
    }

    fun applyManualDeviationAndResolve(baseState: NxNCubeState, deviationMoveNotation: String) {
        val move = Move.parse(deviationMoveNotation, stage = "Lệch thực tế") ?: return
        val deviated = baseState.applyMove(move)
        _editor.update { cur ->
            cur.copy(
                nxnState = deviated,
                validation = CubeValidator.validateNxN(deviated)
            )
        }
        solveCurrentPuzzle()
        _messages.tryEmit("Đã cập nhật thao tác lệch ($deviationMoveNotation) và tính lại lộ trình mới.")
    }

    // --- Challenge Mode ---

    fun updateChallengeConfig(
        puzzleId: String = _challenge.value.puzzleId,
        dimension: Int = _challenge.value.dimension,
        difficulty: ChallengeDifficulty = _challenge.value.difficulty,
        mode: ChallengeMode = _challenge.value.mode,
        useTimeLimit: Boolean = _challenge.value.useTimeLimit,
        timeLimitSec: Int = _challenge.value.timeLimitSec,
        showScramble: Boolean = _challenge.value.showScramble,
        allowHints: Boolean = _challenge.value.allowHints
    ) {
        _challenge.update {
            it.copy(
                puzzleId = puzzleId,
                dimension = dimension,
                difficulty = difficulty,
                mode = mode,
                useTimeLimit = useTimeLimit,
                timeLimitSec = timeLimitSec,
                showScramble = showScramble,
                allowHints = allowHints
            )
        }
    }

    fun generateNewChallenge() {
        val cur = _challenge.value
        val actualPuzzleId = if (cur.mode == ChallengeMode.RANDOM_MIX) {
            listOf("cube_2x2", "cube_3x3", "cube_4x4", "pyraminx", "skewb").random()
        } else cur.puzzleId

        val actualDim = when (actualPuzzleId) {
            "cube_2x2" -> 2
            "cube_3x3" -> 3
            "cube_4x4" -> 4
            "cube_5x5" -> 5
            "pyraminx" -> 3
            "skewb" -> 2
            else -> cur.dimension.coerceIn(2, 10)
        }

        val (nxn, pyr, skewb, scramble) = when (actualPuzzleId) {
            "pyraminx" -> {
                val (st, sc) = ScrambleGenerator.generateScrambledPyraminx(cur.difficulty)
                Quadruple(NxNCubeState.solved(3), st, SkewbState.solved(), sc)
            }
            "skewb" -> {
                val (st, sc) = ScrambleGenerator.generateScrambledSkewb(cur.difficulty)
                Quadruple(NxNCubeState.solved(2), PyraminxState.solved(), st, sc)
            }
            else -> {
                val (st, sc) = ScrambleGenerator.generateScrambledNxN(actualDim, cur.difficulty)
                Quadruple(st, PyraminxState.solved(), SkewbState.solved(), sc)
            }
        }

        _challenge.update {
            it.copy(
                puzzleId = actualPuzzleId,
                dimension = actualDim,
                currentScramble = scramble,
                nxnState = nxn,
                pyraminxState = pyr,
                skewbState = skewb,
                hintLevel = 0,
                hintSolution = null,
                isLoadingHint = false
            )
        }
    }

    fun requestNextChallengeHint() {
        val cur = _challenge.value
        if (!cur.allowHints || cur.mode == ChallengeMode.EXPERT) return
        if (cur.hintSolution != null) {
            _challenge.update { it.copy(hintLevel = (it.hintLevel + 1).coerceAtMost(4)) }
            return
        }
        hintJob?.cancel()
        _challenge.update { it.copy(isLoadingHint = true) }
        hintJob = viewModelScope.launch {
            val outcome = when (cur.puzzleId) {
                "pyraminx" -> RubikSolverFacade.solvePyraminx(cur.pyraminxState, TurnMetric.HTM)
                "skewb" -> RubikSolverFacade.solveSkewb(cur.skewbState, TurnMetric.HTM)
                "cube_2x2", "cube_3x3", "cube_4x4", "cube_5x5" ->
                    RubikSolverFacade.solveNxN(cur.nxnState, SolveMode.FAST, TurnMetric.HTM)
                else -> SolverOutcome.Failed("Chưa hỗ trợ gợi ý cho khối lớn ≥6×6.")
            }
            if (outcome is SolverOutcome.Success) {
                _challenge.update {
                    it.copy(
                        hintSolution = outcome.result,
                        hintLevel = 1,
                        isLoadingHint = false
                    )
                }
            } else {
                _challenge.update { it.copy(isLoadingHint = false) }
                _messages.tryEmit("Không thể tạo gợi ý cho loại khối này.")
            }
        }
    }

    fun openChallengeInFullSolver(onNavigateToResult: () -> Unit) {
        val cur = _challenge.value
        _editor.update { ed ->
            ed.copy(
                selectedPuzzleId = cur.puzzleId,
                dimension = cur.dimension,
                nxnState = cur.nxnState,
                pyraminxState = cur.pyraminxState,
                skewbState = cur.skewbState,
                validation = validateForPuzzle(cur.puzzleId, cur.nxnState, cur.pyraminxState, cur.skewbState)
            )
        }
        solveCurrentPuzzle(onNavigateToResult)
    }

    // --- Cloud & Local Persistence ---

    fun saveCurrentSolutionToCloud(name: String, result: SolveResult) {
        val ed = _editor.value
        val stateStr = serializeCurrent(ed)
        viewModelScope.launch {
            val cube = SavedCube(
                name = name.ifBlank { "${ed.activePuzzleInfo.name} (${result.htmCount} bước)" },
                puzzleId = ed.selectedPuzzleId,
                dimension = ed.dimension.toLong(),
                stateString = stateStr,
                source = ed.lastSource,
                solutionMoves = result.notationString(),
                solveMode = ed.solveMode.code,
                metric = ed.metric.code,
                moveCount = result.moveCountFor(ed.metric).toLong(),
                isFavorite = false,
                isVerified = result.isSolutionVerified
            )
            val saveRes = if (isGuest) localPrefs.saveGuestCube(cube) else repository.saveCube(cube)
            saveRes
                .onSuccess {
                    _messages.tryEmit(
                        if (isGuest) "Đã lưu cấu hình Rubik vào bộ nhớ máy."
                        else "Đã lưu cấu hình Rubik vào đám mây."
                    )
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Lỗi khi lưu cấu hình") }
        }
    }

    fun loadSavedCube(cube: SavedCube, onLoaded: () -> Unit) {
        val dim = cube.dimension.toInt().coerceIn(2, 10)
        val pid = cube.puzzleId
        val nxn = if (pid !in listOf("pyraminx", "skewb")) {
            NxNCubeState.deserialize(dim, cube.stateString) ?: NxNCubeState.solved(dim)
        } else NxNCubeState.solved(3)
        val pyr = if (pid == "pyraminx") PyraminxState.deserialize(cube.stateString) ?: PyraminxState.solved()
        else PyraminxState.solved()
        val sk = if (pid == "skewb") SkewbState.deserialize(cube.stateString) ?: SkewbState.solved()
        else SkewbState.solved()

        _editor.update {
            it.copy(
                selectedPuzzleId = pid,
                dimension = dim,
                nxnState = nxn,
                pyraminxState = pyr,
                skewbState = sk,
                validation = validateForPuzzle(pid, nxn, pyr, sk),
                lastSource = cube.source
            )
        }
        if (cube.solutionMoves.isNotBlank()) {
            val moves = Move.parseSequence(cube.solutionMoves)
            val metric = TurnMetric.entries.firstOrNull { it.code == cube.metric } ?: TurnMetric.HTM
            _solverState.value = SolverUiState.Success(
                result = SolveResult(
                    puzzleId = pid,
                    dimension = dim,
                    moves = moves,
                    stages = emptyList(),
                    htmCount = moves.size,
                    qtmCount = moves.sumOf { it.qtmCost() },
                    stmCount = moves.size,
                    computeTimeMs = 0L,
                    algorithmName = "Đã lưu từ lịch sử",
                    metricUsed = metric,
                    optimalityLabel = "Đã kiểm chứng trước đó",
                    isProvenOptimal = false,
                    isInputValidated = true,
                    isSolutionVerified = cube.isVerified
                ),
                initialNxN = if (pid !in listOf("pyraminx", "skewb")) nxn else null,
                initialPyr = if (pid == "pyraminx") pyr else null,
                initialSkewb = if (pid == "skewb") sk else null
            )
        }
        onLoaded()
    }

    fun toggleSavedCubeFavorite(cube: SavedCube) {
        viewModelScope.launch {
            val res = if (isGuest) {
                localPrefs.updateGuestCubeMeta(cube.id, cube.name, !cube.isFavorite)
            } else {
                repository.updateSavedCubeMeta(cube.id, cube.name, !cube.isFavorite)
            }
            res.onFailure { _messages.tryEmit("Không thể cập nhật trạng thái yêu thích") }
        }
    }

    fun renameSavedCube(cube: SavedCube, newName: String) {
        viewModelScope.launch {
            val res = if (isGuest) {
                localPrefs.updateGuestCubeMeta(cube.id, newName, cube.isFavorite)
            } else {
                repository.updateSavedCubeMeta(cube.id, newName, cube.isFavorite)
            }
            res
                .onSuccess { _messages.tryEmit("Đã đổi tên thành \"$newName\"") }
                .onFailure { _messages.tryEmit("Không thể đổi tên") }
        }
    }

    fun deleteSavedCube(cubeId: String) {
        viewModelScope.launch {
            val res = if (isGuest) {
                localPrefs.deleteGuestCube(cubeId)
            } else {
                repository.deleteSavedCube(cubeId)
            }
            res
                .onSuccess { _messages.tryEmit("Đã xóa Rubik khỏi lịch sử") }
                .onFailure { _messages.tryEmit("Lỗi khi xóa") }
        }
    }

    fun recordSolveTime(
        puzzleId: String,
        dimension: Int,
        scramble: String,
        durationMs: Long,
        inspectionUsedMs: Long,
        mode: String,
        difficulty: String,
        penalty: String = "none",
        completed: Boolean = true
    ) {
        viewModelScope.launch {
            val rec = SolveRecord(
                puzzleId = puzzleId,
                dimension = dimension.toLong(),
                scramble = scramble,
                durationMs = durationMs,
                inspectionUsedMs = inspectionUsedMs,
                mode = mode,
                difficulty = difficulty,
                penalty = penalty,
                completed = completed
            )
            val res = if (isGuest) localPrefs.addGuestSolveRecord(rec) else repository.addSolveRecord(rec)
            res.onFailure {
                if (!isGuest) _messages.tryEmit("Không thể đồng bộ kết quả lên đám mây")
            }
        }
    }

    fun updateSolveRecordPenalty(record: SolveRecord, newPenalty: String) {
        viewModelScope.launch {
            if (isGuest) {
                localPrefs.updateGuestSolveRecord(record.id, newPenalty, record.isFavorite)
            } else {
                repository.updateSolveRecord(record.id, newPenalty, record.isFavorite)
            }
        }
    }

    fun toggleSolveRecordFavorite(record: SolveRecord) {
        viewModelScope.launch {
            if (isGuest) {
                localPrefs.updateGuestSolveRecord(record.id, record.penalty, !record.isFavorite)
            } else {
                repository.updateSolveRecord(record.id, record.penalty, !record.isFavorite)
            }
        }
    }

    fun deleteSolveRecord(recordId: String) {
        viewModelScope.launch {
            if (isGuest) {
                localPrefs.deleteGuestSolveRecord(recordId)
            } else {
                repository.deleteSolveRecord(recordId)
            }
        }
    }

    fun saveLessonQuizProgress(lessonId: String, completed: Boolean, scorePercent: Long) {
        val current = learningProgress.value[lessonId]
        val newPracticeCount = (current?.practiceCount ?: 0L) + 1L
        val bestScore = maxOf(current?.bestQuizScore ?: 0L, scorePercent)
        val isDone = (current?.completed == true) || completed
        viewModelScope.launch {
            val res = if (isGuest) {
                localPrefs.upsertGuestLearningProgress(lessonId, isDone, newPracticeCount, bestScore)
            } else {
                repository.upsertLearningProgress(lessonId, isDone, newPracticeCount, bestScore)
            }
            res
                .onSuccess { _messages.tryEmit("Đã lưu tiến độ học tập ($bestScore%)") }
                .onFailure { _messages.tryEmit("Lỗi lưu tiến độ học tập") }
        }
    }

    fun incrementFormulaPractice(formulaId: String) {
        val current = learningProgress.value[formulaId]
        val newPracticeCount = (current?.practiceCount ?: 0L) + 1L
        val done = (current?.completed == true) || newPracticeCount >= 3L
        val score = current?.bestQuizScore ?: 100L
        viewModelScope.launch {
            if (isGuest) {
                localPrefs.upsertGuestLearningProgress(formulaId, done, newPracticeCount, score)
            } else {
                repository.upsertLearningProgress(
                    lessonId = formulaId,
                    completed = done,
                    practiceCount = newPracticeCount,
                    bestQuizScore = score
                )
            }
        }
    }

    // --- Settings & Backup ---

    private val isEn: Boolean get() = localPrefsState.value.language == "en"
    private fun msg(vi: String, en: String): String = if (isEn) en else vi

    fun updateLanguage(language: String) {
        viewModelScope.launch {
            localPrefs.setLanguage(language)
            _messages.tryEmit(
                if (language == "en") "Language switched to English." else "Đã chuyển ngôn ngữ sang Tiếng Việt."
            )
        }
    }

    fun updateThemeMode(mode: String) {
        viewModelScope.launch { localPrefs.setThemeMode(mode) }
    }

    fun updateAccentTheme(accentTheme: String) {
        viewModelScope.launch { localPrefs.setAccentTheme(accentTheme) }
    }

    fun updateCustomPalette(palette: CubeColorPalette) {
        viewModelScope.launch {
            localPrefs.setColorPalette(palette)
            _messages.tryEmit(msg("Đã cập nhật bảng màu hiển thị Rubik.", "Cube color palette updated."))
        }
    }

    fun updatePreferences(
        inspectionSeconds: Int,
        preferredMetric: String,
        syncEnabled: Boolean,
        targetTimeMs: Long
    ) {
        viewModelScope.launch {
            localPrefs.updateLocalSettings(inspectionSeconds, preferredMetric, syncEnabled, targetTimeMs)
            if (syncEnabled && !isGuest) {
                repository.saveUserSettings(
                    UserSettings(
                        syncEnabled = syncEnabled,
                        inspectionSeconds = inspectionSeconds.toLong(),
                        preferredMetric = preferredMetric,
                        targetTimeMs = targetTimeMs
                    )
                )
            }
            _messages.tryEmit(msg("Đã lưu cài đặt.", "Settings saved."))
        }
    }

    fun buildBackupJson(): String = repository.exportBackupJson(savedCubes.value, solveRecords.value)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val res = if (isGuest) {
                localPrefs.importGuestBackupJson(rawJson)
            } else {
                repository.importBackupJson(rawJson)
            }
            res
                .onSuccess { count ->
                    _messages.tryEmit(
                        msg("Đã khôi phục $count mục từ bản sao lưu JSON.", "Restored $count items from JSON backup.")
                    )
                }
                .onFailure {
                    _messages.tryEmit(msg("File sao lưu JSON không hợp lệ.", "Invalid JSON backup file."))
                }
        }
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    // --- Helpers ---

    private fun validateForPuzzle(
        puzzleId: String,
        nxn: NxNCubeState,
        pyr: PyraminxState,
        skewb: SkewbState
    ): ValidationResult = when (puzzleId) {
        "pyraminx" -> CubeValidator.validatePyraminx(pyr)
        "skewb" -> CubeValidator.validateSkewb(skewb)
        else -> CubeValidator.validateNxN(nxn)
    }

    private fun serializeCurrent(ed: EditorUiState): String = when (ed.selectedPuzzleId) {
        "pyraminx" -> ed.pyraminxState.serialize()
        "skewb" -> ed.skewbState.serialize()
        else -> ed.nxnState.serialize()
    }

    private fun deserializeInto(ed: EditorUiState, raw: String): EditorUiState? = when (ed.selectedPuzzleId) {
        "pyraminx" -> PyraminxState.deserialize(raw)?.let { ed.copy(pyraminxState = it) }
        "skewb" -> SkewbState.deserialize(raw)?.let { ed.copy(skewbState = it) }
        else -> NxNCubeState.deserialize(ed.dimension, raw)?.let { ed.copy(nxnState = it) }
    }

    private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(
        private val userId: String,
        private val repository: RubikRepository,
        private val localPrefs: LocalPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RubikMainViewModel(userId, repository, localPrefs) as T
        }
    }

    companion object {
        const val GUEST_USER_ID = "__guest_local__"
    }
}
