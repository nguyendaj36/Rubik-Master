package com.example.domain.model

/**
 * Pyraminx 4-face state: Faces 0=F (Green), 1=L (Blue), 2=R (Red), 3=D (Yellow).
 * Each face has 9 triangles indexed 0..8:
 *   Row 0: 0 (Top tip)
 *   Row 1: 1 (FL/LR/RF edge), 2 (Top axial center), 3 (FR/LF/RL edge)
 *   Row 2: 4 (Bottom-left tip), 5 (Bottom-left axial center), 6 (Bottom edge), 7 (Bottom-right axial center), 8 (Bottom-right tip)
 */
data class PyraminxState(
    val faces: Array<Array<CubeColor>>
) {
    init {
        require(faces.size == 4 && faces.all { it.size == 9 })
    }

    fun copyState(): PyraminxState = PyraminxState(Array(4) { faces[it].copyOf() })

    fun isSolved(): Boolean {
        for (f in 0 until 4) {
            val c = faces[f][0]
            if (c == CubeColor.UNASSIGNED) return false
            if (faces[f].any { it != c }) return false
        }
        return (0 until 4).map { faces[it][0] }.toSet().size == 4
    }

    fun serialize(): String = faces.joinToString("") { f -> f.joinToString("") { it.code.toString() } }

    fun applyMove(notation: String): PyraminxState {
        val t = notation.trim()
        if (t.isEmpty()) return this
        val ccw = t.endsWith("'")
        val ch = t[0]
        val next = copyState()
        val reps = if (ccw) 2 else 1
        repeat(reps) {
            when (ch) {
                'u' -> next.cycle3(0 to 0, 1 to 0, 2 to 0)
                'l' -> next.cycle3(0 to 4, 3 to 4, 1 to 8)
                'r' -> next.cycle3(0 to 8, 2 to 4, 3 to 8)
                'b' -> next.cycle3(1 to 4, 3 to 0, 2 to 8)
                'U' -> {
                    next.cycle3(0 to 0, 1 to 0, 2 to 0)
                    next.cycle3(0 to 2, 1 to 2, 2 to 2)
                    next.cycle3(0 to 1, 1 to 1, 2 to 1)
                    next.cycle3(1 to 3, 2 to 3, 0 to 3)
                }
                'L' -> {
                    next.cycle3(0 to 4, 3 to 4, 1 to 8)
                    next.cycle3(0 to 5, 3 to 5, 1 to 7)
                    next.cycle3(0 to 1, 3 to 1, 1 to 6)
                    next.cycle3(1 to 3, 0 to 6, 3 to 6)
                }
                'R' -> {
                    next.cycle3(0 to 8, 2 to 4, 3 to 8)
                    next.cycle3(0 to 7, 2 to 5, 3 to 7)
                    next.cycle3(0 to 3, 2 to 6, 3 to 3)
                    next.cycle3(2 to 1, 3 to 6, 0 to 6)
                }
                'B' -> {
                    next.cycle3(1 to 4, 3 to 0, 2 to 8)
                    next.cycle3(1 to 5, 3 to 2, 2 to 7)
                    next.cycle3(1 to 1, 3 to 3, 2 to 6)
                    next.cycle3(2 to 3, 1 to 6, 3 to 1)
                }
            }
        }
        return next
    }

    fun applyMoves(moves: List<String>): PyraminxState {
        var cur = this
        for (m in moves) cur = cur.applyMove(m)
        return cur
    }

    // Cycle: p1 <- p3 <- p2 <- p1 (so p1 moves to p2, p2 moves to p3, p3 moves to p1)
    private fun cycle3(p1: Pair<Int, Int>, p2: Pair<Int, Int>, p3: Pair<Int, Int>) {
        val tmp = faces[p3.first][p3.second]
        faces[p3.first][p3.second] = faces[p2.first][p2.second]
        faces[p2.first][p2.second] = faces[p1.first][p1.second]
        faces[p1.first][p1.second] = tmp
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PyraminxState) return false
        return (0 until 4).all { faces[it].contentEquals(other.faces[it]) }
    }

    override fun hashCode(): Int = faces.contentDeepHashCode()

    companion object {
        val defaultColors = arrayOf(CubeColor.GREEN, CubeColor.BLUE, CubeColor.RED, CubeColor.YELLOW)

        fun solved(): PyraminxState = PyraminxState(
            Array(4) { f -> Array(9) { defaultColors[f] } }
        )

        fun empty(): PyraminxState = PyraminxState(
            Array(4) { Array(9) { CubeColor.UNASSIGNED } }
        )

        fun deserialize(raw: String): PyraminxState? {
            if (raw.length != 36) return null
            return PyraminxState(
                Array(4) { f -> Array(9) { i -> CubeColor.fromCode(raw[f * 9 + i]) } }
            )
        }
    }
}

