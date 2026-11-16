package com.example.domain.model

enum class PuzzleCategory(val labelVi: String) {
    CUBES("Rubik Lập Phương (N×N)"),
    POLYHEDRA("Khối Đa Diện"),
    SHAPE_MODS("Biến Thể Hình Học & Trục")
}

enum class SolverSupportStatus(val labelVi: String, val badgeHex: Long) {
    FULL("Đã hỗ trợ đầy đủ", 0xFF00C853),
    EXPERIMENTAL("Thử nghiệm (Nhập & Xáo)", 0xFFFFB300),
    PLANNED("Chưa có bộ giải", 0xFF6E7681)
}

enum class TurnMetric(val code: String, val labelVi: String, val descriptionVi: String) {
    HTM("HTM", "Half Turn Metric (HTM)", "Mỗi lần xoay 90° hoặc 180° tính là 1 bước"),
    QTM("QTM", "Quarter Turn Metric (QTM)", "Xoay 90° tính 1 bước, xoay 180° tính 2 bước"),
    STM("STM", "Slice Turn Metric (STM)", "Bao gồm xoay lớp giữa là 1 bước")
}

enum class SolveMode(val code: String, val labelVi: String, val subtitleVi: String) {
    OPTIMAL("optimal", "Tối ưu số bước", "Tìm chuỗi ngắn nhất có thể trong giới hạn thuật toán"),
    FAST("fast", "Giải nhanh", "Ưu tiên tốc độ tính toán tức thì trên điện thoại"),
    BEGINNER("beginner", "Dễ thực hiện", "Chia theo từng giai đoạn rõ ràng kèm giải thích chi tiết")
}

data class PuzzleInfo(
    val id: String,
    val name: String,
    val category: PuzzleCategory,
    val defaultDimension: Int,
    val minDimension: Int = defaultDimension,
    val maxDimension: Int = defaultDimension,
    val faceCount: Int,
    val geometryVi: String,
    val inputMethodVi: String,
    val cameraSupported: Boolean,
    val solverStatus: SolverSupportStatus,
    val resourceNoteVi: String,
    val supportedModes: List<SolveMode>,
    val notationSample: String
)

