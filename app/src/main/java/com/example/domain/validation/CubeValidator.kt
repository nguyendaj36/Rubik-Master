package com.example.domain.validation

import com.example.domain.model.CubeColor
import com.example.domain.model.FaceId
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState

data class ValidationError(
    val title: String,
    val detailVi: String,
    val suggestionVi: String,
    val affectedStickers: List<Pair<Int, Int>> = emptyList()
)

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<ValidationError> = emptyList()
)

object CubeValidator {

    private val cornerFacelets3x3 = arrayOf(
        // URF, UFL, ULB, UBR, DFR, DLF, DBL, DRB (faceIndex, row, col)
        arrayOf(Triple(0, 2, 2), Triple(1, 0, 0), Triple(2, 0, 2)), // URF
        arrayOf(Triple(0, 2, 0), Triple(2, 0, 0), Triple(4, 0, 2)), // UFL
        arrayOf(Triple(0, 0, 0), Triple(4, 0, 0), Triple(5, 0, 2)), // ULB
        arrayOf(Triple(0, 0, 2), Triple(5, 0, 0), Triple(1, 0, 2)), // UBR
        arrayOf(Triple(3, 0, 2), Triple(2, 2, 2), Triple(1, 2, 0)), // DFR
        arrayOf(Triple(3, 0, 0), Triple(4, 2, 2), Triple(2, 2, 0)), // DLF
        arrayOf(Triple(3, 2, 0), Triple(5, 2, 2), Triple(4, 2, 0)), // DBL
        arrayOf(Triple(3, 2, 2), Triple(1, 2, 2), Triple(5, 2, 0))  // DRB
    )

    private val edgeFacelets3x3 = arrayOf(
        // UR, UF, UL, UB, DR, DF, DL, DB, FR, FL, BL, BR
        Pair(Triple(0, 1, 2), Triple(1, 0, 1)),
        Pair(Triple(0, 2, 1), Triple(2, 0, 1)),
        Pair(Triple(0, 1, 0), Triple(4, 0, 1)),
        Pair(Triple(0, 0, 1), Triple(5, 0, 1)),
        Pair(Triple(3, 1, 2), Triple(1, 2, 1)),
        Pair(Triple(3, 0, 1), Triple(2, 2, 1)),
        Pair(Triple(3, 1, 0), Triple(4, 2, 1)),
        Pair(Triple(3, 2, 1), Triple(5, 2, 1)),
        Pair(Triple(2, 1, 2), Triple(1, 1, 0)),
        Pair(Triple(2, 1, 0), Triple(4, 1, 2)),
        Pair(Triple(5, 1, 2), Triple(4, 1, 0)),
        Pair(Triple(5, 1, 0), Triple(1, 1, 2))
    )

