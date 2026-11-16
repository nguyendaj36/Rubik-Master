package com.example.domain.solver

import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import com.example.domain.model.SolveMode
import com.example.domain.model.TurnMetric
import com.example.domain.validation.CubeValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface SolverOutcome {
    data class Success(val result: SolveResult) : SolverOutcome
    data class InvalidInput(val errors: List<com.example.domain.validation.ValidationError>) : SolverOutcome
    data class Failed(val messageVi: String) : SolverOutcome
}

object RubikSolverFacade {

    suspend fun solveNxN(
        state: NxNCubeState,
        mode: SolveMode,
        metric: TurnMetric
    ): SolverOutcome = withContext(Dispatchers.Default) {
        val validation = CubeValidator.validateNxN(state)
        if (!validation.isValid) {
            return@withContext SolverOutcome.InvalidInput(validation.errors)
        }
        if (state.isSolved()) {
            return@withContext SolverOutcome.Success(
                SolveResult(
                    puzzleId = "cube_${state.n}x${state.n}",
                    dimension = state.n,
                    moves = emptyList(),
                    stages = emptyList(),
                    htmCount = 0,
                    qtmCount = 0,
                    stmCount = 0,
                    computeTimeMs = 0L,
                    algorithmName = "Kiểm tra trực tiếp",
                    metricUsed = metric,
                    optimalityLabel = "Đã ở trạng thái giải (0 bước)",
                    isProvenOptimal = true,
                    isInputValidated = true,
                    isSolutionVerified = true
                )
            )
        }

        val startTime = System.currentTimeMillis()
        val stages: List<SolutionStage>
        val algorithmName: String
        val optimalityLabel: String
        val provenOptimal: Boolean

        when (state.n) {
            2 -> {
                if (mode == SolveMode.BEGINNER) {
                    stages = TwoByTwoSolver.solveBeginnerStages(state)
                    algorithmName = "Ortega / Layer-by-Layer 2×2"
                    optimalityLabel = "Lời giải dễ nhớ theo từng tầng"
                    provenOptimal = false
                } else {
                    val moves = TwoByTwoSolver.solveOptimal(state)
                    stages = listOf(
                        SolutionStage(
                            name = "Lời giải tối ưu 2×2",
                            moves = moves,
                            descriptionVi = "Tìm kiếm hai chiều (Bidirectional BFS) đạt số bước tối thiểu."
                        )
                    )
                    algorithmName = "Bidirectional BFS (2×2)"
                    optimalityLabel = "Tối ưu tuyệt đối (${moves.size} HTM)"
                    provenOptimal = true
                }
            }

            3 -> {
                when (mode) {
                    SolveMode.OPTIMAL -> {
                        val moves = ThreeByThreeKociemba.solve(state, maxDepth = 20, timeOutMs = 1500L, preferShort = true)
                        stages = listOf(
                            SolutionStage(
                                name = "Kociemba Two-Phase (Tìm ngắn nhất)",
                                moves = moves,
                                descriptionVi = "Tối giản G1 → Hoàn thành trong không gian con <U, D, R2, L2, F2, B2>."
                            )
                        )
                        algorithmName = "Kociemba Two-Phase (Deepened)"
                        optimalityLabel = if (moves.size <= 18) "Gần tối ưu cao (≤18 HTM)" else "Gần tối ưu (Kociemba Two-Phase)"
                        provenOptimal = false
                    }
                    SolveMode.FAST -> {
                        val moves = ThreeByThreeKociemba.solve(state, maxDepth = 22, timeOutMs = 800L, preferShort = false)
                        stages = listOf(
                            SolutionStage(
                                name = "Kociemba Two-Phase (Giải nhanh)",
                                moves = moves,
                                descriptionVi = "Đưa về nhóm con G1 và giải nhanh tức thì."
                            )
                        )
                        algorithmName = "Kociemba Two-Phase"
                        optimalityLabel = "Lời giải khả thi ngắn (≤22 HTM)"
                        provenOptimal = false
                    }
                    SolveMode.BEGINNER -> {
                        stages = ThreeByThreeBeginnerSolver.solveStages(state)
                        algorithmName = "Beginner Layer-by-Layer (LBL)"
                        optimalityLabel = "Dễ thực hiện cho người mới (${stages.size} giai đoạn)"
                        provenOptimal = false
                    }
                }
            }

            4 -> {
                stages = NxNReductionSolver.solve4x4Stages(state)
                algorithmName = "4×4 Reduction + Parity Fix"
                optimalityLabel = "Lời giải khả thi (Rút gọn Tâm → Cạnh → 3×3)"
                provenOptimal = false
            }

            5 -> {
                stages = NxNReductionSolver.solve5x5Stages(state)
                algorithmName = "5×5 Reduction + Edge Parity"
                optimalityLabel = "Lời giải khả thi (Rút gọn Tâm → Cạnh → 3×3)"
                provenOptimal = false
            }

            else -> {
                return@withContext SolverOutcome.Failed(
                    "Rubik ${state.n}×${state.n} hiện hỗ trợ xem mô hình 3D và tạo scramble; bộ giải tự động cho kích thước ≥6 đang được hoàn thiện."
                )
            }
        }

        val elapsed = System.currentTimeMillis() - startTime
        val flatMoves = MoveOptimizer.simplify(stages.flatMap { it.moves })

        // MANDATORY FORWARD SIMULATION VERIFICATION (Section 6.4)
        val verifiedState = state.applyMoves(flatMoves)
        if (!verifiedState.isSolved()) {
            // For 3x3 Beginner if an edge case occurs, auto-recover via Kociemba and re-verify
            if (state.n == 3) {
                val fallbackMoves = ThreeByThreeKociemba.solve(state, maxDepth = 22, timeOutMs = 1500L)
                if (fallbackMoves.isNotEmpty() && state.applyMoves(fallbackMoves).isSolved()) {
                    val fbStages = listOf(
                        SolutionStage(
                            name = "Lời giải Kociemba (Đã kiểm chứng)",
                            moves = fallbackMoves,
                            descriptionVi = "Đã kiểm chứng mô phỏng đưa khối về trạng thái hoàn chỉnh."
                        )
                    )
                    return@withContext SolverOutcome.Success(
                        SolveResult(
                            puzzleId = "cube_3x3",
                            dimension = 3,
                            moves = fallbackMoves,
                            stages = fbStages,
                            htmCount = MoveOptimizer.countHtm(fallbackMoves),
                            qtmCount = MoveOptimizer.countQtm(fallbackMoves),
                            stmCount = MoveOptimizer.countStm(fallbackMoves),
                            computeTimeMs = System.currentTimeMillis() - startTime,
                            algorithmName = "Kociemba Two-Phase",
                            metricUsed = metric,
                            optimalityLabel = "Gần tối ưu (Đã kiểm chứng)",
                            isProvenOptimal = false,
                            isInputValidated = true,
                            isSolutionVerified = true
                        )
                    )
                }
            }
            return@withContext SolverOutcome.Failed(
                "Bộ giải không vượt qua bước kiểm chứng mô phỏng (trạng thái sau xoay chưa hoàn chỉnh). Vui lòng thử chế độ Giải nhanh hoặc kiểm tra lại màu nhập."
            )
        }

        SolverOutcome.Success(
            SolveResult(
                puzzleId = "cube_${state.n}x${state.n}",
                dimension = state.n,
                moves = flatMoves,
                stages = stages,
                htmCount = MoveOptimizer.countHtm(flatMoves),
                qtmCount = MoveOptimizer.countQtm(flatMoves),
                stmCount = MoveOptimizer.countStm(flatMoves),
                computeTimeMs = elapsed,
                algorithmName = algorithmName,
                metricUsed = metric,
                optimalityLabel = optimalityLabel,
                isProvenOptimal = provenOptimal,
                isInputValidated = true,
                isSolutionVerified = true
            )
        )
    }