object PuzzleCatalog {
    val allPuzzles: List<PuzzleInfo> = listOf(
        PuzzleInfo(
            id = "cube_2x2",
            name = "Rubik 2×2",
            category = PuzzleCategory.CUBES,
            defaultDimension = 2,
            faceCount = 6,
            geometryVi = "Lập phương 2×2×2 gồm 8 viên góc (24 ô màu), không có tâm cố định.",
            inputMethodVi = "Quét 6 mặt bằng camera hoặc tô màu trên lưới 2D / mô hình 3D.",
            cameraSupported = true,
            solverStatus = SolverSupportStatus.FULL,
            resourceNoteVi = "Chế độ Tối ưu dùng tìm kiếm hai chiều (≤11 HTM, tối ưu chứng minh được).",
            supportedModes = listOf(SolveMode.OPTIMAL, SolveMode.FAST, SolveMode.BEGINNER),
            notationSample = "R, R', R2, U, U', F, F'"
        ),
        PuzzleInfo(
            id = "cube_3x3",
            name = "Rubik 3×3",
            category = PuzzleCategory.CUBES,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Lập phương chuẩn 3×3×3 gồm 6 tâm, 12 cạnh, 8 góc (54 ô màu).",
            inputMethodVi = "Quét camera từng mặt hoặc nhập thủ công 2D/3D với kiểm tra chẵn lẻ toán học.",
            cameraSupported = true,
            solverStatus = SolverSupportStatus.FULL,
            resourceNoteVi = "Dùng Kociemba Two-Phase (≤22 HTM, gần tối ưu) và LBL 7 bước cho người mới.",
            supportedModes = listOf(SolveMode.OPTIMAL, SolveMode.FAST, SolveMode.BEGINNER),
            notationSample = "R, R', R2, L, U, D, F, B, M"
        ),
        PuzzleInfo(
            id = "cube_4x4",
            name = "Rubik 4×4",
            category = PuzzleCategory.CUBES,
            defaultDimension = 4,
            faceCount = 6,
            geometryVi = "Lập phương 4×4×4 gồm 24 viên tâm động, 24 viên cạnh đôi, 8 góc (96 ô màu).",
            inputMethodVi = "Quét lưới 4×4 bằng camera hoặc nhập thủ công 2D/3D.",
            cameraSupported = true,
            solverStatus = SolverSupportStatus.FULL,
            resourceNoteVi = "Giải bằng phương pháp Rút gọn (Tâm → Ghép cạnh → 3×3) có tự động xử lý OLL/PLL Parity.",
            supportedModes = listOf(SolveMode.FAST, SolveMode.BEGINNER),
            notationSample = "Rw, Rw', 2R, Uw, R, U, F"
        ),
        PuzzleInfo(
            id = "cube_5x5",
            name = "Rubik 5×5",
            category = PuzzleCategory.CUBES,
            defaultDimension = 5,
            faceCount = 6,
            geometryVi = "Lập phương 5×5×5 gồm 54 viên tâm (6 cố định + 48 động), 36 viên cạnh, 8 góc (150 ô màu).",
            inputMethodVi = "Quét lưới 5×5 bằng camera hoặc nhập thủ công 2D/3D.",
            cameraSupported = true,
            solverStatus = SolverSupportStatus.FULL,
            resourceNoteVi = "Giải bằng phương pháp Rút gọn 5×5 (Tâm chữ thập/chéo → Ghép 12 bộ cạnh → Xử lý parity → 3×3).",
            supportedModes = listOf(SolveMode.FAST),
            notationSample = "Rw, 2R, Uw, Lw, R, U2"
        ),
        PuzzleInfo(
            id = "cube_nxn",
            name = "Rubik Lớn (6×6 – 10×10)",
            category = PuzzleCategory.CUBES,
            defaultDimension = 6,
            minDimension = 6,
            maxDimension = 10,
            faceCount = 6,
            geometryVi = "Lập phương N×N×N kích thước tùy chọn từ 6×6 đến 10×10 (tối đa 600 ô màu).",
            inputMethodVi = "Hỗ trợ xáo trộn hợp lệ, xem mô hình 3D xoay từng lớp và đếm màu 2D.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.EXPERIMENTAL,
            resourceNoteVi = "Chỉ hỗ trợ mô hình 3D, nhập màu và tạo scramble. Bộ giải tự động N≥6 đang phát triển để tránh quá tải bộ nhớ.",
            supportedModes = emptyList(),
            notationSample = "R, 2R, 3R, Rw, 3Rw"
        ),
        PuzzleInfo(
            id = "pyraminx",
            name = "Pyraminx",
            category = PuzzleCategory.POLYHEDRA,
            defaultDimension = 3,
            faceCount = 4,
            geometryVi = "Tứ diện đều 4 mặt tam giác (36 ô màu): 4 đỉnh xoay, 4 tâm trục, 6 cạnh.",
            inputMethodVi = "Nhập màu thủ công theo lưới 4 mặt tam giác hoặc dùng thử thách ngẫu nhiên.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.FULL,
            resourceNoteVi = "Bộ giải tìm kiếm tối ưu (≤11 bước + đỉnh) và mô phỏng 3D tứ diện.",
            supportedModes = listOf(SolveMode.OPTIMAL, SolveMode.FAST, SolveMode.BEGINNER),
            notationSample = "U, U', L, L', R, R', B, B', u, l, r, b"
        ),
        PuzzleInfo(
            id = "skewb",
            name = "Skewb",
            category = PuzzleCategory.POLYHEDRA,
            defaultDimension = 2,
            faceCount = 6,
            geometryVi = "Khối lập phương cắt chéo theo 4 trục góc: 6 tâm vuông nghiêng, 8 góc (30 ô màu).",
            inputMethodVi = "Nhập màu thủ công 6 mặt (tâm + 4 góc) hoặc luyện tập scramble ngẫu nhiên.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.FULL,
            resourceNoteVi = "Bộ giải tìm kiếm nhóm hoán vị chuẩn Skewb (tối ưu ≤11 bước FCN).",
            supportedModes = listOf(SolveMode.OPTIMAL, SolveMode.FAST),
            notationSample = "R, R', L, L', U, U', B, B'"
        ),
        PuzzleInfo(
            id = "megaminx",
            name = "Megaminx",
            category = PuzzleCategory.POLYHEDRA,
            defaultDimension = 3,
            faceCount = 12,
            geometryVi = "Khối thập nhị diện đều 12 mặt ngũ giác (132 ô màu): 12 tâm, 30 cạnh, 20 góc.",
            inputMethodVi = "Hỗ trợ tạo scramble chuẩn WCA và đồng hồ luyện tập.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.EXPERIMENTAL,
            resourceNoteVi = "Hỗ trợ Scramble & Đồng hồ tốc độ. Bộ giải tự động 12 mặt đang phát triển.",
            supportedModes = emptyList(),
            notationSample = "R++, R--, D++, D--, U, U'"
        ),
        PuzzleInfo(
            id = "square_1",
            name = "Square-1",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Khối biến dạng theo đường cắt chéo, thay đổi hình dáng khi xoay.",
            inputMethodVi = "Xem thông tin cấu trúc, ký hiệu (x, y) / và tạo scramble.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa có bộ kiểm tra và giải tự động hình dạng đa biến.",
            supportedModes = emptyList(),
            notationSample = "(1,0) / (-3,0) / (3,3)"
        ),
        PuzzleInfo(
            id = "mirror_cube",
            name = "Mirror Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Đồng cấu với Rubik 3×3 nhưng phân biệt các viên bằng độ dày kích thước thay vì màu.",
            inputMethodVi = "Chưa hỗ trợ quét camera (một màu đồng nhất).",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Có thể dùng công thức 3×3 tương đương; giao diện nhập độ dày đang phát triển.",
            supportedModes = emptyList(),
            notationSample = "R, U, R', U' (tương đương 3×3)"
        ),
        PuzzleInfo(
            id = "fisher_cube",
            name = "Fisher Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Biến thể xoay trục 45° của Rubik 3×3 có hiện tượng định hướng tâm.",
            inputMethodVi = "Trang thông tin cấu trúc & ký hiệu.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động cho biến dạng tâm xoay.",
            supportedModes = emptyList(),
            notationSample = "R, U, F, L, D, B"
        ),
        PuzzleInfo(
            id = "windmill_cube",
            name = "Windmill Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Biến thể cắt lệch góc của 3×3 tạo hiệu ứng cánh quạt khi xoay.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "R, U, F, L, D, B"
        ),
        PuzzleInfo(
            id = "ivy_cube",
            name = "Ivy Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 2,
            faceCount = 6,
            geometryVi = "Biến thể cắt cong dạng lá 6 mặt đơn giản hóa từ Skewb.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "R, L, U, B"
        ),
        PuzzleInfo(
            id = "redi_cube",
            name = "Redi Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Khối xoay theo 8 đỉnh (corner-turning) giữ cố định các cạnh trung tâm.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "R, L, F, B (xoay góc)"
        ),
        PuzzleInfo(
            id = "dino_cube",
            name = "Dino Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 2,
            faceCount = 6,
            geometryVi = "Khối chỉ gồm 12 viên cạnh xoay quanh 8 đỉnh.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "UFR, UFL, DFR, DFL"
        ),
        PuzzleInfo(
            id = "gear_cube",
            name = "Gear Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Khối bánh răng có các cạnh xoay đồng bộ 180° theo chuyển động mặt.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "R2, U2, F2"
        ),
        PuzzleInfo(
            id = "ghost_cube",
            name = "Ghost Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Biến thể bất đối xứng nâng cao của 3×3, cần xoay lệch lớp trước khi giải.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "R, U, F, L, D, B"
        ),
        PuzzleInfo(
            id = "helicopter_cube",
            name = "Helicopter Cube",
            category = PuzzleCategory.SHAPE_MODS,
            defaultDimension = 3,
            faceCount = 6,
            geometryVi = "Khối xoay theo 12 cạnh (edge-turning) có khả năng jumbling biến hình.",
            inputMethodVi = "Trang thông tin cấu trúc.",
            cameraSupported = false,
            solverStatus = SolverSupportStatus.PLANNED,
            resourceNoteVi = "Chưa hỗ trợ bộ giải tự động.",
            supportedModes = emptyList(),
            notationSample = "UF, UR, UB, UL"
        )
    )

    fun findById(id: String): PuzzleInfo = allPuzzles.firstOrNull { it.id == id } ?: allPuzzles[1]
}