    fun validateNxN(state: NxNCubeState): ValidationResult {
        val n = state.n
        val errors = mutableListOf<ValidationError>()

        // 1. Check unassigned stickers
        val missing = mutableListOf<Pair<Int, Int>>()
        for (f in 0 until 6) {
            for (i in 0 until n * n) {
                if (state.faces[f][i] == CubeColor.UNASSIGNED) {
                    missing.add(f to i)
                }
            }
        }
        if (missing.isNotEmpty()) {
            val first = missing.first()
            errors.add(
                ValidationError(
                    title = "Còn ${missing.size} ô chưa chọn màu",
                    detailVi = "Ví dụ tại ${FaceId.entries[first.first].nameVi}, ô số ${first.second + 1} đang để trống.",
                    suggestionVi = "Hãy tô đủ màu cho tất cả ${6 * n * n} ô trước khi giải.",
                    affectedStickers = missing
                )
            )
            return ValidationResult(false, errors)
        }

        // 2. Check color counts (must be n*n each)
        val counts = CubeColor.standardColors.associateWith { 0 }.toMutableMap()
        for (f in 0 until 6) {
            for (i in 0 until n * n) {
                val c = state.faces[f][i]
                counts[c] = (counts[c] ?: 0) + 1
            }
        }
        val expected = n * n
        val badCounts = counts.filter { it.value != expected }
        if (badCounts.isNotEmpty()) {
            val summary = badCounts.entries.joinToString(", ") { "${it.key.labelVi}: ${it.value}/$expected" }
            val excessiveColors = badCounts.filter { it.value > expected }.keys
            val affected = mutableListOf<Pair<Int, Int>>()
            for (f in 0 until 6) {
                for (i in 0 until n * n) {
                    if (state.faces[f][i] in excessiveColors) affected.add(f to i)
                }
            }
            errors.add(
                ValidationError(
                    title = "Số lượng ô màu không hợp lệ",
                    detailVi = "Mỗi màu phải có đúng $expected ô. Hiện tại: $summary.",
                    suggestionVi = "Kiểm tra các ô đang bị dư màu (được đánh dấu viền đỏ) và đổi sang màu đang thiếu.",
                    affectedStickers = affected
                )
            )
            return ValidationResult(false, errors)
        }

        // 3. Odd cube fixed center check
        if (n % 2 == 1) {
            val mid = (n * n) / 2
            val centers = (0 until 6).map { state.faces[it][mid] }
            if (centers.toSet().size != 6) {
                val dupes = centers.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
                val affected = (0 until 6).filter { state.faces[it][mid] in dupes }.map { it to mid }
                errors.add(
                    ValidationError(
                        title = "Trùng màu viên tâm cố định",
                        detailVi = "6 viên tâm ở giữa mỗi mặt phải có 6 màu khác nhau.",
                        suggestionVi = "Đổi lại màu các viên tâm đang trùng (mặc định: U Trắng, R Đỏ, F Xanh lá, D Vàng, L Cam, B Xanh dương).",
                        affectedStickers = affected
                    )
                )
                return ValidationResult(false, errors)
            }
            // Check opposite pairs (U-D, R-L, F-B)
            val oppErrors = mutableListOf<Pair<Int, Int>>()
            if (centers[0].opposite() != centers[3]) {
                oppErrors.add(0 to mid); oppErrors.add(3 to mid)
            }
            if (centers[1].opposite() != centers[4]) {
                oppErrors.add(1 to mid); oppErrors.add(4 to mid)
            }
            if (centers[2].opposite() != centers[5]) {
                oppErrors.add(2 to mid); oppErrors.add(5 to mid)
            }
            if (oppErrors.isNotEmpty()) {
                errors.add(
                    ValidationError(
                        title = "Cặp màu tâm đối diện không chuẩn",
                        detailVi = "Trên Rubik chuẩn, Trắng đối Vàng, Đỏ đối Cam, Xanh lá đối Xanh dương.",
                        suggestionVi = "Kiểm tra lại vị trí xoay khối khi nhập 6 mặt (U-D, R-L, F-B).",
                        affectedStickers = oppErrors.distinct()
                    )
                )
                return ValidationResult(false, errors)
            }
        }

        // 4. Mathematical solvability for 2x2 and 3x3 (and corner check for 4x4/5x5)
        if (n == 2) {
            validate2x2Solvability(state, errors)
        } else if (n == 3) {
            validate3x3Solvability(state, errors)
        } else {
            // For 4x4, 5x5: verify corners and center counts
            validateCornersForNxN(state, errors)
        }

        return ValidationResult(errors.isEmpty(), errors)
    }

