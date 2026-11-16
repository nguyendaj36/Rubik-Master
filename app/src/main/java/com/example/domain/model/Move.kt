package com.example.domain.model

data class Move(
    val notation: String,
    val baseFace: Char,
    val layerDepth: Int = 1,       // 1 = outer face; 2 = 2 layers (Rw) or 2nd slice (2R)
    val isSliceOnly: Boolean = false,
    val turns: Int = 1,            // 1 = 90 CW (or 120 CW), 2 = 180 (or 120 CCW on poly), 3 = 90 CCW
    val stage: String = "",
    val explanationVi: String = ""
) {
    fun inverse(): Move {
        val invTurns = (4 - (turns % 4)) % 4
        val invNotation = notationWithTurns(baseFace, layerDepth, isSliceOnly, invTurns)
        return copy(
            notation = invNotation,
            turns = invTurns,
            explanationVi = describeMoveVi(invNotation)
        )
    }

    fun htmCost(): Int = 1
    fun qtmCost(): Int = if (turns == 2) 2 else 1

    companion object {
        fun notationWithTurns(
            baseFace: Char,
            layerDepth: Int,
            isSliceOnly: Boolean,
            turns: Int
        ): String {
            val suffix = when (turns % 4) {
                1 -> ""
                2 -> "2"
                3 -> "'"
                else -> ""
            }
            return when {
                baseFace in listOf('M', 'E', 'S', 'x', 'y', 'z') -> "$baseFace$suffix"
                isSliceOnly && layerDepth >= 2 -> "$layerDepth$baseFace$suffix"
                !isSliceOnly && layerDepth >= 2 -> {
                    if (layerDepth == 2) "${baseFace}w$suffix" else "${layerDepth}${baseFace}w$suffix"
                }
                else -> "$baseFace$suffix"
            }
        }

        fun parse(token: String, stage: String = ""): Move? {
            val t = token.trim()
            if (t.isEmpty()) return null
            val turns = when {
                t.endsWith("2") -> 2
                t.endsWith("'") -> 3
                else -> 1
            }
            val core = t.trimEnd('\'', '2')
            if (core.isEmpty()) return null

            // Single letter outer face or slice or rotation
            if (core.length == 1) {
                val ch = core[0]
                return when (ch) {
                    'U', 'R', 'F', 'D', 'L', 'B' -> Move(
                        notation = t,
                        baseFace = ch,
                        layerDepth = 1,
                        isSliceOnly = false,
                        turns = turns,
                        stage = stage,
                        explanationVi = describeMoveVi(t)
                    )
                    'u', 'r', 'f', 'd', 'l', 'b' -> Move(
                        notation = t,
                        baseFace = ch.uppercaseChar(),
                        layerDepth = 2,
                        isSliceOnly = false,
                        turns = turns,
                        stage = stage,
                        explanationVi = describeMoveVi(t)
                    )
                    'M', 'E', 'S', 'x', 'y', 'z' -> Move(
                        notation = t,
                        baseFace = ch,
                        layerDepth = 2,
                        isSliceOnly = (ch in listOf('M', 'E', 'S')),
                        turns = turns,
                        stage = stage,
                        explanationVi = describeMoveVi(t)
                    )
                    else -> null
                }
            }

            // Wide move like Rw, Uw
            if (core.length == 2 && core[1] == 'w') {
                return Move(
                    notation = t,
                    baseFace = core[0],
                    layerDepth = 2,
                    isSliceOnly = false,
                    turns = turns,
                    stage = stage,
                    explanationVi = describeMoveVi(t)
                )
            }

            // Inner slice move like 2R, 3L or 3Rw
            val wideFlag = core.endsWith("w")
            val withoutW = core.trimEnd('w')
            val depthDigits = withoutW.takeWhile { it.isDigit() }
            val faceChar = withoutW.drop(depthDigits.length).firstOrNull() ?: return null
            val depth = depthDigits.toIntOrNull() ?: 1
            return Move(
                notation = t,
                baseFace = faceChar,
                layerDepth = depth,
                isSliceOnly = !wideFlag && depth >= 2,
                turns = turns,
                stage = stage,
                explanationVi = describeMoveVi(t)
            )
        }

        fun parseSequence(seq: String, stage: String = ""): List<Move> =
            seq.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.mapNotNull { parse(it, stage) }

        fun describeMoveVi(notation: String): String {
            val t = notation.trim()
            val dir = when {
                t.endsWith("2") -> "180° (nửa vòng)"
                t.endsWith("'") -> "90° ngược chiều kim đồng hồ"
                else -> "90° theo chiều kim đồng hồ"
            }
            val core = t.trimEnd('\'', '2')
            val faceDesc = when (core) {
                "R" -> "mặt Phải (R)"
                "L" -> "mặt Trái (L)"
                "U" -> "mặt Trên (U)"
                "D" -> "mặt Dưới (D)"
                "F" -> "mặt Trước (F)"
                "B" -> "mặt Sau (B)"
                "Rw", "r" -> "2 lớp Phải (Rw)"
                "Lw", "l" -> "2 lớp Trái (Lw)"
                "Uw", "u" -> "2 lớp Trên (Uw)"
                "Dw", "d" -> "2 lớp Dưới (Dw)"
                "Fw", "f" -> "2 lớp Trước (Fw)"
                "Bw", "b" -> "2 lớp Sau (Bw)"
                "2R" -> "lớp giữa thứ 2 bên Phải (2R)"
                "2L" -> "lớp giữa thứ 2 bên Trái (2L)"
                "2U" -> "lớp giữa thứ 2 bên Trên (2U)"
                "2D" -> "lớp giữa thứ 2 bên Dưới (2D)"
                "M" -> "lớp giữa dọc theo hướng L (M)"
                "E" -> "lớp giữa ngang theo hướng D (E)"
                "S" -> "lớp giữa đứng theo hướng F (S)"
                "x" -> "cả khối xoay quanh trục R (x)"
                "y" -> "cả khối xoay quanh trục U (y)"
                "z" -> "cả khối xoay quanh trục F (z)"
                else -> "lớp $core"
            }
            return "Xoay $faceDesc $dir khi nhìn trực diện vào mặt đó."
        }
    }
}