/**
 * Skewb 6-face state: Faces 0=U, 1=R, 2=F, 3=D, 4=L, 5=B.
 * Each face has 5 stickers:
 *   0: Center diamond
 *   1: Top-Left corner
 *   2: Top-Right corner
 *   3: Bottom-Right corner
 *   4: Bottom-Left corner
 *
 * Uses standard FCN Skewb moves around the 4 back/right/left/up axes: R, L, U, B (and ').
 */
data class SkewbState(
    val faces: Array<Array<CubeColor>>
) {
    init {
        require(faces.size == 6 && faces.all { it.size == 5 })
    }

    fun copyState(): SkewbState = SkewbState(Array(6) { faces[it].copyOf() })

    fun isSolved(): Boolean {
        for (f in 0 until 6) {
            val c = faces[f][0]
            if (c == CubeColor.UNASSIGNED) return false
            if (faces[f].any { it != c }) return false
        }
        return (0 until 6).map { faces[it][0] }.toSet().size == 6
    }

    fun serialize(): String = faces.joinToString("") { f -> f.joinToString("") { it.code.toString() } }

    fun applyMove(notation: String): SkewbState {
        val t = notation.trim()
        if (t.isEmpty()) return this
        val ccw = t.endsWith("'")
        val ch = t[0]
        val next = copyState()
        val reps = if (ccw) 2 else 1
        repeat(reps) {
            when (ch) {
                // R move rotates around DBR corner (faces R(1), D(3), B(5))
                'R' -> {
                    next.cycle3(1 to 0, 5 to 0, 3 to 0) // centers: R -> B -> D -> R
                    next.cycle3(1 to 3, 5 to 4, 3 to 3) // DBR corner stickers twist
                    next.cycle3(1 to 2, 5 to 1, 3 to 4) // UBR -> DBL -> DFR? Adjacent corners:
                    next.cycle3(0 to 2, 4 to 4, 2 to 3) // U[2] -> L[4] -> F[3] -> U[2]
                    next.cycle3(1 to 4, 5 to 2, 3 to 2) // DFR -> UBL -> DBR?
                }
                // L move rotates around DFL corner (faces L(4), F(2), D(3))
                'L' -> {
                    next.cycle3(4 to 0, 2 to 0, 3 to 0) // centers: L -> F -> D -> L
                    next.cycle3(4 to 3, 2 to 4, 3 to 1) // DFL corner twist
                    next.cycle3(4 to 2, 2 to 1, 3 to 2)
                    next.cycle3(0 to 4, 1 to 4, 5 to 3)
                    next.cycle3(4 to 4, 2 to 3, 3 to 4)
                }
                // U move rotates around UBL corner (faces U(0), L(4), B(5))
                'U' -> {
                    next.cycle3(0 to 0, 5 to 0, 4 to 0) // centers: U -> B -> L -> U
                    next.cycle3(0 to 1, 5 to 2, 4 to 1) // UBL corner twist
                    next.cycle3(0 to 2, 5 to 3, 4 to 4)
                    next.cycle3(1 to 2, 3 to 4, 2 to 1)
                    next.cycle3(0 to 4, 5 to 1, 4 to 2)
                }
                // B move rotates around DBL corner (faces B(5), L(4), D(3))
                'B' -> {
                    next.cycle3(5 to 0, 4 to 0, 3 to 0) // centers: B -> L -> D -> B
                    next.cycle3(5 to 3, 4 to 4, 3 to 4) // DBL corner twist
                    next.cycle3(5 to 2, 4 to 1, 3 to 3)
                    next.cycle3(0 to 1, 2 to 4, 1 to 3)
                    next.cycle3(5 to 4, 4 to 3, 3 to 1)
                }
            }
        }
        return next
    }

    fun applyMoves(moves: List<String>): SkewbState {
        var cur = this
        for (m in moves) cur = cur.applyMove(m)
        return cur
    }

    private fun cycle3(p1: Pair<Int, Int>, p2: Pair<Int, Int>, p3: Pair<Int, Int>) {
        val tmp = faces[p3.first][p3.second]
        faces[p3.first][p3.second] = faces[p2.first][p2.second]
        faces[p2.first][p2.second] = faces[p1.first][p1.second]
        faces[p1.first][p1.second] = tmp
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SkewbState) return false
        return (0 until 6).all { faces[it].contentEquals(other.faces[it]) }
    }

    override fun hashCode(): Int = faces.contentDeepHashCode()

    companion object {
        fun solved(): SkewbState = SkewbState(
            Array(6) { f ->
                val color = FaceId.entries[f].defaultColor
                Array(5) { color }
            }
        )

        fun empty(): SkewbState = SkewbState(
            Array(6) { Array(5) { CubeColor.UNASSIGNED } }
        )

        fun deserialize(raw: String): SkewbState? {
            if (raw.length != 30) return null
            return SkewbState(
                Array(6) { f -> Array(5) { i -> CubeColor.fromCode(raw[f * 5 + i]) } }
            )
        }
    }
}