    private fun validate2x2Solvability(state: NxNCubeState, errors: MutableList<ValidationError>) {
        val corners = cornerFacelets3x3.map { triples ->
            triples.map { (f, r, c) ->
                val actualR = if (r == 2) 1 else 0
                val actualC = if (c == 2) 1 else 0
                Pair(f * 4 + actualR * 2 + actualC, state.get(f, actualR, actualC))
            }
        }
        val expectedSets = standardCornerColorSets()
        var twistSum = 0
        val seenCorners = mutableSetOf<Set<CubeColor>>()

        corners.forEachIndexed { idx, piece ->
            val colorSet = piece.map { it.second }.toSet()
            if (colorSet !in expectedSets || !seenCorners.add(colorSet)) {
                val stickers = cornerFacelets3x3[idx].map { (f, r, c) ->
                    val ar = if (r == 2) 1 else 0
                    val ac = if (c == 2) 1 else 0
                    f to (ar * 2 + ac)
                }
                errors.add(
                    ValidationError(
                        title = "Viên góc #${idx + 1} không hợp lệ hoặc bị trùng",
                        detailVi = "Góc tại vị trí ${cornerName(idx)} chứa tổ hợp màu (${piece.joinToString("-") { it.second.labelVi }}) không tồn tại trên Rubik 2×2 chuẩn.",
                        suggestionVi = "Kiểm tra lại 3 ô màu của góc này (không thể có 2 màu đối diện như Trắng-Vàng trên cùng 1 góc).",
                        affectedStickers = stickers
                    )
                )
                return
            }
            val uOrDIdx = piece.indexOfFirst { it.second == CubeColor.WHITE || it.second == CubeColor.YELLOW }
            twistSum += uOrDIdx
        }

        if (twistSum % 3 != 0) {
            errors.add(
                ValidationError(
                    title = "Lỗi xoắn góc (Corner Twist Parity)",
                    detailVi = "Tổng hướng xoắn 8 góc không chia hết cho 3. Trạng thái này không thể giải bằng cách xoay thông thường.",
                    suggestionVi = "Xoay lại 1 viên góc bị vặn (hoặc đổi chỗ 2 ô trên cùng 1 viên góc, ví dụ tại mặt U)."
                )
            )
        }
    }

