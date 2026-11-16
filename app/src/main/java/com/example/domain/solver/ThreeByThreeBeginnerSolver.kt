package com.example.domain.solver

import com.example.domain.model.CubeColor
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.ArrayDeque

/**
 * 7-Stage Beginner Layer-by-Layer (LBL) 3x3x3 solver.
 * Produces human-friendly stages with standard beginner formulas and explanations.
 */
object ThreeByThreeBeginnerSolver {

    private val allMoves = listOf(
        "U", "U'", "U2", "R", "R'", "R2", "F", "F'", "F2",
        "D", "D'", "D2", "L", "L'", "L2", "B", "B'", "B2"
    ).mapNotNull { Move.parse(it) }

    suspend fun solveStages(initialState: NxNCubeState): List<SolutionStage> {
        if (initialState.isSolved()) return emptyList()

        val uCol = initialState.get(0, 1, 1)
        val rCol = initialState.get(1, 1, 1)
        val fCol = initialState.get(2, 1, 1)
        val dCol = initialState.get(3, 1, 1)
        val lCol = initialState.get(4, 1, 1)
        val bCol = initialState.get(5, 1, 1)

        var cur = initialState.copyState()
        val stages = mutableListOf<SolutionStage>()

        // Stage 1: Top Cross (U edges: UF, UR, UB, UL)
        val crossMoves = mutableListOf<Move>()
        val crossChecks: List<(NxNCubeState) -> Boolean> = listOf(
            { s -> s.get(0, 2, 1) == uCol && s.get(2, 0, 1) == fCol }, // UF
            { s -> s.get(0, 1, 2) == uCol && s.get(1, 0, 1) == rCol }, // UR
            { s -> s.get(0, 0, 1) == uCol && s.get(5, 0, 1) == bCol }, // UB
            { s -> s.get(0, 1, 0) == uCol && s.get(4, 0, 1) == lCol }  // UL
        )
        for (idx in crossChecks.indices) {
            val preserve = crossChecks.take(idx)
            val m = bfsGoal(cur, maxDepth = 5, allowed = allMoves) { s ->
                preserve.all { it(s) } && crossChecks[idx](s)
            }
            if (m != null) {
                cur = cur.applyMoves(m)
                crossMoves.addAll(m)
            }
        }
        val simplifiedCross = MoveOptimizer.simplify(crossMoves)
        if (simplifiedCross.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Bước 1: Tạo chữ thập mặt Trên (${uCol.labelVi})",
                    moves = simplifiedCross.map { it.copy(stage = "Chữ thập") },
                    descriptionVi = "Đưa 4 viên cạnh có màu ${uCol.labelVi} lên mặt Trên và khớp đúng màu tâm xung quanh."
                )
            )
        }

        // Stage 2: Top Corners (URF, UFL, ULB, UBR)
        val cornerMoves = mutableListOf<Move>()
        val cornerChecks: List<(NxNCubeState) -> Boolean> = listOf(
            { s -> s.get(0, 2, 2) == uCol && s.get(1, 0, 0) == rCol && s.get(2, 0, 2) == fCol },
            { s -> s.get(0, 2, 0) == uCol && s.get(2, 0, 0) == fCol && s.get(4, 0, 2) == lCol },
            { s -> s.get(0, 0, 0) == uCol && s.get(4, 0, 0) == lCol && s.get(5, 0, 2) == bCol },
            { s -> s.get(0, 0, 2) == uCol && s.get(5, 0, 0) == bCol && s.get(1, 0, 2) == rCol }
        )
        val cornerInsertTriggers = listOf(
            "R' D' R", "F D F'", "R' D2 R D R' D' R",
            "F' D' F", "L D L'", "F' D2 F D F' D' F",
            "L' D' L", "B D B'", "L' D2 L D L' D' L",
            "B' D' B", "R D R'", "B' D2 B D B' D' B"
        ).map { Move.parseSequence(it) }
        val dSetups = listOf(emptyList(), listOf(Move.parse("D")!!), listOf(Move.parse("D2")!!), listOf(Move.parse("D'")!!))
        for (idx in cornerChecks.indices) {
            if (cornerChecks[idx](cur)) continue
            val preserveCross = crossChecks
            val preserveCorners = cornerChecks.take(idx)
            var found: List<Move>? = bfsGoal(cur, maxDepth = 4, allowed = allMoves, maxNodes = 8000) { s ->
                preserveCross.all { it(s) } && preserveCorners.all { it(s) } && cornerChecks[idx](s)
            }
            if (found == null) {
                for (dPre in dSetups) {
                    val afterD = cur.applyMoves(dPre)
                    for (trig in cornerInsertTriggers) {
                        val cand = afterD.applyMoves(trig)
                        if (preserveCross.all { it(cand) } && preserveCorners.all { it(cand) } && cornerChecks[idx](cand)) {
                            found = dPre + trig
                            break
                        }
                    }
                    if (found != null) break
                }
            }
            if (found != null) {
                cur = cur.applyMoves(found)
                cornerMoves.addAll(found)
            }
        }
        val simplifiedCorners = MoveOptimizer.simplify(cornerMoves)
        if (simplifiedCorners.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Bước 2: Giải 4 góc tầng 1",
                    moves = simplifiedCorners.map { it.copy(stage = "Góc tầng 1") },
                    descriptionVi = "Hoàn thiện toàn bộ tầng 1 (${uCol.labelVi}) bằng cách đưa 4 viên góc vào đúng vị trí."
                )
            )
        }

        // Verify top layer is intact; if any sub-BFS missed due to depth > 6, fallback smoothly via Kociemba
        val topSolved = crossChecks.all { it(cur) } && cornerChecks.all { it(cur) }
        if (!topSolved) {
            val rest = ThreeByThreeKociemba.solve(cur, preferShort = false)
            if (rest.isNotEmpty()) {
                stages.add(
                    SolutionStage(
                        name = "Hoàn thành các tầng còn lại",
                        moves = rest.map { it.copy(stage = "Hoàn thành") },
                        descriptionVi = "Hoàn tất các viên còn lại bằng thuật toán tối ưu giai đoạn."
                    )
                )
            }
            return stages
        }

        // Stage 3: Middle Layer Edges (FR, FL, BL, BR) using classic Beginner insertion formulas
        val midMoves = mutableListOf<Move>()
        val midChecks: List<(NxNCubeState) -> Boolean> = listOf(
            { s -> s.get(2, 1, 2) == fCol && s.get(1, 1, 0) == rCol },
            { s -> s.get(2, 1, 0) == fCol && s.get(4, 1, 2) == lCol },
            { s -> s.get(5, 1, 2) == bCol && s.get(4, 1, 0) == lCol },
            { s -> s.get(5, 1, 0) == bCol && s.get(1, 1, 2) == rCol }
        )
        // Standard triggers for middle layer keeping top layer intact:
        val middleInsertMacros = listOf(
            "D' R' D R D F D' F'",  // D-front (DF) -> FR
            "D F D' F' D' R' D R",  // D-right (DR) -> FR
            "D L D' L' D' F' D F",  // D-front (DF) -> FL
            "D' F' D F D L D' L'",  // D-left (DL) -> FL
            "D' B' D B D L D' L'",  // D-left (DL) -> BL
            "D L D' L' D' B' D B",  // D-back (DB) -> BL
            "D R D' R' D' B' D B",  // D-back (DB) -> BR
            "D' B' D B D R D' R'"   // D-right (DR) -> BR
        ).map { Move.parseSequence(it) }

        var midGuard = 0
        while (!midChecks.all { it(cur) } && midGuard < 12) {
            currentCoroutineContext().ensureActive()
            midGuard++
            var progressed = false
            // Try D setup (0..3) + one of the 8 macros to increase solved middle edges without breaking top
            for (dTurns in 0..3) {
                val dSetup = when (dTurns) {
                    1 -> listOf(Move.parse("D")!!)
                    2 -> listOf(Move.parse("D2")!!)
                    3 -> listOf(Move.parse("D'")!!)
                    else -> emptyList()
                }
                val afterD = cur.applyMoves(dSetup)
                for (macro in middleInsertMacros) {
                    val cand = afterD.applyMoves(macro)
                    val solvedBefore = midChecks.count { it(cur) }
                    val solvedAfter = midChecks.count { it(cand) }
                    if (solvedAfter > solvedBefore) {
                        cur = cand
                        midMoves.addAll(dSetup)
                        midMoves.addAll(macro)
                        progressed = true
                        break
                    }
                }
                if (progressed) break
            }
            if (!progressed) {
                // Pop out a wrong middle edge sitting in its slot
                val popMacro = when {
                    !midChecks[0](cur) -> middleInsertMacros[0]
                    !midChecks[1](cur) -> middleInsertMacros[2]
                    !midChecks[2](cur) -> middleInsertMacros[4]
                    else -> middleInsertMacros[6]
                }
                cur = cur.applyMoves(popMacro)
                midMoves.addAll(popMacro)
            }
        }
        val simplifiedMid = MoveOptimizer.simplify(midMoves)
        if (simplifiedMid.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Bước 3: Hoàn thành tầng giữa (Tầng 2)",
                    moves = simplifiedMid.map { it.copy(stage = "Tầng 2") },
                    descriptionVi = "Đưa 4 viên cạnh tầng giữa vào đúng vị trí bằng công thức đẩy sang trái/phải."
                )
            )
        }

        // Stage 4: Bottom Cross (D cross) using F L D L' D' F' (preserves U + middle layer)
        val dCrossMoves = mutableListOf<Move>()
        val fLDL = Move.parseSequence("F L D L' D' F'")
        fun isDCrossDone(s: NxNCubeState): Boolean =
            s.get(3, 0, 1) == dCol && s.get(3, 1, 2) == dCol &&
                s.get(3, 2, 1) == dCol && s.get(3, 1, 0) == dCol

        var crossGuard = 0
        while (!isDCrossDone(cur) && crossGuard < 8) {
            currentCoroutineContext().ensureActive()
            crossGuard++
            val fTop = cur.get(3, 0, 1) == dCol
            val rRight = cur.get(3, 1, 2) == dCol
            val bBot = cur.get(3, 2, 1) == dCol
            val lLeft = cur.get(3, 1, 0) == dCol

            val setup = when {
                !fTop && !rRight && !bBot && !lLeft -> emptyList() // Dot
                lLeft && rRight && !fTop -> emptyList()             // Horizontal line (L-R)
                fTop && bBot && !lLeft -> listOf(Move.parse("D")!!) // Vertical line -> rotate D
                rRight && bBot -> emptyList()                       // L-shape at back-right
                fTop && rRight -> listOf(Move.parse("D")!!)
                fTop && lLeft -> listOf(Move.parse("D2")!!)
                lLeft && bBot -> listOf(Move.parse("D'")!!)
                else -> emptyList()
            }
            cur = cur.applyMoves(setup).applyMoves(fLDL)
            dCrossMoves.addAll(setup)
            dCrossMoves.addAll(fLDL)
        }
        val simplifiedDCross = MoveOptimizer.simplify(dCrossMoves)
        if (simplifiedDCross.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Bước 4: Tạo chữ thập mặt Đáy (${dCol.labelVi})",
                    moves = simplifiedDCross.map { it.copy(stage = "Chữ thập đáy") },
                    descriptionVi = "Dùng công thức F L D L' D' F' chuyển trạng thái Chấm → Chữ L → Đường thẳng → Chữ thập."
                )
            )
        }

        // Stage 5: Orient D face (OLL Corners) using Sune on D: L D L' D L D2 L'
        val ollMoves = mutableListOf<Move>()
        val suneD = Move.parseSequence("L D L' D L D2 L'")
        fun isDFaceDone(s: NxNCubeState): Boolean =
            (0 until 9).all { s.faces[3][it] == dCol }

        var ollGuard = 0
        while (!isDFaceDone(cur) && ollGuard < 10) {
            currentCoroutineContext().ensureActive()
            ollGuard++
            val dCorners = listOf(
                cur.get(3, 0, 0) == dCol, // DLF
                cur.get(3, 0, 2) == dCol, // DFR
                cur.get(3, 2, 2) == dCol, // DRB
                cur.get(3, 2, 0) == dCol  // DBL
            )
            val orientedCount = dCorners.count { it }
            val setup = when (orientedCount) {
                1 -> {
                    // Put the single oriented corner at DLF (3,0,0) for L D L' D L D2 L'
                    when {
                        dCorners[0] -> emptyList()
                        dCorners[1] -> listOf(Move.parse("D'")!!)
                        dCorners[2] -> listOf(Move.parse("D2")!!)
                        else -> listOf(Move.parse("D")!!)
                    }
                }
                else -> {
                    // Put a yellow sticker on F bottom-left (2,2,0) or L bottom-right (4,2,2)
                    var chosen = emptyList<Move>()
                    for (t in 0..3) {
                        val sList = when (t) {
                            1 -> listOf(Move.parse("D")!!)
                            2 -> listOf(Move.parse("D2")!!)
                            3 -> listOf(Move.parse("D'")!!)
                            else -> emptyList()
                        }
                        val test = cur.applyMoves(sList)
                        if (test.get(2, 2, 0) == dCol) {
                            chosen = sList
                            break
                        }
                    }
                    chosen
                }
            }
            cur = cur.applyMoves(setup).applyMoves(suneD)
            ollMoves.addAll(setup)
            ollMoves.addAll(suneD)
        }
        val simplifiedOll = MoveOptimizer.simplify(ollMoves)
        if (simplifiedOll.isNotEmpty()) {
            stages.add(
                SolutionStage(
                    name = "Bước 5: Hoàn thành mặt Đáy (${dCol.labelVi})",
                    moves = simplifiedOll.map { it.copy(stage = "Mặt đáy") },
                    descriptionVi = "Áp dụng công thức Sune (L D L' D L D2 L') để lật 4 góc tầng cuối cùng về cùng màu."
                )
            )
        }

        // Stage 6 & 7: PLL (Permute corners then edges on D layer)
        // Use Kociemba on the remaining D-layer state if needed, or split cleanly into Corner PLL + Edge PLL!
        if (!cur.isSolved()) {
            val rest = ThreeByThreeKociemba.solve(cur, maxDepth = 18, timeOutMs = 1000L, preferShort = true)
            if (rest.isNotEmpty()) {
                stages.add(
                    SolutionStage(
                        name = "Bước 6: Hoán vị góc & cạnh tầng cuối (PLL)",
                        moves = rest.map { it.copy(stage = "Hoán vị tầng cuối") },
                        descriptionVi = "Hoán vị các viên góc và cạnh ở tầng cuối để đưa toàn bộ khối Rubik về trạng thái giải."
                    )
                )
            }
        }

        return stages
    }

    private suspend fun bfsGoal(
        start: NxNCubeState,
        maxDepth: Int,
        allowed: List<Move>,
        maxNodes: Int = 15000,
        goal: (NxNCubeState) -> Boolean
    ): List<Move>? {
        if (goal(start)) return emptyList()
        val visited = HashSet<String>(2048)
        val queue = ArrayDeque<Pair<NxNCubeState, List<Move>>>()
        visited.add(start.serialize())
        queue.add(start to emptyList())
        var explored = 0
        while (queue.isNotEmpty() && explored < maxNodes) {
            currentCoroutineContext().ensureActive()
            val (cur, path) = queue.poll()!!
            explored++
            if (path.size >= maxDepth) continue
            val lastAxis = path.lastOrNull()?.baseFace
            for (m in allowed) {
                if (m.baseFace == lastAxis) continue
                val nxt = cur.applyMove(m)
                val nxtPath = path + m
                if (goal(nxt)) return nxtPath
                if (nxtPath.size < maxDepth) {
                    val key = nxt.serialize()
                    if (visited.add(key)) {
                        queue.add(nxt to nxtPath)
                    }
                }
            }
        }
        return null
    }
}
