package com.example.domain.solver

import com.example.domain.model.CubeColor
import com.example.domain.model.FaceId
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.PriorityQueue

/**
 * Reduction solver for 4x4x4 and 5x5x5 cubes:
 * 1. Solve all 6 centers (using center-safe slice commutators & greedy A* center builder).
 * 2. Pair all 12 edges (using slice-flip-slice-back + 2-edge swap + 5x5 edge flip parity).
 * 3. Reduce to 3x3x3, fix 4x4 OLL/PLL parities if detected, and finish via ThreeByThreeKociemba!
 */
object NxNReductionSolver {

    suspend fun solve4x4Stages(initial: NxNCubeState): List<SolutionStage> {
        require(initial.n == 4)
        if (initial.isSolved()) return emptyList()

        var cur = initial.copyState()
        val stages = mutableListOf<SolutionStage>()

        // 1. Solve 6 Centers
        val centerMoves = solveCenters4x4(cur)
        cur = cur.applyMoves(centerMoves)
        val simpCenters = MoveOptimizer.simplify(centerMoves)
        if (simpCenters.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 1: Gom 6 mặt tâm 4×4",
                    moves = simpCenters.map { it.copy(stage = "Giải tâm") },
                    descriptionVi = "Đưa 24 viên tâm động về đúng 6 mặt đối xứng (Trắng-Vàng, Đỏ-Cam, Xanh lá-Xanh dương)."
                )
            )
        }

        // 2. Pair 12 Edges
        val edgeMoves = pairEdges4x4(cur)
        cur = cur.applyMoves(edgeMoves)
        val simpEdges = MoveOptimizer.simplify(edgeMoves)
        if (simpEdges.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 2: Ghép 12 cặp cạnh",
                    moves = simpEdges.map { it.copy(stage = "Ghép cạnh") },
                    descriptionVi = "Ghép đôi 24 viên cạnh lẻ thành 12 cạnh đồng nhất bằng kỹ thuật Slice-Flip-Slice."
                )
            )
        }

        // 3. Extract 3x3 reduction and check OLL / PLL Parity
        val parityMoves = mutableListOf<Move>()
        val ollParityAlg = Move.parseSequence("Rw2 B2 U2 Lw U2 Rw' U2 Rw U2 F2 Rw F2 Lw' B2 Rw2")
        val pllParityAlg = Move.parseSequence("2R2 U2 2R2 Uw2 2R2 Uw2")

        // Check OLL parity (edge orientation sum on reduced 3x3)
        var reduced = extractReduced3x3(cur)
        if (edgeOrientationSum(reduced) % 2 != 0) {
            cur = cur.applyMoves(ollParityAlg)
            parityMoves.addAll(ollParityAlg)
            reduced = extractReduced3x3(cur)
        }
        // Check PLL parity (corner permutation parity != edge permutation parity)
        if (hasPllParity(reduced)) {
            cur = cur.applyMoves(pllParityAlg)
            parityMoves.addAll(pllParityAlg)
            reduced = extractReduced3x3(cur)
        }
        val simpParity = MoveOptimizer.simplify(parityMoves)
        if (simpParity.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 3: Xử lý Parity đặc biệt 4×4",
                    moves = simpParity.map { it.copy(stage = "Xử lý Parity") },
                    descriptionVi = "Khắc phục lỗi lật 1 cạnh (OLL Parity) hoặc hoán đổi 2 cạnh (PLL Parity) chỉ có trên Rubik chẵn."
                )
            )
        }

        // 4. Solve reduced 3x3 via Kociemba
        val phase3Moves = ThreeByThreeKociemba.solve(reduced, maxDepth = 22, timeOutMs = 1200L)
        if (phase3Moves.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 4: Giải như Rubik 3×3",
                    moves = phase3Moves.map { it.copy(stage = "Giải 3×3") },
                    descriptionVi = "Các tâm và cạnh đã ghép xong, xoay tầng ngoài giống hoàn toàn Rubik 3×3."
                )
            )
        }
        return stages
    }

    suspend fun solve5x5Stages(initial: NxNCubeState): List<SolutionStage> {
        require(initial.n == 5)
        if (initial.isSolved()) return emptyList()

        var cur = initial.copyState()
        val stages = mutableListOf<SolutionStage>()

        // 1. Solve 6 Centers (fixed center color on each face dictates the target!)
        val centerMoves = solveCenters5x5(cur)
        cur = cur.applyMoves(centerMoves)
        val simpCenters = MoveOptimizer.simplify(centerMoves)
        if (simpCenters.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 1: Giải 6 tâm 3×3 ở giữa",
                    moves = simpCenters.map { it.copy(stage = "Giải tâm 5×5") },
                    descriptionVi = "Gom các viên tâm chữ thập (+) và tâm chéo (×) quanh 6 viên tâm cố định."
                )
            )
        }

        // 2. Pair 12 Edge Triplets (midge + 2 wings)
        val edgeMoves = pairEdges5x5(cur)
        cur = cur.applyMoves(edgeMoves)
        val simpEdges = MoveOptimizer.simplify(edgeMoves)
        if (simpEdges.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 2: Ghép 12 bộ cạnh 3 viên",
                    moves = simpEdges.map { it.copy(stage = "Ghép cạnh 5×5") },
                    descriptionVi = "Ghép các viên cạnh cánh (wings) khớp với viên cạnh giữa (midge) và xử lý lật cạnh."
                )
            )
        }

        // 3. Solve as 3x3
        val reduced = extractReduced3x3From5x5(cur)
        val phase3Moves = ThreeByThreeKociemba.solve(reduced, maxDepth = 22, timeOutMs = 1200L)
        if (phase3Moves.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Giai đoạn 3: Giải như Rubik 3×3",
                    moves = phase3Moves.map { it.copy(stage = "Giải 3×3") },
                    descriptionVi = "Khối 5×5 đã được rút gọn hoàn chỉnh về trạng thái 3×3."
                )
            )
        }
        return stages
    }

    // --- 4x4 Center Solver ---
    private suspend fun solveCenters4x4(start: NxNCubeState): List<Move> {
        var cur = start.copyState()
        val allMoves = mutableListOf<Move>()
        val targetColors = arrayOf(
            CubeColor.WHITE, CubeColor.RED, CubeColor.GREEN,
            CubeColor.YELLOW, CubeColor.ORANGE, CubeColor.BLUE
        )
        // Solve centers in order: U(0), D(3), F(2), R(1), B(5), L(4)
        val solveOrder = listOf(0, 3, 2, 1, 5, 4)

        val wideAndOuter = listOf(
            "Rw", "Rw'", "Rw2", "Lw", "Lw'", "Lw2",
            "Fw", "Fw'", "Fw2", "Bw", "Bw'", "Bw2",
            "Uw", "Uw'", "Uw2", "Dw", "Dw'", "Dw2",
            "U", "U'", "U2", "D", "D'", "D2",
            "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2"
        ).mapNotNull { Move.parse(it) }

        val centerCoords = listOf(1 to 1, 1 to 2, 2 to 2, 2 to 1)

        // First solve U(0) and D(3) via piece-by-piece commutator or greedy search
        val solvedFaces = mutableSetOf<Int>()
        for (faceIdx in solveOrder) {
            val targetColor = targetColors[faceIdx]
            var guard = 0
            while (!isCenterSolved(cur, faceIdx, targetColor) && guard < 16) {
                currentCoroutineContext().ensureActive()
                guard++
                val step = findBestCenterStep(cur, faceIdx, targetColor, solvedFaces, centerCoords, wideAndOuter)
                if (step.isNotEmpty()) {
                    cur = cur.applyMoves(step)
                    allMoves.addAll(step)
                } else {
                    break
                }
            }
            if (isCenterSolved(cur, faceIdx, targetColor)) {
                solvedFaces.add(faceIdx)
            }
        }
        return allMoves
    }

    private fun isCenterSolved(s: NxNCubeState, faceIdx: Int, color: CubeColor): Boolean {
        val c1 = s.n / 2 - 1
        val c2 = s.n / 2
        return if (s.n == 4) {
            s.get(faceIdx, 1, 1) == color && s.get(faceIdx, 1, 2) == color &&
                s.get(faceIdx, 2, 1) == color && s.get(faceIdx, 2, 2) == color
        } else {
            (1..3).all { r -> (1..3).all { c -> s.get(faceIdx, r, c) == color } }
        }
    }

    private suspend fun findBestCenterStep(
        state: NxNCubeState,
        targetFace: Int,
        targetColor: CubeColor,
        lockedFaces: Set<Int>,
        centerCoords: List<Pair<Int, Int>>,
        moves: List<Move>
    ): List<Move> {
        val baseCount = centerCoords.count { (r, c) -> state.get(targetFace, r, c) == targetColor }

        // 1. Short BFS (depth 1-2 for first face, or 1-3 for subsequent faces) preserving lockedFaces
        data class Node(val s: NxNCubeState, val path: List<Move>)
        val q = java.util.ArrayDeque<Node>()
        q.add(Node(state, emptyList()))
        val visited = HashSet<String>(512)
        visited.add(centerSignature(state, targetColor, lockedFaces))

        val maxDirectDepth = if (lockedFaces.isEmpty()) 2 else 3
        val usefulMoves = moves

        var nodesExplored = 0
        while (q.isNotEmpty() && nodesExplored < 1500) {
            currentCoroutineContext().ensureActive()
            val (cur, path) = q.poll()!!
            nodesExplored++
            if (path.size >= maxDirectDepth) continue
            val last = path.lastOrNull()
            for (m in usefulMoves) {
                if (last != null && m.baseFace == last.baseFace && m.layerDepth == last.layerDepth) continue
                val nxt = cur.applyMove(m)
                val preserves = lockedFaces.all { lf ->
                    val lc = if (state.n == 5) state.get(lf, 2, 2) else FaceId.entries[lf].defaultColor
                    centerCoords.all { (r, c) -> nxt.get(lf, r, c) == lc }
                }
                val newCount = centerCoords.count { (r, c) -> nxt.get(targetFace, r, c) == targetColor }
                if (preserves && newCount > baseCount) {
                    return path + m
                }
                val sig = centerSignature(nxt, targetColor, lockedFaces)
                if (visited.add(sig)) {
                    q.add(Node(nxt, path + m))
                }
            }
        }

        // 2. Deterministic 3-cycle commutators (works on ALL faces, including the 1st face U!)
        val commResult = tryCenterCommutators(state, targetFace, targetColor, lockedFaces, centerCoords)
        if (commResult != null) return commResult

        // 3. Opposite-face relay fallback: move a targetColor center from the opposite face onto an unlocked adjacent face
        val oppFace = when (targetFace) {
            0 -> 3; 3 -> 0; 1 -> 4; 4 -> 1; 2 -> 5; else -> 2
        }
        val adjCandidates = (0 until 6).filter { it != targetFace && it != oppFace && it !in lockedFaces }
        val extendedLocked = lockedFaces + targetFace
        for (adj in adjCandidates) {
            val relayMoves = tryCenterCommutators(state, adj, targetColor, extendedLocked, centerCoords)
            if (relayMoves != null) return relayMoves
        }
        return emptyList()
    }

    private fun tryCenterCommutators(
        state: NxNCubeState,
        targetFace: Int,
        targetColor: CubeColor,
        lockedFaces: Set<Int>,
        centerCoords: List<Pair<Int, Int>>
    ): List<Move>? {
        val baseCount = centerCoords.count { (r, c) -> state.get(targetFace, r, c) == targetColor }
        val baseSlices = mutableListOf(
            "2R", "2R'", "2R2", "2L", "2L'", "2L2",
            "2U", "2U'", "2U2", "2D", "2D'", "2D2",
            "2F", "2F'", "2F2", "2B", "2B'", "2B2"
        )
        if (state.n == 5) {
            baseSlices.addAll(listOf("3R", "3R'", "3R2", "3U", "3U'", "3U2", "3F", "3F'", "3F2"))
        }
        val sliceMoves = baseSlices.mapNotNull { Move.parse(it) }
        val faceTurns = listOf("U", "U'", "U2", "D", "D'", "D2", "R", "R'", "R2", "L", "L'", "L2", "F", "F'", "F2", "B", "B'", "B2")
            .mapNotNull { Move.parse(it) }
        val targetCode = FaceId.entries[targetFace].code
        val targetTurn = faceTurns.filter { it.baseFace == targetCode }
        val freeFaceTurns = faceTurns.filter { turn ->
            val fIdx = FaceId.fromCode(turn.baseFace)?.index ?: -1
            fIdx !in lockedFaces && fIdx != targetFace
        }

        val setups = mutableListOf<List<Move>>(emptyList())
        freeFaceTurns.forEach { setups.add(listOf(it)) }
        targetTurn.forEach { setups.add(listOf(it)) }
        // Combine 1 targetFace pre-alignment move with 1 unlocked source-face setup move
        for (tPre in targetTurn) {
            for (fPre in freeFaceTurns) {
                setups.add(listOf(tPre, fPre))
            }
        }

        fun checkSeq(baseState: NxNCubeState, tail: List<Move>): Boolean {
            val cand = baseState.applyMoves(tail)
            val okLocked = lockedFaces.all { lf ->
                val lc = if (state.n == 5) state.get(lf, 2, 2) else FaceId.entries[lf].defaultColor
                centerCoords.all { (r, c) -> cand.get(lf, r, c) == lc }
            }
            return okLocked && centerCoords.count { (r, c) -> cand.get(targetFace, r, c) == targetColor } > baseCount
        }

        for (setup in setups) {
            val setupState = if (setup.isEmpty()) state else state.applyMoves(setup)
            for (s1 in sliceMoves) {
                for (t in targetTurn) {
                    val tail1 = listOf(s1, t, s1.inverse(), t.inverse())
                    if (checkSeq(setupState, tail1)) return setup + tail1

                    val tail2 = listOf(t, s1, t.inverse(), s1.inverse())
                    if (checkSeq(setupState, tail2)) return setup + tail2
                }
            }
        }

        // 8-move single-center Niklas commutator: setup + (s1 t' s2 t s1' t' s2' t)
        // Solves single X-centers and T-centers on 5x5 (especially last-2-centers) while keeping 4 locked faces intact.
        fun axisGroup(m: Move): Int = when (m.baseFace) {
            'U', 'D' -> 0
            'R', 'L' -> 1
            else -> 2
        }
        fun canonicalLayer(m: Move): Int = when (m.baseFace) {
            'U', 'R', 'F' -> m.layerDepth
            else -> (state.n + 1) - m.layerDepth
        }
        val targetAxis = when (targetFace) {
            0, 3 -> 0
            1, 4 -> 1
            else -> 2
        }
        val perpSlices = sliceMoves.filter { axisGroup(it) != targetAxis }
        val niklasSetups = listOf<List<Move>>(emptyList()) + freeFaceTurns.map { listOf(it) } + targetTurn.map { listOf(it) }

        for (setup in niklasSetups) {
            val setupState = if (setup.isEmpty()) state else state.applyMoves(setup)
            for (s1 in perpSlices) {
                val ax1 = axisGroup(s1)
                val lay1 = canonicalLayer(s1)
                for (s2 in perpSlices) {
                    if (axisGroup(s2) != ax1 || canonicalLayer(s2) == lay1) continue
                    for (t in targetTurn) {
                        val tail = listOf(s1, t.inverse(), s2, t, s1.inverse(), t.inverse(), s2.inverse(), t)
                        if (checkSeq(setupState, tail)) return setup + tail
                    }
                }
            }
        }
        return null
    }

    private fun centerSignature(s: NxNCubeState, targetColor: CubeColor, lockedFaces: Set<Int>): String {
        val sb = StringBuilder()
        for (f in 0 until 6) {
            for (r in 1..s.n - 2) {
                for (c in 1..s.n - 2) {
                    val col = s.get(f, r, c)
                    sb.append(
                        when {
                            col == targetColor -> 'T'
                            f in lockedFaces -> col.code
                            else -> '.'
                        }
                    )
                }
            }
        }
        return sb.toString()
    }

    // --- 4x4 Edge Pairing ---
    private suspend fun pairEdges4x4(start: NxNCubeState): List<Move> {
        var cur = start.copyState()
        val moves = mutableListOf<Move>()
        val flipAlg = Move.parseSequence("R U R' F R' F' R")
        val twoEdgeSwap = Move.parseSequence("Uw' R U R' F R' F' R Uw")
        val slicePairs = listOf(
            Move.parse("Uw")!! to Move.parse("Uw'")!!,
            Move.parse("Uw'")!! to Move.parse("Uw")!!,
            Move.parse("Uw2")!! to Move.parse("Uw2")!!,
            Move.parse("Dw")!! to Move.parse("Dw'")!!,
            Move.parse("Dw'")!! to Move.parse("Dw")!!,
            Move.parse("Dw2")!! to Move.parse("Dw2")!!
        )
        val outerMoves = listOf(
            "U", "U'", "U2", "D", "D'", "D2",
            "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2"
        ).mapNotNull { Move.parse(it) }

        val singleWingFlipParity = Move.parseSequence("Rw2 B2 U2 Lw U2 Rw' U2 Rw U2 F2 Rw F2 Lw' B2 Rw2")
        var guard = 0
        while (countPairedEdges4x4(cur) < 12 && guard < 32) {
            currentCoroutineContext().ensureActive()
            guard++
            val before = countPairedEdges4x4(cur)
            var found = false

            val setups = mutableListOf<List<Move>>(emptyList())
            outerMoves.forEach { setups.add(listOf(it)) }

            for (setup in setups) {
                for ((sl, slInv) in slicePairs) {
                    val seqA = setup + listOf(sl) + flipAlg + listOf(slInv)
                    val candA = cur.applyMoves(seqA)
                    if (countPairedEdges4x4(candA) > before && allCentersSolved4x4(candA)) {
                        cur = candA
                        moves.addAll(seqA)
                        found = true
                        break
                    }
                }
                if (found) break

                val seqP = setup + singleWingFlipParity
                val candP = cur.applyMoves(seqP)
                if (countPairedEdges4x4(candP) > before && allCentersSolved4x4(candP)) {
                    cur = candP
                    moves.addAll(seqP)
                    found = true
                    break
                }
            }

            if (!found) {
                outer@ for (m1 in outerMoves) {
                    for (m2 in outerMoves) {
                        if (m1.baseFace == m2.baseFace) continue
                        for ((sl, slInv) in slicePairs) {
                            val seq = listOf(m1, m2, sl) + flipAlg + listOf(slInv)
                            val cand = cur.applyMoves(seq)
                            if (countPairedEdges4x4(cand) > before && allCentersSolved4x4(cand)) {
                                cur = cand
                                moves.addAll(seq)
                                found = true
                                break@outer
                            }
                        }
                        val seqP2 = listOf(m1, m2) + singleWingFlipParity
                        val candP2 = cur.applyMoves(seqP2)
                        if (countPairedEdges4x4(candP2) > before && allCentersSolved4x4(candP2)) {
                            cur = candP2
                            moves.addAll(seqP2)
                            found = true
                            break@outer
                        }
                    }
                }
            }
            if (!found) break
        }
        return moves
    }

    internal fun allCentersSolved4x4(s: NxNCubeState): Boolean =
        (0 until 6).all { f -> isCenterSolved(s, f, FaceId.entries[f].defaultColor) }

    internal fun countPairedEdges4x4(s: NxNCubeState): Int {
        // 12 edges on 4x4: each has 2 wing positions ((f1,r1,c1)-(f2,r2,c2)) and ((f1,r1b,c1b)-(f2,r2b,c2b))
        val edgePairs = listOf(
            // U edges
            Pair(Triple(0, 1, 3) to Triple(1, 0, 2), Triple(0, 2, 3) to Triple(1, 0, 1)), // UR
            Pair(Triple(0, 3, 1) to Triple(2, 0, 1), Triple(0, 3, 2) to Triple(2, 0, 2)), // UF
            Pair(Triple(0, 1, 0) to Triple(4, 0, 1), Triple(0, 2, 0) to Triple(4, 0, 2)), // UL
            Pair(Triple(0, 0, 1) to Triple(5, 0, 2), Triple(0, 0, 2) to Triple(5, 0, 1)), // UB
            // D edges
            Pair(Triple(3, 1, 3) to Triple(1, 3, 1), Triple(3, 2, 3) to Triple(1, 3, 2)), // DR
            Pair(Triple(3, 0, 1) to Triple(2, 3, 1), Triple(3, 0, 2) to Triple(2, 3, 2)), // DF
            Pair(Triple(3, 1, 0) to Triple(4, 3, 2), Triple(3, 2, 0) to Triple(4, 3, 1)), // DL
            Pair(Triple(3, 3, 1) to Triple(5, 3, 2), Triple(3, 3, 2) to Triple(5, 3, 1)), // DB
            // Middle edges
            Pair(Triple(2, 1, 3) to Triple(1, 1, 0), Triple(2, 2, 3) to Triple(1, 2, 0)), // FR
            Pair(Triple(2, 1, 0) to Triple(4, 1, 3), Triple(2, 2, 0) to Triple(4, 2, 3)), // FL
            Pair(Triple(5, 1, 3) to Triple(4, 1, 0), Triple(5, 2, 3) to Triple(4, 2, 0)), // BL
            Pair(Triple(5, 1, 0) to Triple(1, 1, 3), Triple(5, 2, 0) to Triple(1, 2, 3))  // BR
        )
        return edgePairs.count { (w1, w2) ->
            val a1 = s.get(w1.first.first, w1.first.second, w1.first.third)
            val b1 = s.get(w1.second.first, w1.second.second, w1.second.third)
            val a2 = s.get(w2.first.first, w2.first.second, w2.first.third)
            val b2 = s.get(w2.second.first, w2.second.second, w2.second.third)
            a1 == a2 && b1 == b2
        }
    }

    // --- 5x5 Center & Edge Reduction ---
    private suspend fun solveCenters5x5(start: NxNCubeState): List<Move> {
        var cur = start.copyState()
        val moves = mutableListOf<Move>()
        val tCoords = listOf(1 to 2, 2 to 1, 2 to 3, 3 to 2)
        val xCoords = listOf(1 to 1, 1 to 3, 3 to 1, 3 to 3)
        val allCenterCoords = tCoords + xCoords
        val locked = mutableSetOf<Int>()
        val solveOrder = listOf(0, 3, 2, 1, 5, 4)

        val candidateMoves = listOf(
            "Rw", "Rw'", "Rw2", "Lw", "Lw'", "Lw2",
            "Uw", "Uw'", "Uw2", "Dw", "Dw'", "Dw2",
            "Fw", "Fw'", "Fw2", "Bw", "Bw'", "Bw2",
            "U", "U'", "U2", "D", "D'", "D2",
            "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2"
        ).mapNotNull { Move.parse(it) }

        for (faceIdx in solveOrder) {
            val targetColor = cur.get(faceIdx, 2, 2)
            var guard = 0
            while (!isCenterSolved(cur, faceIdx, targetColor) && guard < 24) {
                currentCoroutineContext().ensureActive()
                guard++
                val step = findBestCenterStep(cur, faceIdx, targetColor, locked, allCenterCoords, candidateMoves)
                if (step.isNotEmpty()) {
                    cur = cur.applyMoves(step)
                    moves.addAll(step)
                } else break
            }
            if (isCenterSolved(cur, faceIdx, targetColor)) {
                locked.add(faceIdx)
            }
        }
        return moves
    }

    private suspend fun pairEdges5x5(start: NxNCubeState): List<Move> {
        var cur = start.copyState()
        val moves = mutableListOf<Move>()
        val flipAlg = Move.parseSequence("R U R' F R' F' R")
        val slicePairs = listOf(
            Move.parse("Uw")!! to Move.parse("Uw'")!!,
            Move.parse("Uw'")!! to Move.parse("Uw")!!,
            Move.parse("Uw2")!! to Move.parse("Uw2")!!,
            Move.parse("Dw")!! to Move.parse("Dw'")!!,
            Move.parse("Dw'")!! to Move.parse("Dw")!!,
            Move.parse("Dw2")!! to Move.parse("Dw2")!!
        )
        val pureSlices = listOf("2U", "2U'", "2U2", "2D", "2D'", "2D2").mapNotNull { Move.parse(it) }
        // Every [X, Y] outer commutator preserves all 6 centers 3x3s; paired with [2U/2D, [X, Y]] it ONLY 3-cycles 3 wings!
        val wingTriggers = listOf(
            "R U R' U'", "U R U' R'",
            "R' D' R D", "D' R' D R",
            "F' U' F U", "U' F' U F",
            "L' U' L U", "U' L' U L",
            "B' U' B U", "U' B' U B",
            "R' F R F'", "F R' F' R"
        ).map { seqStr ->
            val fwd = Move.parseSequence(seqStr)
            val rev = fwd.reversed().map { it.inverse() }
            fwd to rev
        }
        val outerMoves = listOf(
            "U", "U'", "U2", "D", "D'", "D2",
            "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2"
        ).mapNotNull { Move.parse(it) }
        val parityFlip = Move.parseSequence("Rw2 B2 U2 Lw U2 Rw' U2 Rw U2 F2 Rw F2 Lw' B2 Rw2")

        var guard = 0
        while (countPairedWings5x5(cur) < 24 && guard < 64) {
            currentCoroutineContext().ensureActive()
            guard++
            val before = countPairedWings5x5(cur)
            var found = false
            val setups = listOf<List<Move>>(emptyList()) + outerMoves.map { listOf(it) }

            // Tier 1: Fast Slice-Flip-Slice (empty or 1 outer setup)
            for (setup in setups) {
                val setupState = if (setup.isEmpty()) cur else cur.applyMoves(setup)
                for ((sl, slInv) in slicePairs) {
                    val tail = listOf(sl) + flipAlg + listOf(slInv)
                    val cand = setupState.applyMoves(tail)
                    if (countPairedWings5x5(cand) > before && allCentersSolved5x5(cand)) {
                        cur = cand
                        moves.addAll(setup)
                        moves.addAll(tail)
                        found = true
                        break
                    }
                }
                if (found) break

                val candP = setupState.applyMoves(parityFlip)
                if (countPairedWings5x5(candP) > before && allCentersSolved5x5(candP)) {
                    cur = candP
                    moves.addAll(setup)
                    moves.addAll(parityFlip)
                    found = true
                    break
                }
            }

            // Tier 2: Pure midge-preserving wing 3-cycle commutators: setup + [2U/2D, [X, Y]]
            if (!found) {
                tier2@ for (setup in setups) {
                    val setupState = if (setup.isEmpty()) cur else cur.applyMoves(setup)
                    for (s in pureSlices) {
                        val sInv = s.inverse()
                        val sState = setupState.applyMove(s)
                        for ((trig, trigInv) in wingTriggers) {
                            val tail1 = trig + listOf(sInv) + trigInv
                            val cand1 = sState.applyMoves(tail1)
                            if (countPairedWings5x5(cand1) > before && allCentersSolved5x5(cand1)) {
                                cur = cand1
                                moves.addAll(setup)
                                moves.add(s)
                                moves.addAll(tail1)
                                found = true
                                break@tier2
                            }
                        }
                    }
                }
            }

            // Tier 3: 2-move outer setup + Slice-Flip-Slice
            if (!found) {
                outer@ for (m1 in outerMoves) {
                    val s1State = cur.applyMove(m1)
                    for (m2 in outerMoves) {
                        if (m1.baseFace == m2.baseFace) continue
                        val s2State = s1State.applyMove(m2)
                        for ((sl, slInv) in slicePairs) {
                            val tail = listOf(sl) + flipAlg + listOf(slInv)
                            val cand = s2State.applyMoves(tail)
                            if (countPairedWings5x5(cand) > before && allCentersSolved5x5(cand)) {
                                cur = cand
                                moves.add(m1)
                                moves.add(m2)
                                moves.addAll(tail)
                                found = true
                                break@outer
                            }
                        }
                        val candP2 = s2State.applyMoves(parityFlip)
                        if (countPairedWings5x5(candP2) > before && allCentersSolved5x5(candP2)) {
                            cur = candP2
                            moves.add(m1)
                            moves.add(m2)
                            moves.addAll(parityFlip)
                            found = true
                            break@outer
                        }
                    }
                }
            }

            // Tier 4: Targeted Best-First endgame solver when greedy > before stalls (handles 2-cycles & L2E)
            if (!found) {
                val endgameMoves = resolveStalledWings5x5(cur)
                if (endgameMoves.isNotEmpty()) {
                    val cand = cur.applyMoves(endgameMoves)
                    if (countPairedWings5x5(cand) > before && allCentersSolved5x5(cand)) {
                        cur = cand
                        moves.addAll(endgameMoves)
                        found = true
                    }
                }
            }

            if (!found) break
        }
        return moves
    }

    private suspend fun resolveStalledWings5x5(start: NxNCubeState): List<Move> {
        val startPaired = countPairedWings5x5(start)
        if (startPaired >= 24) return emptyList()

        val parityFlip = Move.parseSequence("Rw2 B2 U2 Lw U2 Rw' U2 Rw U2 F2 Rw F2 Lw' B2 Rw2")
        val pllParity5x5 = Move.parseSequence("2R2 U2 2R2 Uw2 2R2 2U2")
        val uFlipParity = Move.parseSequence("U2") + parityFlip + Move.parseSequence("U2")
        val dFlipParity = Move.parseSequence("D2 F2") + parityFlip + Move.parseSequence("F2 D2")

        val pureComms = buildList {
            val slices = listOf("2U", "2U'", "2D", "2D'").mapNotNull { Move.parse(it) }
            val trigs = listOf("R U R' U'", "U R U' R'", "R' D' R D", "D' R' D R")
            for (s in slices) {
                val sInv = s.inverse()
                for (tStr in trigs) {
                    val fwd = Move.parseSequence(tStr)
                    val rev = fwd.reversed().map { it.inverse() }
                    add(listOf(s) + fwd + listOf(sInv) + rev)
                }
            }
        }

        // Direct single-pair 2-wing swaps: C * flip(UB or DB) * C^-1
        // Swaps 1 wing on FR/BR with 1 wing on UB/DB, leaving the other 22 wings 100% untouched.
        val twoSwaps = buildList {
            for (sName in listOf("2U", "2U'")) {
                val s = Move.parse(sName)!!
                val sInv = s.inverse()
                for (tStr in listOf("R U R' U'", "U R U' R'")) {
                    val fwd = Move.parseSequence(tStr)
                    val rev = fwd.reversed().map { it.inverse() }
                    val c = listOf(s) + fwd + listOf(sInv) + rev
                    val cInv = c.reversed().map { it.inverse() }
                    add(c + uFlipParity + cInv)
                }
            }
            for (sName in listOf("2D", "2D'")) {
                val s = Move.parse(sName)!!
                val sInv = s.inverse()
                for (tStr in listOf("R' D' R D", "D' R' D R")) {
                    val fwd = Move.parseSequence(tStr)
                    val rev = fwd.reversed().map { it.inverse() }
                    val c = listOf(s) + fwd + listOf(sInv) + rev
                    val cInv = c.reversed().map { it.inverse() }
                    add(c + dFlipParity + cInv)
                }
            }
        }

        val outerMoves = listOf(
            "U", "U'", "U2", "D", "D'", "D2",
            "R", "R'", "R2", "L", "L'", "L2",
            "F", "F'", "F2", "B", "B'", "B2"
        ).mapNotNull { Move.parse(it) }

        val faceEdges = mapOf(
            'U' to setOf(0, 1, 2, 3),
            'D' to setOf(4, 5, 6, 7),
            'F' to setOf(1, 5, 8, 9),
            'R' to setOf(0, 4, 8, 11),
            'L' to setOf(2, 6, 9, 10),
            'B' to setOf(3, 7, 10, 11)
        )

        data class WingNode(val s: NxNCubeState, val path: List<Move>, val depth: Int, val paired: Int)
        val pq = PriorityQueue<WingNode>(compareBy<WingNode> { it.depth * 3 + (24 - it.paired) * 2 }.thenBy { it.path.size })
        val visited = HashSet<String>(512)
        pq.add(WingNode(start, emptyList(), 0, startPaired))
        visited.add(wingSignature5x5(start))

        var bestNode: WingNode? = null
        var expanded = 0
        while (pq.isNotEmpty() && expanded < 140) {
            currentCoroutineContext().ensureActive()
            val cur = pq.poll()!!
            expanded++
            if (cur.paired > startPaired && (bestNode == null || cur.paired > bestNode.paired)) {
                bestNode = cur
            }
            if (cur.paired >= 24) return cur.path
            if (cur.depth >= 4) continue

            val unsolved = unsolvedEdgeIndices5x5(cur.s)
            val setups = mutableListOf<List<Move>>(emptyList())
            for (m in outerMoves) {
                val touched = faceEdges[m.baseFace] ?: emptySet()
                if (touched.any { it in unsolved }) {
                    setups.add(listOf(m))
                }
            }

            for (setup in setups) {
                val baseState = if (setup.isEmpty()) cur.s else cur.s.applyMoves(setup)

                // Direct 2-wing swaps (fast exit at 24)
                for (alg in twoSwaps) {
                    val cand = baseState.applyMoves(alg)
                    val p = countPairedWings5x5(cand)
                    if (p >= 24 && allCentersSolved5x5(cand)) {
                        return cur.path + setup + alg
                    }
                    if (p >= cur.paired && allCentersSolved5x5(cand)) {
                        val sig = wingSignature5x5(cand)
                        if (visited.add(sig)) {
                            pq.add(WingNode(cand, cur.path + setup + alg, cur.depth + 1, p))
                        }
                    }
                }

                // Single-edge & 2-edge parity moves
                for (alg in listOf(parityFlip, pllParity5x5)) {
                    val cand = baseState.applyMoves(alg)
                    val p = countPairedWings5x5(cand)
                    if (p >= 24 && allCentersSolved5x5(cand)) {
                        return cur.path + setup + alg
                    }
                    if (p >= cur.paired - 1 && allCentersSolved5x5(cand)) {
                        val sig = wingSignature5x5(cand)
                        if (visited.add(sig)) {
                            pq.add(WingNode(cand, cur.path + setup + alg, cur.depth + 1, p))
                        }
                    }
                }

                // Pure 3-cycle commutators
                for (alg in pureComms) {
                    val cand = baseState.applyMoves(alg)
                    val p = countPairedWings5x5(cand)
                    if (p >= 24 && allCentersSolved5x5(cand)) {
                        return cur.path + setup + alg
                    }
                    if (p >= cur.paired - 1 && allCentersSolved5x5(cand)) {
                        val sig = wingSignature5x5(cand)
                        if (visited.add(sig)) {
                            pq.add(WingNode(cand, cur.path + setup + alg, cur.depth + 1, p))
                        }
                    }
                }
            }
        }
        return bestNode?.path ?: emptyList()
    }

    private fun unsolvedEdgeIndices5x5(s: NxNCubeState): Set<Int> {
        val result = HashSet<Int>(12)
        for (i in edgeTriplets5x5.indices) {
            val edge = edgeTriplets5x5[i]
            val midA = s.get(edge[1].first.first, edge[1].first.second, edge[1].first.third)
            val midB = s.get(edge[1].second.first, edge[1].second.second, edge[1].second.third)
            val w0Ok = s.get(edge[0].first.first, edge[0].first.second, edge[0].first.third) == midA &&
                s.get(edge[0].second.first, edge[0].second.second, edge[0].second.third) == midB
            val w2Ok = s.get(edge[2].first.first, edge[2].first.second, edge[2].first.third) == midA &&
                s.get(edge[2].second.first, edge[2].second.second, edge[2].second.third) == midB
            if (!w0Ok || !w2Ok) result.add(i)
        }
        return result
    }

    private fun wingSignature5x5(s: NxNCubeState): String {
        val out = CharArray(72)
        var k = 0
        for (edge in edgeTriplets5x5) {
            for (pos in edge) {
                out[k++] = s.get(pos.first.first, pos.first.second, pos.first.third).code
                out[k++] = s.get(pos.second.first, pos.second.second, pos.second.third).code
            }
        }
        return String(out)
    }

    private val edgeTriplets5x5 = listOf(
        listOf(Triple(0, 1, 4) to Triple(1, 0, 3), Triple(0, 2, 4) to Triple(1, 0, 2), Triple(0, 3, 4) to Triple(1, 0, 1)),
        listOf(Triple(0, 4, 1) to Triple(2, 0, 1), Triple(0, 4, 2) to Triple(2, 0, 2), Triple(0, 4, 3) to Triple(2, 0, 3)),
        listOf(Triple(0, 1, 0) to Triple(4, 0, 1), Triple(0, 2, 0) to Triple(4, 0, 2), Triple(0, 3, 0) to Triple(4, 0, 3)),
        listOf(Triple(0, 0, 1) to Triple(5, 0, 3), Triple(0, 0, 2) to Triple(5, 0, 2), Triple(0, 0, 3) to Triple(5, 0, 1)),
        listOf(Triple(3, 1, 4) to Triple(1, 4, 1), Triple(3, 2, 4) to Triple(1, 4, 2), Triple(3, 3, 4) to Triple(1, 4, 3)),
        listOf(Triple(3, 0, 1) to Triple(2, 4, 1), Triple(3, 0, 2) to Triple(2, 4, 2), Triple(3, 0, 3) to Triple(2, 4, 3)),
        listOf(Triple(3, 1, 0) to Triple(4, 4, 3), Triple(3, 2, 0) to Triple(4, 4, 2), Triple(3, 3, 0) to Triple(4, 4, 1)),
        listOf(Triple(3, 4, 1) to Triple(5, 4, 3), Triple(3, 4, 2) to Triple(5, 4, 2), Triple(3, 4, 3) to Triple(5, 4, 1)),
        listOf(Triple(2, 1, 4) to Triple(1, 1, 0), Triple(2, 2, 4) to Triple(1, 2, 0), Triple(2, 3, 4) to Triple(1, 3, 0)),
        listOf(Triple(2, 1, 0) to Triple(4, 1, 4), Triple(2, 2, 0) to Triple(4, 2, 4), Triple(2, 3, 0) to Triple(4, 3, 4)),
        listOf(Triple(5, 1, 4) to Triple(4, 1, 0), Triple(5, 2, 4) to Triple(4, 2, 0), Triple(5, 3, 4) to Triple(4, 3, 0)),
        listOf(Triple(5, 1, 0) to Triple(1, 1, 4), Triple(5, 2, 0) to Triple(1, 2, 4), Triple(5, 3, 0) to Triple(1, 3, 4))
    )

    internal fun allCentersSolved5x5(s: NxNCubeState): Boolean =
        (0 until 6).all { f -> isCenterSolved(s, f, s.get(f, 2, 2)) }

    internal fun countPairedWings5x5(s: NxNCubeState): Int {
        // Count how many outer wing stickers match their midge partner across all 12 edges (max 24 wings)
        val triplets = listOf(
            listOf(Triple(0, 1, 4) to Triple(1, 0, 3), Triple(0, 2, 4) to Triple(1, 0, 2), Triple(0, 3, 4) to Triple(1, 0, 1)),
            listOf(Triple(0, 4, 1) to Triple(2, 0, 1), Triple(0, 4, 2) to Triple(2, 0, 2), Triple(0, 4, 3) to Triple(2, 0, 3)),
            listOf(Triple(0, 1, 0) to Triple(4, 0, 1), Triple(0, 2, 0) to Triple(4, 0, 2), Triple(0, 3, 0) to Triple(4, 0, 3)),
            listOf(Triple(0, 0, 1) to Triple(5, 0, 3), Triple(0, 0, 2) to Triple(5, 0, 2), Triple(0, 0, 3) to Triple(5, 0, 1)),
            listOf(Triple(3, 1, 4) to Triple(1, 4, 1), Triple(3, 2, 4) to Triple(1, 4, 2), Triple(3, 3, 4) to Triple(1, 4, 3)),
            listOf(Triple(3, 0, 1) to Triple(2, 4, 1), Triple(3, 0, 2) to Triple(2, 4, 2), Triple(3, 0, 3) to Triple(2, 4, 3)),
            listOf(Triple(3, 1, 0) to Triple(4, 4, 3), Triple(3, 2, 0) to Triple(4, 4, 2), Triple(3, 3, 0) to Triple(4, 4, 1)),
            listOf(Triple(3, 4, 1) to Triple(5, 4, 3), Triple(3, 4, 2) to Triple(5, 4, 2), Triple(3, 4, 3) to Triple(5, 4, 1)),
            listOf(Triple(2, 1, 4) to Triple(1, 1, 0), Triple(2, 2, 4) to Triple(1, 2, 0), Triple(2, 3, 4) to Triple(1, 3, 0)),
            listOf(Triple(2, 1, 0) to Triple(4, 1, 4), Triple(2, 2, 0) to Triple(4, 2, 4), Triple(2, 3, 0) to Triple(4, 3, 4)),
            listOf(Triple(5, 1, 4) to Triple(4, 1, 0), Triple(5, 2, 4) to Triple(4, 2, 0), Triple(5, 3, 4) to Triple(4, 3, 0)),
            listOf(Triple(5, 1, 0) to Triple(1, 1, 4), Triple(5, 2, 0) to Triple(1, 2, 4), Triple(5, 3, 0) to Triple(1, 3, 4))
        )
        var score = 0
        for (edge in triplets) {
            val midA = s.get(edge[1].first.first, edge[1].first.second, edge[1].first.third)
            val midB = s.get(edge[1].second.first, edge[1].second.second, edge[1].second.third)
            for (idx in listOf(0, 2)) {
                val a = s.get(edge[idx].first.first, edge[idx].first.second, edge[idx].first.third)
                val b = s.get(edge[idx].second.first, edge[idx].second.second, edge[idx].second.third)
                if (a == midA && b == midB) score++
            }
        }
        return score
    }

    private fun extractReduced3x3(s4: NxNCubeState): NxNCubeState {
        val out = NxNCubeState.solved(3)
        for (f in 0 until 6) {
            out.set(f, 0, 0, s4.get(f, 0, 0))
            out.set(f, 0, 1, s4.get(f, 0, 1))
            out.set(f, 0, 2, s4.get(f, 0, 3))
            out.set(f, 1, 0, s4.get(f, 1, 0))
            out.set(f, 1, 1, s4.get(f, 1, 1))
            out.set(f, 1, 2, s4.get(f, 1, 3))
            out.set(f, 2, 0, s4.get(f, 3, 0))
            out.set(f, 2, 1, s4.get(f, 3, 1))
            out.set(f, 2, 2, s4.get(f, 3, 3))
        }
        return out
    }

    private fun extractReduced3x3From5x5(s5: NxNCubeState): NxNCubeState {
        val out = NxNCubeState.solved(3)
        for (f in 0 until 6) {
            out.set(f, 0, 0, s5.get(f, 0, 0))
            out.set(f, 0, 1, s5.get(f, 0, 2))
            out.set(f, 0, 2, s5.get(f, 0, 4))
            out.set(f, 1, 0, s5.get(f, 2, 0))
            out.set(f, 1, 1, s5.get(f, 2, 2))
            out.set(f, 1, 2, s5.get(f, 2, 4))
            out.set(f, 2, 0, s5.get(f, 4, 0))
            out.set(f, 2, 1, s5.get(f, 4, 2))
            out.set(f, 2, 2, s5.get(f, 4, 4))
        }
        return out
    }

    private fun edgeOrientationSum(s3: NxNCubeState): Int {
        val centers = (0 until 6).map { s3.get(it, 1, 1) }
        val colorToFace = centers.mapIndexed { i, c -> c to i }.toMap()
        val edges = arrayOf(
            Triple(0, 1, 2) to Triple(1, 0, 1), Triple(0, 2, 1) to Triple(2, 0, 1),
            Triple(0, 1, 0) to Triple(4, 0, 1), Triple(0, 0, 1) to Triple(5, 0, 1),
            Triple(3, 1, 2) to Triple(1, 2, 1), Triple(3, 0, 1) to Triple(2, 2, 1),
            Triple(3, 1, 0) to Triple(4, 2, 1), Triple(3, 2, 1) to Triple(5, 2, 1),
            Triple(2, 1, 2) to Triple(1, 1, 0), Triple(2, 1, 0) to Triple(4, 1, 2),
            Triple(5, 1, 2) to Triple(4, 1, 0), Triple(5, 1, 0) to Triple(1, 1, 2)
        )
        val canonical = arrayOf(
            0 to 1, 0 to 2, 0 to 4, 0 to 5,
            3 to 1, 3 to 2, 3 to 4, 3 to 5,
            2 to 1, 2 to 4, 5 to 4, 5 to 1
        )
        var sum = 0
        for ((a, b) in edges) {
            val f1 = colorToFace[s3.get(a.first, a.second, a.third)] ?: return 0
            val f2 = colorToFace[s3.get(b.first, b.second, b.third)] ?: return 0
            val idx = canonical.indexOfFirst { (x, y) -> (x == f1 && y == f2) || (x == f2 && y == f1) }
            if (idx >= 0 && canonical[idx].first != f1) sum++
        }
        return sum
    }

    private fun hasPllParity(s3: NxNCubeState): Boolean {
        val centers = (0 until 6).map { s3.get(it, 1, 1) }
        val colorToFace = centers.mapIndexed { i, c -> c to i }.toMap()
        val corners = arrayOf(
            arrayOf(Triple(0, 2, 2), Triple(1, 0, 0), Triple(2, 0, 2)),
            arrayOf(Triple(0, 2, 0), Triple(2, 0, 0), Triple(4, 0, 2)),
            arrayOf(Triple(0, 0, 0), Triple(4, 0, 0), Triple(5, 0, 2)),
            arrayOf(Triple(0, 0, 2), Triple(5, 0, 0), Triple(1, 0, 2)),
            arrayOf(Triple(3, 0, 2), Triple(2, 2, 2), Triple(1, 2, 0)),
            arrayOf(Triple(3, 0, 0), Triple(4, 2, 2), Triple(2, 2, 0)),
            arrayOf(Triple(3, 2, 0), Triple(5, 2, 2), Triple(4, 2, 0)),
            arrayOf(Triple(3, 2, 2), Triple(1, 2, 2), Triple(5, 2, 0))
        )
        val canonicalCorners = arrayOf(
            setOf(0, 1, 2), setOf(0, 2, 4), setOf(0, 4, 5), setOf(0, 5, 1),
            setOf(3, 2, 1), setOf(3, 4, 2), setOf(3, 5, 4), setOf(3, 1, 5)
        )
        val cp = IntArray(8) { i ->
            val set = corners[i].map { (f, r, c) -> colorToFace[s3.get(f, r, c)] ?: 0 }.toSet()
            canonicalCorners.indexOf(set).coerceAtLeast(0)
        }
        val edges = arrayOf(
            Triple(0, 1, 2) to Triple(1, 0, 1), Triple(0, 2, 1) to Triple(2, 0, 1),
            Triple(0, 1, 0) to Triple(4, 0, 1), Triple(0, 0, 1) to Triple(5, 0, 1),
            Triple(3, 1, 2) to Triple(1, 2, 1), Triple(3, 0, 1) to Triple(2, 2, 1),
            Triple(3, 1, 0) to Triple(4, 2, 1), Triple(3, 2, 1) to Triple(5, 2, 1),
            Triple(2, 1, 2) to Triple(1, 1, 0), Triple(2, 1, 0) to Triple(4, 1, 2),
            Triple(5, 1, 2) to Triple(4, 1, 0), Triple(5, 1, 0) to Triple(1, 1, 2)
        )
        val canonicalEdges = arrayOf(
            setOf(0, 1), setOf(0, 2), setOf(0, 4), setOf(0, 5),
            setOf(3, 1), setOf(3, 2), setOf(3, 4), setOf(3, 5),
            setOf(2, 1), setOf(2, 4), setOf(5, 4), setOf(5, 1)
        )
        val ep = IntArray(12) { i ->
            val (a, b) = edges[i]
            val f1 = colorToFace[s3.get(a.first, a.second, a.third)] ?: 0
            val f2 = colorToFace[s3.get(b.first, b.second, b.third)] ?: 0
            canonicalEdges.indexOf(setOf(f1, f2)).coerceAtLeast(0)
        }
        fun parity(arr: IntArray): Int {
            var inv = 0
            for (i in arr.indices) for (j in i + 1 until arr.size) if (arr[i] > arr[j]) inv++
            return inv % 2
        }
        return parity(cp) != parity(ep)
    }
}