    private fun validate3x3Solvability(state: NxNCubeState, errors: MutableList<ValidationError>) {
        // Map each face center to canonical face index 0..5 (U,R,F,D,L,B)
        val centerColors = (0 until 6).map { state.get(it, 1, 1) }
        val colorToFace = centerColors.mapIndexed { idx, color -> color to idx }.toMap()

        val cornerPerm = IntArray(8)
        var twistSum = 0
        val seenCorners = mutableSetOf<Int>()

        for (i in 0 until 8) {
            val cols = cornerFacelets3x3[i].map { (f, r, c) -> state.get(f, r, c) }
            val ori = cols.indexOfFirst { it == centerColors[0] || it == centerColors[3] }
            if (ori == -1) {
                val stickers = cornerFacelets3x3[i].map { (f, r, c) -> f to (r * 3 + c) }
                errors.add(
                    ValidationError(
                        title = "Góc ${cornerName(i)} thiếu màu mặt Trên/Dưới",
                        detailVi = "Mỗi viên góc 3×3 phải có đúng 1 ô mang màu tâm Trên (${centerColors[0].labelVi}) hoặc Dưới (${centerColors[3].labelVi}).",
                        suggestionVi = "Kiểm tra 3 ô của góc ${cornerName(i)} đang được đánh dấu.",
                        affectedStickers = stickers
                    )
                )
                return
            }
            val col1 = cols[(ori + 1) % 3]
            val col2 = cols[(ori + 2) % 3]
            val matchedCorner = matchCanonicalCorner(centerColors, cols[ori], col1, col2)
            if (matchedCorner == -1 || !seenCorners.add(matchedCorner)) {
                val stickers = cornerFacelets3x3[i].map { (f, r, c) -> f to (r * 3 + c) }
                errors.add(
                    ValidationError(
                        title = "Viên góc ${cornerName(i)} bất khả thi hoặc bị trùng",
                        detailVi = "Tổ hợp màu (${cols.joinToString("-") { it.labelVi }}) sai thứ tự vòng màu hoặc đã xuất hiện ở góc khác.",
                        suggestionVi = "Đảo lại 2 ô màu trên viên góc này hoặc kiểm tra xem có bị quét nhầm Đỏ/Cam.",
                        affectedStickers = stickers
                    )
                )
                return
            }
            cornerPerm[i] = matchedCorner
            twistSum += ori
        }

        if (twistSum % 3 != 0) {
            errors.add(
                ValidationError(
                    title = "Lỗi xoắn góc (Corner Twist)",
                    detailVi = "Tổng độ xoắn 8 viên góc lệch ${twistSum % 3}/3. Có 1 viên góc bị vặn vật lý.",
                    suggestionVi = "Kiểm tra lại màu các viên góc, đặc biệt góc có màu ${centerColors[0].labelVi}/${centerColors[3].labelVi} bị đặt sai mặt.",
                    affectedStickers = cornerFacelets3x3[0].map { (f, r, c) -> f to (r * 3 + c) }
                )
            )
            return
        }

        val edgePerm = IntArray(12)
        var flipSum = 0
        val seenEdges = mutableSetOf<Int>()

        for (i in 0 until 12) {
            val (t1, t2) = edgeFacelets3x3[i]
            val c1 = state.get(t1.first, t1.second, t1.third)
            val c2 = state.get(t2.first, t2.second, t2.third)
            val f1 = colorToFace[c1] ?: -1
            val f2 = colorToFace[c2] ?: -1
            val match = matchCanonicalEdge(f1, f2)
            if (match == null || !seenEdges.add(match.first)) {
                errors.add(
                    ValidationError(
                        title = "Viên cạnh ${edgeName(i)} không hợp lệ hoặc bị trùng",
                        detailVi = "Cặp màu (${c1.labelVi} - ${c2.labelVi}) không tồn tại hoặc bị trùng lặp.",
                        suggestionVi = "Kiểm tra 2 ô của cạnh ${edgeName(i)} (ví dụ hai màu đối diện không thể nằm cùng 1 cạnh).",
                        affectedStickers = listOf(
                            t1.first to (t1.second * 3 + t1.third),
                            t2.first to (t2.second * 3 + t2.third)
                        )
                    )
                )
                return
            }
            edgePerm[i] = match.first
            flipSum += match.second
        }

        if (flipSum % 2 != 0) {
            errors.add(
                ValidationError(
                    title = "Lỗi lật cạnh (Edge Flip Parity)",
                    detailVi = "Số viên cạnh bị lật ngược là số lẻ. Trạng thái này không thể giải được.",
                    suggestionVi = "Đảo vị trí 2 màu của một viên cạnh trên khối hoặc kiểm tra lại màu xanh/cam bị nhận nhầm.",
                    affectedStickers = listOf(
                        edgeFacelets3x3[1].first.let { it.first to (it.second * 3 + it.third) },
                        edgeFacelets3x3[1].second.let { it.first to (it.second * 3 + it.third) }
                    )
                )
            )
            return
        }

        val cParity = permutationParity(cornerPerm)
        val eParity = permutationParity(edgePerm)
        if (cParity != eParity) {
            errors.add(
                ValidationError(
                    title = "Lỗi hoán vị chẵn lẻ (Permutation Parity)",
                    detailVi = "Độ chẵn lẻ hoán vị của 8 góc ($cParity) không khớp với 12 cạnh ($eParity).",
                    suggestionVi = "Có 2 góc hoặc 2 cạnh đang bị hoán đổi bất hợp pháp. Hãy kiểm tra lại 2 cặp màu gần giống nhau (Đỏ-Cam hoặc Xanh lá-Xanh dương)."
                )
            )
        }
    }

