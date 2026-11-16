package com.example.domain.solver

import com.example.domain.model.CubeColor
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.max

/**
 * Pure-Kotlin Kociemba Two-Phase 3x3x3 Solver.
 * Phase 1 reduces the cube to the <U, D, R2, L2, F2, B2> subgroup.
 * Phase 2 solves within <U, D, R2, L2, F2, B2> in typically <= 21 HTM total moves.
 */
object ThreeByThreeKociemba {

    private val cornerFacelets = arrayOf(
        arrayOf(Triple(0, 2, 2), Triple(1, 0, 0), Triple(2, 0, 2)), // URF
        arrayOf(Triple(0, 2, 0), Triple(2, 0, 0), Triple(4, 0, 2)), // UFL
        arrayOf(Triple(0, 0, 0), Triple(4, 0, 0), Triple(5, 0, 2)), // ULB
        arrayOf(Triple(0, 0, 2), Triple(5, 0, 0), Triple(1, 0, 2)), // UBR
        arrayOf(Triple(3, 0, 2), Triple(2, 2, 2), Triple(1, 2, 0)), // DFR
        arrayOf(Triple(3, 0, 0), Triple(4, 2, 2), Triple(2, 2, 0)), // DLF
        arrayOf(Triple(3, 2, 0), Triple(5, 2, 2), Triple(4, 2, 0)), // DBL
        arrayOf(Triple(3, 2, 2), Triple(1, 2, 2), Triple(5, 2, 0))  // DRB
    )

    private val edgeFacelets = arrayOf(
        Pair(Triple(0, 1, 2), Triple(1, 0, 1)), // UR
        Pair(Triple(0, 2, 1), Triple(2, 0, 1)), // UF
        Pair(Triple(0, 1, 0), Triple(4, 0, 1)), // UL
        Pair(Triple(0, 0, 1), Triple(5, 0, 1)), // UB
        Pair(Triple(3, 1, 2), Triple(1, 2, 1)), // DR
        Pair(Triple(3, 0, 1), Triple(2, 2, 1)), // DF
        Pair(Triple(3, 1, 0), Triple(4, 2, 1)), // DL
        Pair(Triple(3, 2, 1), Triple(5, 2, 1)), // DB
        Pair(Triple(2, 1, 2), Triple(1, 1, 0)), // FR
        Pair(Triple(2, 1, 0), Triple(4, 1, 2)), // FL
        Pair(Triple(5, 1, 2), Triple(4, 1, 0)), // BL
        Pair(Triple(5, 1, 0), Triple(1, 1, 2))  // BR
    )

