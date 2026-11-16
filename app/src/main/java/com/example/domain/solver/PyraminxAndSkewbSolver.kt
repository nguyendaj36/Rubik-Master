package com.example.domain.solver

import com.example.domain.model.Move
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.ArrayDeque

object PyraminxSolver {

    private val tipMoves = listOf("u", "u'", "l", "l'", "r", "r'", "b", "b'")
    private val bodyMoves = listOf("U", "U'", "L", "L'", "R", "R'", "B", "B'")

    suspend fun solve(state: PyraminxState): List<Move> {
        if (state.isSolved()) return emptyList()

        // Step 1: Align the 4 tips (each tip is independent!)
        var cur = state.copyState()
        val tipSeq = mutableListOf<String>()

        // Top tip u: align F[0] to F[2] (axial center)
        if (cur.faces[0][0] != cur.faces[0][2]) {
            val cw = cur.applyMove("u")
            if (cw.faces[0][0] == cw.faces[0][2]) {
                cur = cw; tipSeq.add("u")
            } else {
                cur = cur.applyMove("u'"); tipSeq.add("u'")
            }
        }
        // Left tip l: align F[4] to F[5]
        if (cur.faces[0][4] != cur.faces[0][5]) {
            val cw = cur.applyMove("l")
            if (cw.faces[0][4] == cw.faces[0][5]) {
                cur = cw; tipSeq.add("l")
            } else {
                cur = cur.applyMove("l'"); tipSeq.add("l'")
            }
        }
        // Right tip r: align F[8] to F[7]
        if (cur.faces[0][8] != cur.faces[0][7]) {
            val cw = cur.applyMove("r")
            if (cw.faces[0][8] == cw.faces[0][7]) {
                cur = cw; tipSeq.add("r")
            } else {
                cur = cur.applyMove("r'"); tipSeq.add("r'")
            }
        }
        // Back tip b: align L[4] to L[5]
        if (cur.faces[1][4] != cur.faces[1][5]) {
            val cw = cur.applyMove("b")
            if (cw.faces[1][4] == cw.faces[1][5]) {
                cur = cw; tipSeq.add("b")
            } else {
                cur = cur.applyMove("b'"); tipSeq.add("b'")
            }
        }

        val bodySeq = if (cur.isSolved()) {
            emptyList()
        } else {
            solveBodyBidirectional(cur)
        }

        val allNotations = tipSeq + bodySeq
        return allNotations.map { n ->
            val ccw = n.endsWith("'")
            val isTip = n[0].isLowerCase()
            Move(
                notation = n,
                baseFace = n[0],
                layerDepth = if (isTip) 1 else 2,
                isSliceOnly = false,
                turns = if (ccw) 3 else 1,
                stage = if (isTip) "Chỉnh đỉnh (Tips)" else "Giải thân Pyraminx",
                explanationVi = if (isTip) {
                    "Xoay đỉnh ${n[0]} ${if (ccw) "120° ngược chiều" else "120° theo chiều"} kim đồng hồ cho khớp tâm."
                } else {
                    "Xoay góc ${n[0]} (cả 2 tầng) ${if (ccw) "120° ngược chiều" else "120° theo chiều"} kim đồng hồ."
                }
            )
        }
    }

    private suspend fun solveBodyBidirectional(start: PyraminxState): List<String> {
        val goal = PyraminxState.solved()
        val startKey = start.serialize()
        val goalKey = goal.serialize()
        if (startKey == goalKey) return emptyList()

        val fwd = HashMap<String, Pair<String?, String?>>(2048)
        val bwd = HashMap<String, Pair<String?, String?>>(2048)
        val fq = ArrayDeque<Pair<PyraminxState, Int>>()
        val bq = ArrayDeque<Pair<PyraminxState, Int>>()

        fwd[startKey] = null to null
        bwd[goalKey] = null to null
        fq.add(start to 0)
        bq.add(goal to 0)

        var meet: String? = null
        var fd = 0
        var bd = 0

        while (fq.isNotEmpty() && bq.isNotEmpty() && meet == null) {
            currentCoroutineContext().ensureActive()
            if (fq.size <= bq.size) {
                val targetD = fd
                while (fq.isNotEmpty() && fq.peek()!!.second == targetD) {
                    val (cur, d) = fq.poll()!!
                    val key = cur.serialize()
                    val lastAxis = fwd[key]?.second?.get(0)
                    for (m in bodyMoves) {
                        if (m[0] == lastAxis) continue
                        val nxt = cur.applyMove(m)
                        val nKey = nxt.serialize()
                        if (!fwd.containsKey(nKey)) {
                            fwd[nKey] = key to m
                            if (bwd.containsKey(nKey)) {
                                meet = nKey
                                break
                            }
                            if (d + 1 < 6) fq.add(nxt to (d + 1))
                        }
                    }
                    if (meet != null) break
                }
                fd++
            } else {
                val targetD = bd
                while (bq.isNotEmpty() && bq.peek()!!.second == targetD) {
                    val (cur, d) = bq.poll()!!
                    val key = cur.serialize()
                    val lastAxis = bwd[key]?.second?.get(0)
                    for (m in bodyMoves) {
                        if (m[0] == lastAxis) continue
                        val nxt = cur.applyMove(m)
                        val nKey = nxt.serialize()
                        if (!bwd.containsKey(nKey)) {
                            bwd[nKey] = key to m
                            if (fwd.containsKey(nKey)) {
                                meet = nKey
                                break
                            }
                            if (d + 1 < 6) bq.add(nxt to (d + 1))
                        }
                    }
                    if (meet != null) break
                }
                bd++
            }
        }

        if (meet == null) return emptyList()
        val prefix = mutableListOf<String>()
        var trace: String? = meet
        while (trace != null) {
            val (p, m) = fwd[trace] ?: break
            if (m != null) prefix.add(m)
            trace = p
        }
        prefix.reverse()

        val suffix = mutableListOf<String>()
        trace = meet
        while (trace != null) {
            val (p, m) = bwd[trace] ?: break
            if (m != null) suffix.add(if (m.endsWith("'")) m.dropLast(1) else "$m'")
            trace = p
        }
        return prefix + suffix
    }
}