    private fun validateCornersForNxN(state: NxNCubeState, errors: MutableList<ValidationError>) {
        val n = state.n
        val last = n - 1
        val expectedSets = standardCornerColorSets()
        var twistSum = 0
        val seenCorners = mutableSetOf<Set<CubeColor>>()

        cornerFacelets3x3.forEachIndexed { idx, triples ->
            val piece = triples.map { (f, r, c) ->
                val ar = if (r == 2) last else 0
                val ac = if (c == 2) last else 0
                state.get(f, ar, ac)
            }
            val colorSet = piece.toSet()
            if (colorSet !in expectedSets || !seenCorners.add(colorSet)) {
                val stickers = triples.map { (f, r, c) ->
                    val ar = if (r == 2) last else 0
                    val ac = if (c == 2) last else 0
                    f to (ar * n + ac)
                }
                errors.add(
                    ValidationError(
                        title = "Góc ${cornerName(idx)} không hợp lệ",
                        detailVi = "Các màu (${piece.joinToString("-") { it.labelVi }}) không tạo thành viên góc hợp lệ.",
                        suggestionVi = "Kiểm tra lại 3 ô màu ở góc ${cornerName(idx)}.",
                        affectedStickers = stickers
                    )
                )
                return
            }
            val ori = piece.indexOfFirst { it == CubeColor.WHITE || it == CubeColor.YELLOW }
            twistSum += ori
        }

        if (twistSum % 3 != 0) {
            errors.add(
                ValidationError(
                    title = "Lỗi xoắn góc trên Rubik ${n}×${n}",
                    detailVi = "Tổng hướng xoắn 8 góc không chia hết cho 3.",
                    suggestionVi = "Kiểm tra lại hướng màu của các viên góc."
                )
            )
        }
    }

    fun validatePyraminx(state: PyraminxState): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        val missing = mutableListOf<Pair<Int, Int>>()
        for (f in 0 until 4) {
            for (i in 0 until 9) {
                if (state.faces[f][i] == CubeColor.UNASSIGNED) missing.add(f to i)
            }
        }
        if (missing.isNotEmpty()) {
            errors.add(
                ValidationError(
                    title = "Còn ${missing.size} ô tam giác chưa tô màu",
                    detailVi = "Pyraminx có 36 ô tam giác trên 4 mặt.",
                    suggestionVi = "Tô đủ màu cho các ô còn trống.",
                    affectedStickers = missing
                )
            )
            return ValidationResult(false, errors)
        }

        val counts = CubeColor.pyraminxColors.associateWith { 0 }.toMutableMap()
        for (f in 0 until 4) for (i in 0 until 9) {
            val c = state.faces[f][i]
            counts[c] = (counts[c] ?: 0) + 1
        }
        val bad = counts.filter { it.value != 9 }
        if (bad.isNotEmpty()) {
            errors.add(
                ValidationError(
                    title = "Số lượng màu Pyraminx không đúng",
                    detailVi = "Mỗi màu (Xanh lá, Xanh dương, Đỏ, Vàng) phải có đúng 9 ô.",
                    suggestionVi = "Điều chỉnh lại các màu đang dư hoặc thiếu."
                )
            )
            return ValidationResult(false, errors)
        }

