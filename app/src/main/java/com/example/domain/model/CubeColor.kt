package com.example.domain.model

import androidx.compose.ui.graphics.Color

enum class CubeColor(
    val code: Char,
    val labelVi: String,
    val defaultHex: Long,
    val faceCode: Char
) {
    WHITE('U', "Trắng", 0xFFF8FAFC, 'U'),
    RED('R', "Đỏ", 0xFFE53935, 'R'),
    GREEN('F', "Xanh lá", 0xFF00C853, 'F'),
    YELLOW('D', "Vàng", 0xFFFFD600, 'D'),
    ORANGE('L', "Cam", 0xFFFF6D00, 'L'),
    BLUE('B', "Xanh dương", 0xFF2979FF, 'B'),
    UNASSIGNED('X', "Chưa tô", 0xFF30363D, 'X');

    fun opposite(): CubeColor = when (this) {
        WHITE -> YELLOW
        YELLOW -> WHITE
        RED -> ORANGE
        ORANGE -> RED
        GREEN -> BLUE
        BLUE -> GREEN
        UNASSIGNED -> UNASSIGNED
    }

    companion object {
        val standardColors: List<CubeColor> = listOf(WHITE, YELLOW, RED, ORANGE, GREEN, BLUE)
        val pyraminxColors: List<CubeColor> = listOf(GREEN, RED, BLUE, YELLOW) // F, R, L, D

        fun fromCode(ch: Char): CubeColor = entries.firstOrNull { it.code == ch } ?: UNASSIGNED
    }
}

data class CubeColorPalette(
    val whiteHex: Long = CubeColor.WHITE.defaultHex,
    val yellowHex: Long = CubeColor.YELLOW.defaultHex,
    val redHex: Long = CubeColor.RED.defaultHex,
    val orangeHex: Long = CubeColor.ORANGE.defaultHex,
    val greenHex: Long = CubeColor.GREEN.defaultHex,
    val blueHex: Long = CubeColor.BLUE.defaultHex
) {
    fun colorFor(cubeColor: CubeColor): Color = when (cubeColor) {
        CubeColor.WHITE -> Color(whiteHex)
        CubeColor.YELLOW -> Color(yellowHex)
        CubeColor.RED -> Color(redHex)
        CubeColor.ORANGE -> Color(orangeHex)
        CubeColor.GREEN -> Color(greenHex)
        CubeColor.BLUE -> Color(blueHex)
        CubeColor.UNASSIGNED -> Color(CubeColor.UNASSIGNED.defaultHex)
    }
}

enum class FaceId(val index: Int, val code: Char, val nameVi: String, val defaultColor: CubeColor) {
    U(0, 'U', "Mặt Trên (U)", CubeColor.WHITE),
    R(1, 'R', "Mặt Phải (R)", CubeColor.RED),
    F(2, 'F', "Mặt Trước (F)", CubeColor.GREEN),
    D(3, 'D', "Mặt Dưới (D)", CubeColor.YELLOW),
    L(4, 'L', "Mặt Trái (L)", CubeColor.ORANGE),
    B(5, 'B', "Mặt Sau (B)", CubeColor.BLUE);

    companion object {
        fun fromCode(c: Char): FaceId? = entries.firstOrNull { it.code == c }
    }
}