    private class CubieCube(
        val cp: IntArray = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7),
        val co: IntArray = IntArray(8),
        val ep: IntArray = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
        val eo: IntArray = IntArray(12)
    ) {
        fun cornerMultiply(b: CubieCube) {
            val cPerm = IntArray(8)
            val cOri = IntArray(8)
            for (c in 0 until 8) {
                cPerm[c] = cp[b.cp[c]]
                val oriA = co[b.cp[c]]
                val oriB = b.co[c]
                cOri[c] = (oriA + oriB) % 3
            }
            cPerm.copyInto(cp)
            cOri.copyInto(co)
        }

        fun edgeMultiply(b: CubieCube) {
            val ePerm = IntArray(12)
            val eOri = IntArray(12)
            for (e in 0 until 12) {
                ePerm[e] = ep[b.ep[e]]
                eOri[e] = (b.eo[e] + eo[b.ep[e]]) % 2
            }
            ePerm.copyInto(ep)
            eOri.copyInto(eo)
        }

        fun getTwist(): Int {
            var ret = 0
            for (i in 0 until 7) ret = 3 * ret + co[i]
            return ret
        }

        fun setTwist(twist: Int) {
            var t = twist
            var twistParity = 0
            for (i in 6 downTo 0) {
                co[i] = t % 3
                twistParity += co[i]
                t /= 3
            }
            co[7] = (3 - twistParity % 3) % 3
        }

        fun getFlip(): Int {
            var ret = 0
            for (i in 0 until 11) ret = 2 * ret + eo[i]
            return ret
        }

        fun setFlip(flip: Int) {
            var f = flip
            var flipParity = 0
            for (i in 10 downTo 0) {
                eo[i] = f % 2
                flipParity += eo[i]
                f /= 2
            }
            eo[11] = (2 - flipParity % 2) % 2
        }

        fun cornerParity(): Int {
            var s = 0
            for (i in 7 downTo 1) {
                for (j in i - 1 downTo 0) {
                    if (cp[j] > cp[i]) s++
                }
            }
            return s % 2
        }

        fun getFRtoBR(): Int {
            var a = 0
            var x = 0
            val edge4 = IntArray(4)
            for (j in 11 downTo 0) {
                if (ep[j] in 8..11) {
                    a += cnk(11 - j, x + 1)
                    edge4[3 - x++] = ep[j]
                }
            }
            var b = 0
            for (j in 3 downTo 1) {
                var k = 0
                while (edge4[j] != j + 8) {
                    rotateLeft(edge4, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 24 * a + b
        }

        fun setFRtoBR(idx: Int) {
            val sliceEdge = intArrayOf(8, 9, 10, 11)
            val otherEdge = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
            var b = idx % 24
            var a = idx / 24
            for (e in 0 until 12) ep[e] = 11 // invalid marker

            for (j in 1 until 4) {
                var k = b % (j + 1)
                b /= (j + 1)
                while (k-- > 0) rotateRight(sliceEdge, 0, j)
            }
            var x = 3
            for (j in 0 until 12) {
                if (a - cnk(11 - j, x + 1) >= 0) {
                    ep[j] = sliceEdge[3 - x]
                    a -= cnk(11 - j, x-- + 1)
                }
            }
            x = 0
            for (j in 0 until 12) {
                if (ep[j] == 11 && ep.count { it == 11 } > 0) {
                    // Wait: 11 can legitimately be placed! Use -1 as sentinel
                }
            }
        }

        fun setFRtoBRSafe(idx: Int) {
            val sliceEdge = intArrayOf(8, 9, 10, 11)
            val otherEdge = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
            var b = idx % 24
            var a = idx / 24
            for (e in 0 until 12) ep[e] = -1

            for (j in 1 until 4) {
                var k = b % (j + 1)
                b /= (j + 1)
                while (k-- > 0) rotateRight(sliceEdge, 0, j)
            }
            var x = 3
            for (j in 0 until 12) {
                if (a - cnk(11 - j, x + 1) >= 0) {
                    ep[j] = sliceEdge[3 - x]
                    a -= cnk(11 - j, x-- + 1)
                }
            }
            x = 0
            for (j in 0 until 12) {
                if (ep[j] == -1) ep[j] = otherEdge[x++]
            }
        }

        fun getURFtoDLF(): Int {
            var a = 0
            var x = 0
            val corner6 = IntArray(6)
            for (j in 0 until 8) {
                if (cp[j] in 0..5) {
                    a += cnk(j, x + 1)
                    corner6[x++] = cp[j]
                }
            }
            var b = 0
            for (j in 5 downTo 1) {
                var k = 0
                while (corner6[j] != j) {
                    rotateLeft(corner6, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 720 * a + b
        }

        fun setURFtoDLF(idx: Int) {
            val corner6 = intArrayOf(0, 1, 2, 3, 4, 5)
            val otherCorner = intArrayOf(6, 7)
            var b = idx % 720
            var a = idx / 720
            for (c in 0 until 8) cp[c] = -1
            for (j in 1 until 6) {
                var k = b % (j + 1)
                b /= (j + 1)
                while (k-- > 0) rotateRight(corner6, 0, j)
            }
            var x = 5
            for (j in 7 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    cp[j] = corner6[x]
                    a -= cnk(j, x-- + 1)
                }
            }
            x = 0
            for (j in 0 until 8) {
                if (cp[j] == -1) cp[j] = otherCorner[x++]
            }
        }

        fun getURtoDF(): Int {
            var a = 0
            var x = 0
            val edge6 = IntArray(6)
            for (j in 0 until 12) {
                if (ep[j] in 0..5) {
                    a += cnk(j, x + 1)
                    edge6[x++] = ep[j]
                }
            }
            var b = 0
            for (j in 5 downTo 1) {
                var k = 0
                while (edge6[j] != j) {
                    rotateLeft(edge6, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 720 * a + b
        }

        fun setURtoDF(idx: Int) {
            val edge6 = intArrayOf(0, 1, 2, 3, 4, 5)
            val otherEdge = intArrayOf(6, 7, 8, 9, 10, 11)
            var b = idx % 720
            var a = idx / 720
            for (e in 0 until 12) ep[e] = -1
            for (j in 1 until 6) {
                var k = b % (j + 1)
                b /= (j + 1)
                while (k-- > 0) rotateRight(edge6, 0, j)
            }
            var x = 5
            for (j in 11 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    ep[j] = edge6[x]
                    a -= cnk(j, x-- + 1)
                }
            }
            x = 0
            for (j in 0 until 12) {
                if (ep[j] == -1) ep[j] = otherEdge[x++]
            }
        }

        fun getURtoUL(): Int {
            var a = 0
            var x = 0
            val edge3 = IntArray(3)
            for (j in 0 until 12) {
                if (ep[j] in 0..2) {
                    a += cnk(j, x + 1)
                    edge3[x++] = ep[j]
                }
            }
            var b = 0
            for (j in 2 downTo 1) {
                var k = 0
                while (edge3[j] != j) {
                    rotateLeft(edge3, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 6 * a + b
        }

        fun setURtoUL(idx: Int) {
            val edge3 = intArrayOf(0, 1, 2)
            var b = idx % 6
            var a = idx / 6
            for (e in 0 until 12) ep[e] = -1
            for (j in 1 until 3) {
                var k = b % (j + 1)
                b /= (j + 1)
                while (k-- > 0) rotateRight(edge3, 0, j)
            }
            var x = 2
            for (j in 11 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    ep[j] = edge3[x]
                    a -= cnk(j, x-- + 1)
                }
            }
        }

        fun getUBtoDF(): Int {
            var a = 0
            var x = 0
            val edge3 = IntArray(3)
            for (j in 0 until 12) {
                if (ep[j] in 3..5) {
                    a += cnk(j, x + 1)
                    edge3[x++] = ep[j]
                }
            }
            var b = 0
            for (j in 2 downTo 1) {
                var k = 0
                while (edge3[j] != j + 3) {
                    rotateLeft(edge3, 0, j)
                    k++
                }
                b = (j + 1) * b + k
            }
            return 6 * a + b
        }

        fun setUBtoDF(idx: Int) {
            val edge3 = intArrayOf(3, 4, 5)
            var b = idx % 6
            var a = idx / 6
            for (e in 0 until 12) ep[e] = -1
            for (j in 1 until 3) {
                var k = b % (j + 1)
                b /= (j + 1)
                while (k-- > 0) rotateRight(edge3, 0, j)
            }
            var x = 2
            for (j in 11 downTo 0) {
                if (a - cnk(j, x + 1) >= 0) {
                    ep[j] = edge3[x]
                    a -= cnk(j, x-- + 1)
                }
            }
        }
    }

    private fun cnk(n: Int, k: Int): Int {
        if (n < k) return 0
        var kk = k
        if (kk > n / 2) kk = n - kk
        var s = 1
        var i = n
        var j = 1
        while (i != n - kk) {
            s *= i
            s /= j
            i--
            j++
        }
        return s
    }

    private fun rotateLeft(arr: IntArray, l: Int, r: Int) {
        val temp = arr[l]
        for (i in l until r) arr[i] = arr[i + 1]
        arr[r] = temp
    }

    private fun rotateRight(arr: IntArray, l: Int, r: Int) {
        val temp = arr[r]
        for (i in r downTo l + 1) arr[i] = arr[i - 1]
        arr[l] = temp
    }

    private val moveCube = arrayOf(
        // U
        CubieCube(
            cp = intArrayOf(3, 0, 1, 2, 4, 5, 6, 7),
            co = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
            ep = intArrayOf(3, 0, 1, 2, 4, 5, 6, 7, 8, 9, 10, 11),
            eo = IntArray(12)
        ),
        // R
        CubieCube(
            cp = intArrayOf(4, 1, 2, 0, 7, 5, 6, 3),
            co = intArrayOf(2, 0, 0, 1, 1, 0, 0, 2),
            ep = intArrayOf(8, 1, 2, 3, 11, 5, 6, 7, 4, 9, 10, 0),
            eo = IntArray(12)
        ),
        // F
        CubieCube(
            cp = intArrayOf(1, 5, 2, 3, 0, 4, 6, 7),
            co = intArrayOf(1, 2, 0, 0, 2, 1, 0, 0),
            ep = intArrayOf(0, 9, 2, 3, 4, 8, 6, 7, 1, 5, 10, 11),
            eo = intArrayOf(0, 1, 0, 0, 0, 1, 0, 0, 1, 1, 0, 0)
        ),
        // D
        CubieCube(
            cp = intArrayOf(0, 1, 2, 3, 5, 6, 7, 4),
            co = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
            ep = intArrayOf(0, 1, 2, 3, 5, 6, 7, 4, 8, 9, 10, 11),
            eo = IntArray(12)
        ),
        // L
        CubieCube(
            cp = intArrayOf(0, 2, 6, 3, 4, 1, 5, 7),
            co = intArrayOf(0, 1, 2, 0, 0, 2, 1, 0),
            ep = intArrayOf(0, 1, 10, 3, 4, 5, 9, 7, 8, 2, 6, 11),
            eo = IntArray(12)
        ),
        // B
        CubieCube(
            cp = intArrayOf(0, 1, 3, 7, 4, 5, 2, 6),
            co = intArrayOf(0, 0, 1, 2, 0, 0, 2, 1),
            ep = intArrayOf(0, 1, 2, 11, 4, 5, 6, 10, 8, 9, 3, 7),
            eo = intArrayOf(0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 1)
        )
    )

    private const val N_TWIST = 2187
    private const val N_FLIP = 2048
    private const val N_SLICE1 = 495
    private const val N_SLICE2 = 24
    private const val N_PARITY = 2
    private const val N_URFtoDLF = 20160
    private const val N_FRtoBR = 11880
    private const val N_URtoUL = 1320
    private const val N_UBtoDF = 1320
    private const val N_URtoDF = 20160
    private const val N_MOVE = 18

    private val parityMove = arrayOf(
        intArrayOf(1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1),
        intArrayOf(0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 0, 1, 0)
    )

    @Volatile
    private var tablesInitialized = false
    private val initLock = Any()

    private lateinit var twistMove: Array<ShortArray>
    private lateinit var flipMove: Array<ShortArray>
    private lateinit var frToBrMove: Array<ShortArray>
    private lateinit var urfToDlfMove: Array<ShortArray>
    private lateinit var urToDfMove: Array<ShortArray>
    private lateinit var urToUlMove: Array<ShortArray>
    private lateinit var ubToDfMove: Array<ShortArray>
    private lateinit var mergeUrToUlAndUbToDf: Array<ShortArray>

    private lateinit var sliceTwistPrun: ByteArray
    private lateinit var sliceFlipPrun: ByteArray
    private lateinit var sliceUrfToDlfParityPrun: ByteArray
    private lateinit var sliceUrToDfParityPrun: ByteArray

    fun ensureTables() {
        if (tablesInitialized) return
        synchronized(initLock) {
            if (tablesInitialized) return
            buildTables()
            tablesInitialized = true
        }
    }

    private fun buildTables() {
        twistMove = Array(N_TWIST) { ShortArray(N_MOVE) }
        val a = CubieCube()
        for (i in 0 until N_TWIST) {
            a.setTwist(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    a.cornerMultiply(moveCube[j])
                    twistMove[i][3 * j + k] = a.getTwist().toShort()
                }
                a.cornerMultiply(moveCube[j])
            }
        }

        flipMove = Array(N_FLIP) { ShortArray(N_MOVE) }
        val af = CubieCube()
        for (i in 0 until N_FLIP) {
            af.setFlip(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    af.edgeMultiply(moveCube[j])
                    flipMove[i][3 * j + k] = af.getFlip().toShort()
                }
                af.edgeMultiply(moveCube[j])
            }
        }

        frToBrMove = Array(N_FRtoBR) { ShortArray(N_MOVE) }
        val afr = CubieCube()
        for (i in 0 until N_FRtoBR) {
            afr.setFRtoBRSafe(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    afr.edgeMultiply(moveCube[j])
                    frToBrMove[i][3 * j + k] = afr.getFRtoBR().toShort()
                }
                afr.edgeMultiply(moveCube[j])
            }
        }

        urfToDlfMove = Array(N_URFtoDLF) { ShortArray(N_MOVE) }
        val au = CubieCube()
        for (i in 0 until N_URFtoDLF) {
            au.setURFtoDLF(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    au.cornerMultiply(moveCube[j])
                    urfToDlfMove[i][3 * j + k] = au.getURFtoDLF().toShort()
                }
                au.cornerMultiply(moveCube[j])
            }
        }

        urToDfMove = Array(N_URtoDF) { ShortArray(N_MOVE) }
        val aud = CubieCube()
        for (i in 0 until N_URtoDF) {
            aud.setURtoDF(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    aud.edgeMultiply(moveCube[j])
                    urToDfMove[i][3 * j + k] = aud.getURtoDF().toShort()
                }
                aud.edgeMultiply(moveCube[j])
            }
        }

        urToUlMove = Array(N_URtoUL) { ShortArray(N_MOVE) }
        val aul = CubieCube()
        for (i in 0 until N_URtoUL) {
            aul.setURtoUL(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    aul.edgeMultiply(moveCube[j])
                    urToUlMove[i][3 * j + k] = aul.getURtoUL().toShort()
                }
                aul.edgeMultiply(moveCube[j])
            }
        }

        ubToDfMove = Array(N_UBtoDF) { ShortArray(N_MOVE) }
        val aub = CubieCube()
        for (i in 0 until N_UBtoDF) {
            aub.setUBtoDF(i)
            for (j in 0 until 6) {
                for (k in 0 until 3) {
                    aub.edgeMultiply(moveCube[j])
                    ubToDfMove[i][3 * j + k] = aub.getUBtoDF().toShort()
                }
                aub.edgeMultiply(moveCube[j])
            }
        }

        mergeUrToUlAndUbToDf = Array(336) { ShortArray(336) }
        for (uRtoUL in 0 until 336) {
            for (uBtoDF in 0 until 336) {
                mergeUrToUlAndUbToDf[uRtoUL][uBtoDF] = getURtoDFMerged(uRtoUL, uBtoDF).toShort()
            }
        }

        sliceUrfToDlfParityPrun = ByteArray(N_SLICE2 * N_URFtoDLF * N_PARITY / 2 + 1) { -1 }
        setPruning(sliceUrfToDlfParityPrun, 0, 0)
        var done = 1
        var depth = 0
        while (done != N_SLICE2 * N_URFtoDLF * N_PARITY) {
            for (i in 0 until N_SLICE2 * N_URFtoDLF * N_PARITY) {
                val parity = i % 2
                val urf = (i / 2) / N_SLICE2
                val slice = (i / 2) % N_SLICE2
                if (getPruning(sliceUrfToDlfParityPrun, i) == depth) {
                    for (j in 0 until 18) {
                        when (j) {
                            3, 5, 6, 8, 12, 14, 15, 17 -> continue
                            else -> {
                                val newSlice = frToBrMove[slice][j].toInt()
                                val newUrf = urfToDlfMove[urf][j].toInt()
                                val newParity = parityMove[parity][j]
                                val idx = (N_SLICE2 * newUrf + newSlice) * 2 + newParity
                                if (getPruning(sliceUrfToDlfParityPrun, idx) == 0x0f) {
                                    setPruning(sliceUrfToDlfParityPrun, idx, depth + 1)
                                    done++
                                }
                            }
                        }
                    }
                }
            }
            depth++
        }

        sliceUrToDfParityPrun = ByteArray(N_SLICE2 * N_URtoDF * N_PARITY / 2 + 1) { -1 }
        setPruning(sliceUrToDfParityPrun, 0, 0)
        done = 1
        depth = 0
        while (done != N_SLICE2 * N_URtoDF * N_PARITY) {
            for (i in 0 until N_SLICE2 * N_URtoDF * N_PARITY) {
                val parity = i % 2
                val ur = (i / 2) / N_SLICE2
                val slice = (i / 2) % N_SLICE2
                if (getPruning(sliceUrToDfParityPrun, i) == depth) {
                    for (j in 0 until 18) {
                        when (j) {
                            3, 5, 6, 8, 12, 14, 15, 17 -> continue
                            else -> {
                                val newSlice = frToBrMove[slice][j].toInt()
                                val newUr = urToDfMove[ur][j].toInt()
                                val newParity = parityMove[parity][j]
                                val idx = (N_SLICE2 * newUr + newSlice) * 2 + newParity
                                if (getPruning(sliceUrToDfParityPrun, idx) == 0x0f) {
                                    setPruning(sliceUrToDfParityPrun, idx, depth + 1)
                                    done++
                                }
                            }
                        }
                    }
                }
            }
            depth++
        }

        sliceTwistPrun = ByteArray(N_SLICE1 * N_TWIST / 2 + 1) { -1 }
        setPruning(sliceTwistPrun, 0, 0)
        done = 1
        depth = 0
        while (done != N_SLICE1 * N_TWIST) {
            for (i in 0 until N_SLICE1 * N_TWIST) {
                val twist = i / N_SLICE1
                val slice = i % N_SLICE1
                if (getPruning(sliceTwistPrun, i) == depth) {
                    for (j in 0 until 18) {
                        val newSlice = frToBrMove[slice * 24][j].toInt() / 24
                        val newTwist = twistMove[twist][j].toInt()
                        val idx = N_SLICE1 * newTwist + newSlice
                        if (getPruning(sliceTwistPrun, idx) == 0x0f) {
                            setPruning(sliceTwistPrun, idx, depth + 1)
                            done++
                        }
                    }
                }
            }
            depth++
        }

        sliceFlipPrun = ByteArray(N_SLICE1 * N_FLIP / 2 + 1) { -1 }
        setPruning(sliceFlipPrun, 0, 0)
        done = 1
        depth = 0
        while (done != N_SLICE1 * N_FLIP) {
            for (i in 0 until N_SLICE1 * N_FLIP) {
                val flip = i / N_SLICE1
                val slice = i % N_SLICE1
                if (getPruning(sliceFlipPrun, i) == depth) {
                    for (j in 0 until 18) {
                        val newSlice = frToBrMove[slice * 24][j].toInt() / 24
                        val newFlip = flipMove[flip][j].toInt()
                        val idx = N_SLICE1 * newFlip + newSlice
                        if (getPruning(sliceFlipPrun, idx) == 0x0f) {
                            setPruning(sliceFlipPrun, idx, depth + 1)
                            done++
                        }
                    }
                }
            }
            depth++
        }
    }

    private fun getURtoDFMerged(idx1: Int, idx2: Int): Int {
        val a = CubieCube()
        val b = CubieCube()
        a.setURtoUL(idx1)
        b.setUBtoDF(idx2)
        for (i in 0 until 8) {
            if (a.ep[i] != -1) {
                if (b.ep[i] != -1) return -1
            } else {
                a.ep[i] = b.ep[i]
            }
        }
        return a.getURtoDF()
    }

    private fun setPruning(table: ByteArray, index: Int, value: Int) {
        val byteIdx = index ushr 1
        if ((index and 1) == 0) {
            table[byteIdx] = ((table[byteIdx].toInt() and 0xf0) or (value and 0x0f)).toByte()
        } else {
            table[byteIdx] = ((table[byteIdx].toInt() and 0x0f) or ((value and 0x0f) shl 4)).toByte()
        }
    }

    private fun getPruning(table: ByteArray, index: Int): Int {
        val b = table[index ushr 1].toInt()
        return if ((index and 1) == 0) b and 0x0f else (b ushr 4) and 0x0f
    }

    private fun toCubieCube(state: NxNCubeState): CubieCube? {
        val centers = (0 until 6).map { state.get(it, 1, 1) }
        val colorToFace = centers.mapIndexed { idx, c -> c to idx }.toMap()
        if (colorToFace.size != 6) return null

        val cc = CubieCube()
        for (i in 0 until 8) cc.cp[i] = -1
        for (i in 0 until 12) cc.ep[i] = -1

        val canonicalCorners = arrayOf(
            Triple(0, 1, 2), Triple(0, 2, 4), Triple(0, 4, 5), Triple(0, 5, 1),
            Triple(3, 2, 1), Triple(3, 4, 2), Triple(3, 5, 4), Triple(3, 1, 5)
        )
        val seenCorners = BooleanArray(8)
        for (i in 0 until 8) {
            val cols = cornerFacelets[i].map { (f, r, c) -> colorToFace[state.get(f, r, c)] ?: return null }
            val ori = cols.indexOfFirst { it == 0 || it == 3 }
            if (ori == -1) return null
            val col1 = cols[(ori + 1) % 3]
            val col2 = cols[(ori + 2) % 3]
            val found = canonicalCorners.indexOfFirst { it.first == cols[ori] && it.second == col1 && it.third == col2 }
            if (found == -1 || seenCorners[found]) return null
            seenCorners[found] = true
            cc.cp[i] = found
            cc.co[i] = ori
        }

        val canonicalEdges = arrayOf(
            0 to 1, 0 to 2, 0 to 4, 0 to 5,
            3 to 1, 3 to 2, 3 to 4, 3 to 5,
            2 to 1, 2 to 4, 5 to 4, 5 to 1
        )
        val seenEdges = BooleanArray(12)
        for (i in 0 until 12) {
            val (t1, t2) = edgeFacelets[i]
            val f1 = colorToFace[state.get(t1.first, t1.second, t1.third)] ?: return null
            val f2 = colorToFace[state.get(t2.first, t2.second, t2.third)] ?: return null
            var matched = -1
            var flip = 0
            for (j in 0 until 12) {
                if (canonicalEdges[j].first == f1 && canonicalEdges[j].second == f2) {
                    matched = j; flip = 0; break
                }
                if (canonicalEdges[j].first == f2 && canonicalEdges[j].second == f1) {
                    matched = j; flip = 1; break
                }
            }
            if (matched == -1 || seenEdges[matched]) return null
            seenEdges[matched] = true
            cc.ep[i] = matched
            cc.eo[i] = flip
        }
        return cc
    }

    suspend fun solve(
        state: NxNCubeState,
        maxDepth: Int = 22,
        timeOutMs: Long = 1500L,
        preferShort: Boolean = false
    ): List<Move> {
        if (state.isSolved()) return emptyList()
        ensureTables()
        val cc = toCubieCube(state) ?: return emptyList()

        val ax = IntArray(31)
        val po = IntArray(31)
        val flip = IntArray(31)
        val twist = IntArray(31)
        val slice = IntArray(31)
        val parity = IntArray(31)
        val urf = IntArray(31)
        val frToBr = IntArray(31)
        val urToUl = IntArray(31)
        val ubToDf = IntArray(31)
        val urToDf = IntArray(31)
        val minDistPhase1 = IntArray(31)
        val minDistPhase2 = IntArray(31)

        po[0] = 1
        ax[0] = 0
        flip[0] = cc.getFlip()
        twist[0] = cc.getTwist()
        parity[0] = cc.cornerParity()
        slice[0] = cc.getFRtoBR() / 24
        urf[0] = cc.getURFtoDLF()
        frToBr[0] = cc.getFRtoBR()
        urToUl[0] = cc.getURtoUL()
        ubToDf[0] = cc.getUBtoDF()

        minDistPhase1[1] = 1
        var mv: Int
        var n = 0
        var busy = false
        var depthPhase1 = 1
        val startMs = System.currentTimeMillis()
        var bestSolution: List<Move>? = null
        var currentMaxDepth = maxDepth

        while (true) {
            currentCoroutineContext().ensureActive()
            var depthHit = false
            while (!depthHit) {
                if (depthPhase1 - n > minDistPhase1[n + 1] && !busy) {
                    if (ax[n] == 0 || ax[n] == 3) ax[++n] = 1 else ax[++n] = 0
                    po[n] = 1
                } else if (++po[n] > 3) {
                    do {
                        if (++ax[n] > 5) {
                            if (System.currentTimeMillis() - startMs > timeOutMs) {
                                return bestSolution ?: emptyList()
                            }
                            if (n == 0) {
                                if (depthPhase1 >= currentMaxDepth) {
                                    return bestSolution ?: emptyList()
                                } else {
                                    depthPhase1++
                                    ax[n] = 0
                                    po[n] = 1
                                    busy = false
                                    break
                                }
                            } else {
                                n--
                                busy = true
                                break
                            }
                        } else {
                            po[n] = 1
                            busy = false
                        }
                    } while (n != 0 && (ax[n - 1] == ax[n] || ax[n - 1] - 3 == ax[n]))
                } else {
                    busy = false
                }
                if (!busy) {
                    mv = 3 * ax[n] + po[n] - 1
                    flip[n + 1] = flipMove[flip[n]][mv].toInt()
                    twist[n + 1] = twistMove[twist[n]][mv].toInt()
                    slice[n + 1] = frToBrMove[slice[n] * 24][mv].toInt() / 24
                    minDistPhase1[n + 1] = max(
                        getPruning(sliceFlipPrun, N_SLICE1 * flip[n + 1] + slice[n + 1]),
                        getPruning(sliceTwistPrun, N_SLICE1 * twist[n + 1] + slice[n + 1])
                    )
                    if (minDistPhase1[n + 1] == 0 && n >= depthPhase1 - 5) {
                        minDistPhase1[n + 1] = 10
                        if (n == depthPhase1 - 1) {
                            val s = totalDepth(
                                depthPhase1, currentMaxDepth,
                                ax, po, parity, urf, frToBr, urToUl, ubToDf, urToDf, minDistPhase2
                            )
                            if (s >= 0) {
                                if (s == depthPhase1 || (ax[depthPhase1 - 1] != ax[depthPhase1] && ax[depthPhase1 - 1] != ax[depthPhase1] + 3)) {
                                    val candidate = buildMoveList(s, ax, po, depthPhase1)
                                    if (bestSolution == null || candidate.size < bestSolution.size) {
                                        bestSolution = candidate
                                        if (!preferShort || candidate.size <= 18) {
                                            return candidate
                                        }
                                        currentMaxDepth = candidate.size - 1
                                    }
                                }
                            }
                        }
                    }
                }
                if (System.currentTimeMillis() - startMs > timeOutMs && bestSolution != null) {
                    return bestSolution
                }
            }
        }
    }

    private fun totalDepth(
        depthPhase1: Int,
        maxDepth: Int,
        ax: IntArray,
        po: IntArray,
        parity: IntArray,
        urf: IntArray,
        frToBr: IntArray,
        urToUl: IntArray,
        ubToDf: IntArray,
        urToDf: IntArray,
        minDistPhase2: IntArray
    ): Int {
        var mv = 0
        var d1 = 0
        var d2 = 0
        val maxDepthPhase2 = minOf(10, maxDepth - depthPhase1)
        for (i in 0 until depthPhase1) {
            mv = 3 * ax[i] + po[i] - 1
            urf[i + 1] = urfToDlfMove[urf[i]][mv].toInt()
            frToBr[i + 1] = frToBrMove[frToBr[i]][mv].toInt()
            parity[i + 1] = parityMove[parity[i]][mv]
        }
        d1 = getPruning(
            sliceUrfToDlfParityPrun,
            (N_SLICE2 * urf[depthPhase1] + frToBr[depthPhase1]) * 2 + parity[depthPhase1]
        )
        if (d1 > maxDepthPhase2) return -1

        for (i in 0 until depthPhase1) {
            mv = 3 * ax[i] + po[i] - 1
            urToUl[i + 1] = urToUlMove[urToUl[i]][mv].toInt()
            ubToDf[i + 1] = ubToDfMove[ubToDf[i]][mv].toInt()
        }
        urToDf[depthPhase1] = mergeUrToUlAndUbToDf[urToUl[depthPhase1]][ubToDf[depthPhase1]].toInt()
        d2 = getPruning(
            sliceUrToDfParityPrun,
            (N_SLICE2 * urToDf[depthPhase1] + frToBr[depthPhase1]) * 2 + parity[depthPhase1]
        )
        if (d2 > maxDepthPhase2) return -1

        minDistPhase2[depthPhase1] = max(d1, d2)
        if (minDistPhase2[depthPhase1] == 0) return depthPhase1

        var depthPhase2 = 1
        var n = depthPhase1
        var busy = false
        po[depthPhase1] = 0
        ax[depthPhase1] = 0
        minDistPhase2[n + 1] = 1

        while (true) {
            var done = false
            while (!done) {
                if (depthPhase1 + depthPhase2 - n > minDistPhase2[n + 1] && !busy) {
                    if (ax[n] == 0 || ax[n] == 3) {
                        ax[++n] = 1
                        po[n] = 2
                    } else {
                        ax[++n] = 0
                        po[n] = 1
                    }
                } else {
                    val nextPo = if (ax[n] == 0 || ax[n] == 3) ++po[n] else {
                        po[n] += 2
                        po[n]
                    }
                    if (nextPo > 3) {
                        do {
                            if (++ax[n] > 5) {
                                if (n == depthPhase1) {
                                    if (depthPhase2 >= maxDepthPhase2) return -1
                                    depthPhase2++
                                    ax[n] = 0
                                    po[n] = 1
                                    busy = false
                                    break
                                } else {
                                    n--
                                    busy = true
                                    break
                                }
                            } else {
                                po[n] = if (ax[n] == 0 || ax[n] == 3) 1 else 2
                                busy = false
                            }
                        } while (n != depthPhase1 && (ax[n - 1] == ax[n] || ax[n - 1] - 3 == ax[n]))
                    } else {
                        busy = false
                    }
                }
                if (!busy) {
                    mv = 3 * ax[n] + po[n] - 1
                    urf[n + 1] = urfToDlfMove[urf[n]][mv].toInt()
                    frToBr[n + 1] = frToBrMove[frToBr[n]][mv].toInt()
                    parity[n + 1] = parityMove[parity[n]][mv]
                    urToDf[n + 1] = urToDfMove[urToDf[n]][mv].toInt()

                    minDistPhase2[n + 1] = max(
                        getPruning(
                            sliceUrToDfParityPrun,
                            (N_SLICE2 * urToDf[n + 1] + frToBr[n + 1]) * 2 + parity[n + 1]
                        ),
                        getPruning(
                            sliceUrfToDlfParityPrun,
                            (N_SLICE2 * urf[n + 1] + frToBr[n + 1]) * 2 + parity[n + 1]
                        )
                    )
                    if (minDistPhase2[n + 1] == 0) done = true
                }
            }
            if (minDistPhase2[n + 1] == 0) return depthPhase1 + depthPhase2
        }
    }

    private fun buildMoveList(totalLen: Int, ax: IntArray, po: IntArray, phase1Len: Int): List<Move> {
        val faceChars = charArrayOf('U', 'R', 'F', 'D', 'L', 'B')
        val res = mutableListOf<Move>()
        for (i in 0 until totalLen) {
            val f = faceChars[ax[i]]
            val turns = po[i]
            val notation = Move.notationWithTurns(f, 1, false, turns)
            val stage = if (i < phase1Len) "Giai đoạn 1 (Đưa về nhóm G1)" else "Giai đoạn 2 (Hoàn thành nhóm G1)"
            res.add(
                Move(
                    notation = notation,
                    baseFace = f,
                    layerDepth = 1,
                    isSliceOnly = false,
                    turns = turns,
                    stage = stage,
                    explanationVi = Move.describeMoveVi(notation)
                )
            )
        }
        return MoveOptimizer.simplify(res)
    }
}