object SkewbSolver {

    private val fcnMoves = listOf("R", "R'", "L", "L'", "U", "U'", "B", "B'")

    suspend fun solve(state: SkewbState): List<Move> {
        if (state.isSolved()) return emptyList()
        val goal = SkewbState.solved()
        val startKey = state.serialize()
        val goalKey = goal.serialize()

        val fwd = HashMap<String, Pair<String?, String?>>(4096)
        val bwd = HashMap<String, Pair<String?, String?>>(4096)
        val fq = ArrayDeque<Pair<SkewbState, Int>>()
        val bq = ArrayDeque<Pair<SkewbState, Int>>()

        fwd[startKey] = null to null
        bwd[goalKey] = null to null
        fq.add(state to 0)
        bq.add(goal to 0)

        var meet: String? = null
        var fd = 0
        var bd = 0

        while (fq.isNotEmpty() && bq.isNotEmpty() && meet == null) {
            currentCoroutineContext().ensureActive()
            if (fq.size <= bq.size) {
                val targetD = fd
                while (fq.isNotEmpty() && fq.peek()!!.second == targetD) {
                    val (cur, d) = fq.poll()!!
                    val key = cur.serialize()
                    val lastAxis = fwd[key]?.second?.get(0)
                    for (m in fcnMoves) {
                        if (m[0] == lastAxis) continue
                        val nxt = cur.applyMove(m)
                        val nKey = nxt.serialize()
                        if (!fwd.containsKey(nKey)) {
                            fwd[nKey] = key to m
                            if (bwd.containsKey(nKey)) {
                                meet = nKey
                                break
                            }
                            if (d + 1 < 6) fq.add(nxt to (d + 1))
                        }
                    }
                    if (meet != null) break
                }
                fd++
            } else {
                val targetD = bd
                while (bq.isNotEmpty() && bq.peek()!!.second == targetD) {
                    val (cur, d) = bq.poll()!!
                    val key = cur.serialize()
                    val lastAxis = bwd[key]?.second?.get(0)
                    for (m in fcnMoves) {
                        if (m[0] == lastAxis) continue
                        val nxt = cur.applyMove(m)
                        val nKey = nxt.serialize()
                        if (!bwd.containsKey(nKey)) {
                            bwd[nKey] = key to m
                            if (fwd.containsKey(nKey)) {
                                meet = nKey
                                break
                            }
                            if (d + 1 < 6) bq.add(nxt to (d + 1))
                        }
                    }
                    if (meet != null) break
                }
                bd++
            }
        }

        if (meet == null) return emptyList()
        val prefix = mutableListOf<String>()
        var trace: String? = meet
        while (trace != null) {
            val (p, m) = fwd[trace] ?: break
            if (m != null) prefix.add(m)
            trace = p
        }
        prefix.reverse()

        val suffix = mutableListOf<String>()
        trace = meet
        while (trace != null) {
            val (p, m) = bwd[trace] ?: break
            if (m != null) suffix.add(if (m.endsWith("'")) m.dropLast(1) else "$m'")
            trace = p
        }

        return (prefix + suffix).map { n ->
            val ccw = n.endsWith("'")
            Move(
                notation = n,
                baseFace = n[0],
                layerDepth = 1,
                isSliceOnly = false,
                turns = if (ccw) 3 else 1,
                stage = "Giải Skewb FCN",
                explanationVi = "Xoay góc ${n[0]} ${if (ccw) "120° ngược chiều" else "120° theo chiều"} kim đồng hồ quanh trục chéo."
            )
        }
    }
}