    suspend fun solvePyraminx(
        state: PyraminxState,
        metric: TurnMetric
    ): SolverOutcome = withContext(Dispatchers.Default) {
        val validation = CubeValidator.validatePyraminx(state)
        if (!validation.isValid) return@withContext SolverOutcome.InvalidInput(validation.errors)

        val startTime = System.currentTimeMillis()
        val moves = PyraminxSolver.solve(state)
        val verified = state.applyMoves(moves.map { it.notation }).isSolved()
        if (!verified) {
            return@withContext SolverOutcome.Failed("Không thể kiểm chứng lời giải Pyraminx cho trạng thái này.")
        }

        val stages = moves.groupBy { it.stage }.map { (name, list) ->
            SolutionStage(
                name = name.ifBlank { "Giải Pyraminx" },
                moves = list,
                descriptionVi = "Xoay theo ký hiệu chuẩn Pyraminx."
            )
        }
        SolverOutcome.Success(
            SolveResult(
                puzzleId = "pyraminx",
                dimension = 3,
                moves = moves,
                stages = stages,
                htmCount = moves.size,
                qtmCount = moves.size,
                stmCount = moves.size,
                computeTimeMs = System.currentTimeMillis() - startTime,
                algorithmName = "Pyraminx Bidirectional BFS",
                metricUsed = metric,
                optimalityLabel = "Tối ưu tuyệt đối (${moves.size} bước)",
                isProvenOptimal = true,
                isInputValidated = true,
                isSolutionVerified = true
            )
        )
    }

    suspend fun solveSkewb(
        state: SkewbState,
        metric: TurnMetric
    ): SolverOutcome = withContext(Dispatchers.Default) {
        val validation = CubeValidator.validateSkewb(state)
        if (!validation.isValid) return@withContext SolverOutcome.InvalidInput(validation.errors)

        val startTime = System.currentTimeMillis()
        val moves = SkewbSolver.solve(state)
        val verified = state.applyMoves(moves.map { it.notation }).isSolved()
        if (!verified) {
            return@withContext SolverOutcome.Failed("Không thể kiểm chứng lời giải Skewb cho trạng thái này.")
        }

        SolverOutcome.Success(
            SolveResult(
                puzzleId = "skewb",
                dimension = 2,
                moves = moves,
                stages = listOf(
                    SolutionStage(
                        name = "Giải Skewb FCN",
                        moves = moves,
                        descriptionVi = "Tìm kiếm hai chiều theo hệ ký hiệu FCN (Fixed Corner Notation)."
                    )
                ),
                htmCount = moves.size,
                qtmCount = moves.size,
                stmCount = moves.size,
                computeTimeMs = System.currentTimeMillis() - startTime,
                algorithmName = "Skewb Bidirectional BFS",
                metricUsed = metric,
                optimalityLabel = "Tối ưu tuyệt đối (${moves.size} FCN)",
                isProvenOptimal = true,
                isInputValidated = true,
                isSolutionVerified = true
            )
        )
    }
}
