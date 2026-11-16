package com.example.domain.model

/**
 * Canonical Rubik N×N cube state.
 * Faces are stored in order: U(0), R(1), F(2), D(3), L(4), B(5).
 * Each face has n*n stickers in row-major order when looking directly at that face:
 * - U: top=B, bottom=F, left=L, right=R
 * - R: top=U, bottom=D, left=F, right=B
 * - F: top=U, bottom=D, left=L, right=R
 * - D: top=F, bottom=B, left=L, right=R
 * - L: top=U, bottom=D, left=B, right=F
 * - B: top=U, bottom=D, left=R, right=L
 */
data class NxNCubeState(
    val n: Int,
    val faces: Array<Array<CubeColor>>
) {
    init {
        require(n in 2..10) { "Kích thước phải từ 2 đến 10" }
        require(faces.size == 6 && faces.all { it.size == n * n })
    }

    fun copyState(): NxNCubeState = NxNCubeState(n, Array(6) { f -> faces[f].copyOf() })

    fun get(face: Int, row: Int, col: Int): CubeColor = faces[face][row * n + col]

    fun set(face: Int, row: Int, col: Int, color: CubeColor) {
        faces[face][row * n + col] = color
    }

    fun isSolved(): Boolean {
        for (f in 0 until 6) {
            val c = faces[f][0]
            if (c == CubeColor.UNASSIGNED) return false
            for (i in 1 until n * n) {
                if (faces[f][i] != c) return false
            }
        }
        // Also ensure all 6 faces have distinct colors
        return (0 until 6).map { faces[it][0] }.toSet().size == 6
    }

    fun serialize(): String {
        val out = CharArray(6 * n * n)
        var idx = 0
        for (f in 0 until 6) {
            val face = faces[f]
            for (i in 0 until face.size) {
                out[idx++] = face[i].code
            }
        }
        return String(out)
    }

    /**
     * Applies a single Move and returns a NEW NxNCubeState.
     */
    fun applyMove(move: Move): NxNCubeState {
        val next = copyState()
        val turns = ((move.turns % 4) + 4) % 4
        if (turns == 0) return next

        when (move.baseFace) {
            'x' -> repeat(turns) { next.rotateCubeX() }
            'y' -> repeat(turns) { next.rotateCubeY() }
            'z' -> repeat(turns) { next.rotateCubeZ() }
            'M' -> repeat(turns) {
                if (n >= 3) next.rotateSliceFromL(1)
            }
            'E' -> repeat(turns) {
                if (n >= 3) next.rotateSliceFromD(1)
            }
            'S' -> repeat(turns) {
                if (n >= 3) next.rotateSliceFromF(1)
            }
            else -> {
                val depth = move.layerDepth.coerceIn(1, n)
                val startLayer = if (move.isSliceOnly) depth - 1 else 0
                val endLayer = depth - 1
                repeat(turns) {
                    for (layer in startLayer..endLayer) {
                        next.rotateLayerCW(move.baseFace, layer)
                    }
                }
            }
        }
        return next
    }

    fun applyMoves(moves: List<Move>): NxNCubeState {
        var cur = this
        for (m in moves) {
            cur = cur.applyMove(m)
        }
        return cur
    }

    private fun rotateFaceCW(faceIdx: Int) {
        val old = faces[faceIdx].copyOf()
        for (r in 0 until n) {
            for (c in 0 until n) {
                faces[faceIdx][c * n + (n - 1 - r)] = old[r * n + c]
            }
        }
    }

    private fun rotateFaceCCW(faceIdx: Int) {
        val old = faces[faceIdx].copyOf()
        for (r in 0 until n) {
            for (c in 0 until n) {
                faces[faceIdx][(n - 1 - c) * n + r] = old[r * n + c]
            }
        }
    }

    private fun rotateLayerCW(face: Char, layer: Int) {
        when (face) {
            'U' -> {
                if (layer == 0) rotateFaceCW(0)
                if (layer == n - 1) rotateFaceCCW(3)
                rotateSliceFromU(layer)
            }
            'D' -> {
                if (layer == 0) rotateFaceCW(3)
                if (layer == n - 1) rotateFaceCCW(0)
                rotateSliceFromD(layer)
            }
            'R' -> {
                if (layer == 0) rotateFaceCW(1)
                if (layer == n - 1) rotateFaceCCW(4)
                rotateSliceFromR(layer)
            }
            'L' -> {
                if (layer == 0) rotateFaceCW(4)
                if (layer == n - 1) rotateFaceCCW(1)
                rotateSliceFromL(layer)
            }
            'F' -> {
                if (layer == 0) rotateFaceCW(2)
                if (layer == n - 1) rotateFaceCCW(5)
                rotateSliceFromF(layer)
            }
            'B' -> {
                if (layer == 0) rotateFaceCW(5)
                if (layer == n - 1) rotateFaceCCW(2)
                rotateSliceFromB(layer)
            }
        }
    }

    private fun rotateSliceFromU(layer: Int) {
        // U CW: F[layer,*] <- R[layer,*] <- B[layer,*] <- L[layer,*] <- F[layer,*]
        for (i in 0 until n) {
            val tmp = get(2, layer, i)
            set(2, layer, i, get(1, layer, i))
            set(1, layer, i, get(5, layer, i))
            set(5, layer, i, get(4, layer, i))
            set(4, layer, i, tmp)
        }
    }

    private fun rotateSliceFromD(layer: Int) {
        val r = n - 1 - layer
        // D CW: F[r,*] <- L[r,*] <- B[r,*] <- R[r,*] <- F[r,*]
        for (i in 0 until n) {
            val tmp = get(2, r, i)
            set(2, r, i, get(4, r, i))
            set(4, r, i, get(5, r, i))
            set(5, r, i, get(1, r, i))
            set(1, r, i, tmp)
        }
    }

    private fun rotateSliceFromR(layer: Int) {
        val c = n - 1 - layer
        val bc = layer
        // R CW: U[*,c] <- F[*,c] <- D[*,c] <- B[n-1-*,bc] <- U[*,c]
        for (i in 0 until n) {
            val tmp = get(0, i, c)
            set(0, i, c, get(2, i, c))
            set(2, i, c, get(3, i, c))
            set(3, i, c, get(5, n - 1 - i, bc))
            set(5, n - 1 - i, bc, tmp)
        }
    }

    private fun rotateSliceFromL(layer: Int) {
        val c = layer
        val bc = n - 1 - layer
        // L CW: U[*,c] <- B[n-1-*,bc] <- D[*,c] <- F[*,c] <- U[*,c]
        for (i in 0 until n) {
            val tmp = get(0, i, c)
            set(0, i, c, get(5, n - 1 - i, bc))
            set(5, n - 1 - i, bc, get(3, i, c))
            set(3, i, c, get(2, i, c))
            set(2, i, c, tmp)
        }
    }

    private fun rotateSliceFromF(layer: Int) {
        val ur = n - 1 - layer
        val dr = layer
        val lc = n - 1 - layer
        val rc = layer
        // F CW: U[ur,i] <- L[n-1-i,lc] <- D[dr,n-1-i] <- R[i,rc] <- U[ur,i]
        for (i in 0 until n) {
            val tmp = get(0, ur, i)
            set(0, ur, i, get(4, n - 1 - i, lc))
            set(4, n - 1 - i, lc, get(3, dr, n - 1 - i))
            set(3, dr, n - 1 - i, get(1, i, rc))
            set(1, i, rc, tmp)
        }
    }

    private fun rotateSliceFromB(layer: Int) {
        val ur = layer
        val dr = n - 1 - layer
        val lc = layer
        val rc = n - 1 - layer
        // B CW: U[ur,i] <- R[i,rc] <- D[dr,n-1-i] <- L[n-1-i,lc] <- U[ur,i]
        for (i in 0 until n) {
            val tmp = get(0, ur, i)
            set(0, ur, i, get(1, i, rc))
            set(1, i, rc, get(3, dr, n - 1 - i))
            set(3, dr, n - 1 - i, get(4, n - 1 - i, lc))
            set(4, n - 1 - i, lc, tmp)
        }
    }

    private fun rotateCubeX() {
        rotateFaceCW(1)
        rotateFaceCCW(4)
        for (layer in 0 until n) rotateSliceFromR(layer)
    }

    private fun rotateCubeY() {
        rotateFaceCW(0)
        rotateFaceCCW(3)
        for (layer in 0 until n) rotateSliceFromU(layer)
    }

    private fun rotateCubeZ() {
        rotateFaceCW(2)
        rotateFaceCCW(5)
        for (layer in 0 until n) rotateSliceFromF(layer)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NxNCubeState) return false
        if (n != other.n) return false
        for (f in 0 until 6) {
            if (!faces[f].contentEquals(other.faces[f])) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var result = n
        for (f in 0 until 6) result = 31 * result + faces[f].contentHashCode()
        return result
    }

    companion object {
        fun solved(n: Int): NxNCubeState = NxNCubeState(
            n = n,
            faces = Array(6) { f ->
                val color = FaceId.entries[f].defaultColor
                Array(n * n) { color }
            }
        )

        fun empty(n: Int): NxNCubeState = NxNCubeState(
            n = n,
            faces = Array(6) { f ->
                Array(n * n) { idx ->
                    if (n % 2 == 1 && idx == (n * n) / 2) FaceId.entries[f].defaultColor
                    else CubeColor.UNASSIGNED
                }
            }
        )

        fun deserialize(n: Int, raw: String): NxNCubeState? {
            if (raw.length != 6 * n * n) return null
            return NxNCubeState(
                n = n,
                faces = Array(6) { f ->
                    Array(n * n) { i ->
                        CubeColor.fromCode(raw[f * n * n + i])
                    }
                }
            )
        }
    }
}