        return ValidationResult(true)
    }

    fun validateSkewb(state: SkewbState): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        val missing = mutableListOf<Pair<Int, Int>>()
        for (f in 0 until 6) {
            for (i in 0 until 5) {
                if (state.faces[f][i] == CubeColor.UNASSIGNED) missing.add(f to i)
            }
        }
        if (missing.isNotEmpty()) {
            errors.add(
                ValidationError(
                    title = "Còn ${missing.size} ô chưa chọn màu",
                    detailVi = "Skewb gồm 6 mặt × 5 ô (30 ô màu).",
                    suggestionVi = "Tô đủ màu cho các ô còn trống.",
                    affectedStickers = missing
                )
            )
            return ValidationResult(false, errors)
        }
        val counts = CubeColor.standardColors.associateWith { 0 }.toMutableMap()
        for (f in 0 until 6) for (i in 0 until 5) {
            val c = state.faces[f][i]
            counts[c] = (counts[c] ?: 0) + 1
        }
        if (counts.values.any { it != 5 }) {
            errors.add(
                ValidationError(
                    title = "Số lượng màu Skewb không hợp lệ",
                    detailVi = "Mỗi màu trên Skewb phải xuất hiện đúng 5 lần.",
                    suggestionVi = "Kiểm tra lại số lượng từng màu."
                )
            )
            return ValidationResult(false, errors)
        }
        return ValidationResult(true)
    }

    private fun standardCornerColorSets(): Set<Set<CubeColor>> = setOf(
        setOf(CubeColor.WHITE, CubeColor.RED, CubeColor.GREEN),
        setOf(CubeColor.WHITE, CubeColor.GREEN, CubeColor.ORANGE),
        setOf(CubeColor.WHITE, CubeColor.ORANGE, CubeColor.BLUE),
        setOf(CubeColor.WHITE, CubeColor.BLUE, CubeColor.RED),
        setOf(CubeColor.YELLOW, CubeColor.GREEN, CubeColor.RED),
        setOf(CubeColor.YELLOW, CubeColor.ORANGE, CubeColor.GREEN),
        setOf(CubeColor.YELLOW, CubeColor.BLUE, CubeColor.ORANGE),
        setOf(CubeColor.YELLOW, CubeColor.RED, CubeColor.BLUE)
    )

    private fun matchCanonicalCorner(
        centers: List<CubeColor>,
        udColor: CubeColor,
        c1: CubeColor,
        c2: CubeColor
    ): Int {
        // Canonical corner color triples in CW order starting at U/D facelet
        val canonical = arrayOf(
            Triple(centers[0], centers[1], centers[2]), // URF
            Triple(centers[0], centers[2], centers[4]), // UFL
            Triple(centers[0], centers[4], centers[5]), // ULB
            Triple(centers[0], centers[5], centers[1]), // UBR
            Triple(centers[3], centers[2], centers[1]), // DFR
            Triple(centers[3], centers[4], centers[2]), // DLF
            Triple(centers[3], centers[5], centers[4]), // DBL
            Triple(centers[3], centers[1], centers[5])  // DRB
        )
        return canonical.indexOfFirst { it.first == udColor && it.second == c1 && it.third == c2 }
    }

    private fun matchCanonicalEdge(f1: Int, f2: Int): Pair<Int, Int>? {
        val canonical = arrayOf(
            0 to 1, 0 to 2, 0 to 4, 0 to 5,
            3 to 1, 3 to 2, 3 to 4, 3 to 5,
            2 to 1, 2 to 4, 5 to 4, 5 to 1
        )
        canonical.forEachIndexed { idx, (a, b) ->
            if (f1 == a && f2 == b) return idx to 0
            if (f1 == b && f2 == a) return idx to 1
        }
        return null
    }

    private fun permutationParity(perm: IntArray): Int {
        var inversions = 0
        for (i in perm.indices) {
            for (j in i + 1 until perm.size) {
                if (perm[i] > perm[j]) inversions++
            }
        }
        return inversions % 2
    }

    private fun cornerName(idx: Int): String = listOf(
        "Trên-Phải-Trước (URF)", "Trên-Trước-Trái (UFL)", "Trên-Trái-Sau (ULB)", "Trên-Sau-Phải (UBR)",
        "Dưới-Trước-Phải (DFR)", "Dưới-Trái-Trước (DLF)", "Dưới-Sau-Trái (DBL)", "Dưới-Phải-Sau (DRB)"
    ).getOrElse(idx) { "#$idx" }

    private fun edgeName(idx: Int): String = listOf(
        "UR", "UF", "UL", "UB", "DR", "DF", "DL", "DB", "FR", "FL", "BL", "BR"
    ).getOrElse(idx) { "#$idx" }
}
