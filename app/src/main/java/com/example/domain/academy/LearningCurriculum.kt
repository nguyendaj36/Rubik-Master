package com.example.domain.academy

data class QuizQuestion(
    val questionVi: String,
    val optionsVi: List<String>,
    val correctIndex: Int,
    val explanationVi: String
)

data class LessonItem(
    val id: String,
    val order: Int,
    val titleVi: String,
    val levelVi: String,
    val durationMinutes: Int,
    val summaryVi: String,
    val contentBlocksVi: List<String>,
    val demoMoves: String,
    val quiz: List<QuizQuestion>
)

data class FormulaItem(
    val id: String,
    val name: String,
    val category: String, // "Beginner", "CFOP - F2L", "CFOP - OLL", "CFOP - PLL", "Roux", "ZZ", "2x2 Ortega", "4x4 Parity", "Pyraminx", "Skewb"
    val puzzleId: String,
    val difficultyVi: String,
    val purposeVi: String,
    val notation: String,
    val setupMoves: String // Moves applied from solved cube so demo plays the case and solves it!
)

object LearningCurriculum {

    val lessons: List<LessonItem> = listOf(
        LessonItem(
            id = "lesson_1_anatomy",
            order = 1,
            titleVi = "Cấu tạo Rubik & Quy tắc ký hiệu xoay",
            levelVi = "Cơ bản",
            durationMinutes = 5,
            summaryVi = "Làm quen 3 loại viên (Tâm, Cạnh, Góc) và ký hiệu chuẩn quốc tế WCA: U, D, R, L, F, B.",
            contentBlocksVi = listOf(
                "• 6 viên Tâm nằm ở chính giữa mỗi mặt và KHÔNG BAO GIỜ thay đổi vị trí tương đối trên Rubik 3×3 (Trắng đối Vàng, Đỏ đối Cam, Xanh lá đối Xanh dương).",
                "• 12 viên Cạnh có 2 màu; 8 viên Góc có 3 màu.",
                "• Chữ cái đơn (R, U, F...) = Xoay mặt đó 90° theo chiều kim đồng hồ khi nhìn thẳng vào mặt đó.",
                "• Dấu phẩy (R', U', F') = Xoay 90° ngược chiều kim đồng hồ. Số 2 (R2, U2) = Xoay 180°."
            ),
            demoMoves = "R U R' U'",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Ký hiệu R' nghĩa là xoay mặt Phải như thế nào?",
                    optionsVi = listOf(
                        "90° theo chiều kim đồng hồ",
                        "90° ngược chiều kim đồng hồ khi nhìn vào mặt Phải",
                        "180° hai vòng liên tiếp"
                    ),
                    correctIndex = 1,
                    explanationVi = "Dấu nháy đơn (') luôn biểu thị xoay ngược chiều kim đồng hồ 90°."
                ),
                QuizQuestion(
                    questionVi = "Trên khối Rubik 3×3 chuẩn, màu nào đối diện với mặt Trắng?",
                    optionsVi = listOf("Xanh dương", "Đỏ", "Vàng"),
                    correctIndex = 2,
                    explanationVi = "Cặp màu đối diện chuẩn WCA: Trắng-Vàng, Đỏ-Cam, Xanh lá-Xanh dương."
                )
            )
        ),
        LessonItem(
            id = "lesson_2_cross",
            order = 2,
            titleVi = "Tạo Chữ Thập Trắng (White Cross)",
            levelVi = "Cơ bản",
            durationMinutes = 7,
            summaryVi = "Đưa 4 viên cạnh có màu Trắng về quanh tâm Trắng đồng thời khớp màu tâm bên hông.",
            contentBlocksVi = listOf(
                "• Mẹo cho người mới (Hoa Cúc): Đưa 4 cạnh Trắng lên quanh tâm Vàng trước, xoay tầng trên để khớp màu cạnh hông với tâm tương ứng, rồi xoay 180° (F2/R2) xuống.",
                "• Luôn kiểm tra cả 2 màu của viên cạnh, không chỉ mặt Trắng."
            ),
            demoMoves = "F2 R U' R' F2",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Khi tạo Chữ Thập Trắng xong, điều kiện nào phải thỏa mãn?",
                    optionsVi = listOf(
                        "Chỉ cần 4 cạnh Trắng nằm quanh tâm Trắng",
                        "4 cạnh Trắng quanh tâm Trắng VÀ màu hông của từng cạnh trùng tâm 4 mặt bên",
                        "Cả 8 góc tầng 1 cũng phải xong"
                    ),
                    correctIndex = 1,
                    explanationVi = "Mỗi viên cạnh có 2 mặt, nên màu thứ hai phải trùng với tâm bên cạnh."
                )
            )
        ),
        LessonItem(
            id = "lesson_3_first_layer",
            order = 3,
            titleVi = "Hoàn thành 4 Góc Tầng 1 (Sexy Move)",
            levelVi = "Cơ bản",
            durationMinutes = 8,
            summaryVi = "Sử dụng tổ hợp 4 bước R U R' U' để chèn chuẩn xác 4 viên góc tầng đáy.",
            contentBlocksVi = listOf(
                "• Tổ hợp vàng 'Sexy Move': R U R' U' — lặp lại 6 lần sẽ đưa Rubik về nguyên trạng, rất dễ luyện ngón tay.",
                "• Đưa viên góc có màu Trắng lên ngay phía trên vị trí đích, rồi lặp R U R' U' (1, 3 hoặc 5 lần) đến khi khớp."
            ),
            demoMoves = "R U R' U' R U R' U' R U R' U'",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Lặp lại R U R' U' bao nhiêu lần liên tiếp từ trạng thái giải sẽ quay về trạng thái ban đầu?",
                    optionsVi = listOf("3 lần", "4 lần", "6 lần"),
                    correctIndex = 2,
                    explanationVi = "Tổ hợp R U R' U' có chu kỳ bậc 6 trên khối 3×3."
                )
            )
        ),
        LessonItem(
            id = "lesson_4_second_layer",
            order = 4,
            titleVi = "Giải Tầng Giữa (Tầng 2)",
            levelVi = "Cơ bản",
            durationMinutes = 10,
            summaryVi = "Chèn 4 viên cạnh không chứa màu Vàng vào tầng giữa bằng thuật toán đẩy trái/phải.",
            contentBlocksVi = listOf(
                "• Tìm cạnh ở tầng trên không có màu Vàng. Xoay tầng U để màu mặt trước khớp tâm thành chữ T ngược.",
                "• Đẩy sang Phải: U R U' R' U' F' U F.",
                "• Đẩy sang Trái: U' L' U L U F U' F'."
            ),
            demoMoves = "U R U' R' U' F' U F",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Những viên cạnh nào cần tìm để giải tầng giữa?",
                    optionsVi = listOf(
                        "Các cạnh có chứa màu Vàng",
                        "Các cạnh KHÔNG chứa màu Trắng và KHÔNG chứa màu Vàng",
                        "Bất kỳ viên góc nào"
                    ),
                    correctIndex = 1,
                    explanationVi = "Tầng giữa nằm giữa mặt Trắng và mặt Vàng nên các cạnh ở đây không chứa 2 màu này."
                )
            )
        ),
        LessonItem(
            id = "lesson_5_yellow_cross",
            order = 5,
            titleVi = "Tạo Chữ Thập Vàng (F R U R' U' F')",
            levelVi = "Cơ bản",
            durationMinutes = 6,
            summaryVi = "Chuyển đổi từ Chấm → Chữ L ngược → Đường thẳng ngang → Chữ Thập Vàng.",
            contentBlocksVi = listOf(
                "• Nếu mặt trên chỉ có tâm Vàng (Chấm): dùng F R U R' U' F' một lần sẽ ra chữ L.",
                "• Đặt chữ L ở góc trên-trái (9h-12h), lặp lại F R U R' U' F' sẽ ra Đường thẳng ngang.",
                "• Đặt Đường thẳng nằm ngang, lặp lại 1 lần nữa sẽ hoàn thành Chữ Thập Vàng."
            ),
            demoMoves = "F R U R' U' F'",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Khi xuất hiện Đường thẳng Vàng ở mặt trên, cần đặt nó theo hướng nào trước khi làm F R U R' U' F'?",
                    optionsVi = listOf("Nằm ngang (trái - phải)", "Nằm dọc (trước - sau)", "Hướng nào cũng được"),
                    correctIndex = 0,
                    explanationVi = "Đặt nằm ngang sẽ tạo chữ thập ngay sau 1 lần công thức."
                )
            )
        ),
        LessonItem(
            id = "lesson_6_oll_sune",
            order = 6,
            titleVi = "Định hướng mặt Vàng (Sune)",
            levelVi = "Trung cấp",
            durationMinutes = 8,
            summaryVi = "Lật 4 viên góc tầng cuối cùng về cùng mặt Vàng với công thức Sune: R U R' U R U2 R'.",
            contentBlocksVi = listOf(
                "• Khi thấy hình 'Con Cá' (1 góc Vàng đã lật đúng), đặt đầu con cá ở góc trước-trái (UFL) rồi làm R U R' U R U2 R'.",
                "• Nếu có 0 hoặc 2 góc Vàng: đặt sticker Vàng hướng về phía mình ở góc trước-trái rồi áp dụng Sune."
            ),
            demoMoves = "R U R' U R U2 R'",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Công thức Sune gồm chuỗi bước nào?",
                    optionsVi = listOf("R U R' U R U2 R'", "R U' R' U R U2 R'", "F R U R' U' F'"),
                    correctIndex = 0,
                    explanationVi = "Sune chuẩn là R U R' U R U2 R'."
                )
            )
        ),
        LessonItem(
            id = "lesson_7_pll_finish",
            order = 7,
            titleVi = "Hoán vị góc & cạnh cuối (T-Perm / U-Perm)",
            levelVi = "Trung cấp",
            durationMinutes = 10,
            summaryVi = "Đưa 4 góc và 4 cạnh tầng trên về đúng mặt xung quanh để hoàn tất khối Rubik.",
            contentBlocksVi = listOf(
                "• Hoán vị 2 góc kề & 2 cạnh (T-Perm): R U R' U' R' F R2 U' R' U' R U R' F'.",
                "• Hoán vị vòng 3 cạnh (Ua-Perm): R U' R U R U R U' R' U' R2."
            ),
            demoMoves = "R U' R U R U R U' R' U' R2",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Ở bước cuối cùng (PLL), ta xoay hoán vị các viên ở tầng nào?",
                    optionsVi = listOf("Tầng đáy", "Tầng giữa", "Tầng trên (tầng cuối)"),
                    correctIndex = 2,
                    explanationVi = "PLL (Permutation of Last Layer) hoán vị tầng cuối cùng."
                )
            )
        ),
        LessonItem(
            id = "lesson_8_cfop_f2l",
            order = 8,
            titleVi = "Nhập môn CFOP: F2L (First Two Layers)",
            levelVi = "Nâng cao",
            durationMinutes = 15,
            summaryVi = "Giải đồng thời Góc tầng 1 và Cạnh tầng 2 thành một cặp để giảm gần một nửa số bước.",
            contentBlocksVi = listOf(
                "• Thay vì giải góc xong mới giải cạnh, F2L ghép 1 góc + 1 cạnh trên tầng U rồi đưa cả cặp vào khe.",
                "• Tập nhận diện 3 trường hợp cơ bản khi cặp cùng nằm trên tầng U: khác màu trên mặt U, cùng màu trên mặt U, và màu Trắng hướng lên trên."
            ),
            demoMoves = "U R U' R' U' F' U F",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "F2L giải quyết đồng thời hai phần nào?",
                    optionsVi = listOf("Chữ thập + mặt Vàng", "Tầng 1 và Tầng 2", "OLL và PLL"),
                    correctIndex = 1,
                    explanationVi = "F2L viết tắt của First Two Layers (Hai tầng đầu tiên)."
                )
            )
        ),
        LessonItem(
            id = "lesson_9_fingertricks",
            order = 9,
            titleVi = "Kỹ thuật Fingertricks & Look-Ahead",
            levelVi = "Tốc độ (Speedcubing)",
            durationMinutes = 12,
            summaryVi = "Tối ưu hóa thao tác ngón trỏ, ngón áp út và đọc trước viên tiếp theo để phá mốc Sub-20.",
            contentBlocksVi = listOf(
                "• Giữ 2 ngón cái ở mặt trước (F), ngón giữa và áp út giữ mặt sau (B), để ngón trỏ đẩy U/U' thật nhanh.",
                "• Look-Ahead: Xoay chậm vừa phải ở F2L để mắt kịp tìm cặp tiếp theo, loại bỏ khoảng dừng (pause)."
            ),
            demoMoves = "R U R' U' R' F R F'",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Mục tiêu chính của kỹ thuật Look-Ahead là gì?",
                    optionsVi = listOf(
                        "Xoay thật nhanh rồi dừng lại nhìn",
                        "Giảm thời gian khựng giữa các bước bằng cách quan sát trước cặp tiếp theo",
                        "Không dùng tầng U"
                    ),
                    correctIndex = 1,
                    explanationVi = "Look-Ahead giúp dòng xoay liên tục, giảm pause khi giải F2L."
                )
            )
        ),
        LessonItem(
            id = "lesson_10_other_puzzles",
            order = 10,
            titleVi = "Mở rộng: 2×2 Ortega, 4×4 Parity & Pyraminx",
            levelVi = "Đa dạng khối",
            durationMinutes = 12,
            summaryVi = "Hiểu nguyên lý Rút gọn (Reduction) trên 4×4/5×5 và lỗi Parity chỉ có ở khối chẵn.",
            contentBlocksVi = listOf(
                "• Trên 4×4: Giải 6 tâm → Ghép 12 cặp cạnh → Giải như 3×3.",
                "• OLL Parity (1 cạnh bị lật): Rw2 B2 U2 Lw U2 Rw' U2 Rw U2 F2 Rw F2 Lw' B2 Rw2.",
                "• PLL Parity (2 cạnh đối diện đổi chỗ): 2R2 U2 2R2 Uw2 2R2 Uw2."
            ),
            demoMoves = "R U R' U' R U R' U'",
            quiz = listOf(
                QuizQuestion(
                    questionVi = "Thứ tự chuẩn của phương pháp Reduction trên Rubik 4×4 là gì?",
                    optionsVi = listOf(
                        "Góc → Cạnh → Tâm",
                        "Tâm → Ghép cạnh → Giải như 3×3",
                        "Tầng 1 → Tầng 2 → Tầng 3 → Tâm"
                    ),
                    correctIndex = 1,
                    explanationVi = "Ta gom 6 tâm trước, sau đó ghép 12 cặp cạnh và cuối cùng giải như 3×3."
                )
            )
        )
    )

    val formulas: List<FormulaItem> = listOf(
        // Beginner
        FormulaItem(
            id = "beg_sexy",
            name = "Sexy Move (Chèn góc cơ bản)",
            category = "Beginner",
            puzzleId = "cube_3x3",
            difficultyVi = "Cơ bản",
            purposeVi = "Chèn góc tầng 1 hoặc làm nền tảng cho nhiều công thức OLL.",
            notation = "R U R' U'",
            setupMoves = "U R U' R'"
        ),
        FormulaItem(
            id = "beg_edge_right",
            name = "Đẩy cạnh tầng 2 sang Phải",
            category = "Beginner",
            puzzleId = "cube_3x3",
            difficultyVi = "Cơ bản",
            purposeVi = "Đưa cạnh từ mặt U vào khe trước-phải (FR).",
            notation = "U R U' R' U' F' U F",
            setupMoves = "F' U' F U R U R' U'"
        ),
        FormulaItem(
            id = "beg_cross_line",
            name = "Chữ thập Vàng (FRUR'U'F')",
            category = "Beginner",
            puzzleId = "cube_3x3",
            difficultyVi = "Cơ bản",
            purposeVi = "Lật các cạnh mặt trên tạo chữ thập Vàng.",
            notation = "F R U R' U' F'",
            setupMoves = "F U R U' R' F'"
        ),
        // CFOP - F2L
        FormulaItem(
            id = "f2l_basic_insert",
            name = "F2L #1: Cặp ghép sẵn cơ bản",
            category = "CFOP - F2L",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Ghép góc-cạnh khác màu mặt trên và chèn vào khe FR.",
            notation = "U R U' R'",
            setupMoves = "R U R' U'"
        ),
        FormulaItem(
            id = "f2l_split",
            name = "F2L #4: Ghép cặp khi góc ở khe",
            category = "CFOP - F2L",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Tách góc và cạnh dính nhau sai hướng rồi chèn chuẩn.",
            notation = "R U' R' U R U2 R' U R U' R'",
            setupMoves = "R U R' U' R U2 R' U' R U R'"
        ),
        // CFOP - OLL
        FormulaItem(
            id = "oll_27_sune",
            name = "OLL 27 (Sune)",
            category = "CFOP - OLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Cơ bản",
            purposeVi = "Lật 3 góc mặt trên ngược chiều kim đồng hồ.",
            notation = "R U R' U R U2 R'",
            setupMoves = "R U2 R' U' R U' R'"
        ),
        FormulaItem(
            id = "oll_26_antisune",
            name = "OLL 26 (Anti-Sune)",
            category = "CFOP - OLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Lật 3 góc mặt trên theo chiều kim đồng hồ.",
            notation = "R U2 R' U' R U' R'",
            setupMoves = "R U R' U R U2 R'"
        ),
        FormulaItem(
            id = "oll_45_tshape",
            name = "OLL 45 (Chữ T)",
            category = "CFOP - OLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Định hướng nhanh OLL dạng chữ T bằng F + Sexy + F'.",
            notation = "F R U R' U' F'",
            setupMoves = "F U R U' R' F'"
        ),
        FormulaItem(
            id = "oll_33_sledge",
            name = "OLL 33 (Chữ T với cạnh)",
            category = "CFOP - OLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Lật 2 góc + 2 cạnh trong 8 bước siêu mượt.",
            notation = "R U R' U' R' F R F'",
            setupMoves = "F R' F' R U R U' R'"
        ),
        // CFOP - PLL
        FormulaItem(
            id = "pll_t_perm",
            name = "T-Perm",
            category = "CFOP - PLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Hoán đổi 2 góc bên phải và 2 cạnh đối diện nhau (trái-phải).",
            notation = "R U R' U' R' F R2 U' R' U' R U R' F'",
            setupMoves = "F R U' R' U R U R2 F' R U R U' R'"
        ),
        FormulaItem(
            id = "pll_ua_perm",
            name = "Ua-Perm",
            category = "CFOP - PLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Cơ bản",
            purposeVi = "Xoay vòng 3 cạnh ngược chiều kim đồng hồ (dùng R, U).",
            notation = "R U' R U R U R U' R' U' R2",
            setupMoves = "R2 U R U R' U' R' U' R' U R'"
        ),
        FormulaItem(
            id = "pll_j_perm",
            name = "Jb-Perm",
            category = "CFOP - PLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Nâng cao",
            purposeVi = "Hoán đổi 2 góc kề bên phải và 2 cạnh kề trước-phải.",
            notation = "R U R' F' R U R' U' R' F R2 U' R' U'",
            setupMoves = "U R U R2 F' R U R U' R' F R U' R'"
        ),
        FormulaItem(
            id = "pll_h_perm",
            name = "H-Perm",
            category = "CFOP - PLL",
            puzzleId = "cube_3x3",
            difficultyVi = "Trung bình",
            purposeVi = "Hoán đổi 2 cặp cạnh đối diện nhau bằng lớp giữa M.",
            notation = "M2 U M2 U2 M2 U M2",
            setupMoves = "M2 U' M2 U2 M2 U' M2"
        ),
        // Roux & ZZ
        FormulaItem(
            id = "roux_cmll_sune",
            name = "Roux CMLL / Eo-Arrow",
            category = "Roux",
            puzzleId = "cube_3x3",
            difficultyVi = "Nâng cao",
            purposeVi = "Xoay khối LSE (Last Six Edges) định hướng 4 cạnh trên bằng M và U.",
            notation = "M' U M U2 M' U M",
            setupMoves = "M' U' M U2 M' U' M"
        ),
        FormulaItem(
            id = "zz_ocll",
            name = "ZZ OCLL (Sune đối xứng)",
            category = "ZZ",
            puzzleId = "cube_3x3",
            difficultyVi = "Nâng cao",
            purposeVi = "Vì ZZ đã định hướng cạnh từ đầu (EOLine), chỉ cần xoay góc 2-gen R-U.",
            notation = "R U2 R2 U' R2 U' R2 U2 R",
            setupMoves = "R' U2 R2 U R2 U R2 U2 R'"
        ),
        // 2x2 Ortega
        FormulaItem(
            id = "ortega_pbl_adj",
            name = "2×2 Ortega PBL (Đổi 2 góc trước)",
            category = "2x2 Ortega",
            puzzleId = "cube_2x2",
            difficultyVi = "Trung bình",
            purposeVi = "Hoán đổi 2 cặp góc ở tầng trên và tầng dưới cùng lúc.",
            notation = "R2 U' B2 U2 R2 U' R2",
            setupMoves = "R2 U R2 U2 B2 U R2"
        ),
        // 4x4 Parity
        FormulaItem(
            id = "parity_4x4_pll",
            name = "4×4 PLL Parity",
            category = "4x4 Parity",
            puzzleId = "cube_4x4",
            difficultyVi = "Bắt buộc cho 4×4",
            purposeVi = "Hoán đổi 2 cặp cạnh đối diện trên tầng cuối mà không ảnh hưởng các phần khác.",
            notation = "2R2 U2 2R2 Uw2 2R2 Uw2",
            setupMoves = "Uw2 2R2 Uw2 2R2 U2 2R2"
        ),
        FormulaItem(
            id = "parity_4x4_oll",
            name = "4×4 OLL Parity (Lật 1 cạnh)",
            category = "4x4 Parity",
            puzzleId = "cube_4x4",
            difficultyVi = "Bắt buộc cho 4×4",
            purposeVi = "Lật ngược 1 cặp cạnh UF khi gặp số cạnh lật lẻ ở tầng cuối.",
            notation = "Rw2 B2 U2 Lw U2 Rw' U2 Rw U2 F2 Rw F2 Lw' B2 Rw2",
            setupMoves = "Rw2 B2 Lw F2 Rw' F2 U2 Rw' U2 Rw U2 Lw' U2 B2 Rw2"
        ),
        // Pyraminx & Skewb
        FormulaItem(
            id = "pyr_sledge",
            name = "Pyraminx Sledgehammer",
            category = "Pyraminx",
            puzzleId = "pyraminx",
            difficultyVi = "Cơ bản",
            purposeVi = "Lật 2 cạnh tầng trên và hoán vị vòng 3 cạnh trên Pyraminx.",
            notation = "R' L R L'",
            setupMoves = "L R' L' R"
        ),
        FormulaItem(
            id = "skewb_sledge",
            name = "Skewb Sledgehammer",
            category = "Skewb",
            puzzleId = "skewb",
            difficultyVi = "Cơ bản",
            purposeVi = "Công thức nền tảng hoán vị vòng 3 tâm và định hướng góc trên Skewb.",
            notation = "R' L R L'",
            setupMoves = "L R' L' R"
        )
    )
}
