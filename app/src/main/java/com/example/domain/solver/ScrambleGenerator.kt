package com.example.domain.solver

import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import kotlin.random.Random

enum class ChallengeDifficulty(
    val code: String,
    val labelVi: String,
    val descriptionVi: String,
    val targetDistanceRange: IntRange
) {
    VERY_EASY("very_easy", "Rất dễ", "Khoảng cách giải ~2–4 bước", 2..4),
    EASY("easy", "Dễ", "Khoảng cách giải ~5–7 bước", 5..7),
    MEDIUM("medium", "Trung bình", "Khoảng cách giải ~9–12 bước", 9..12),
    HARD("hard", "Khó", "Trạng thái sâu ~14–17 bước", 14..17),
    VERY_HARD("very_hard", "Rất khó", "Trạng thái xáo trộn sâu ~18–20 bước", 18..20),
    EXPERT("expert", "Chuyên gia", "Xáo trộn chuẩn thi đấu WCA", 20..25),
    RANDOM("random", "Ngẫu nhiên", "Độ sâu chọn ngẫu nhiên mỗi lượt", 4..22)
}

data class ScrambleResult(
    val puzzleId: String,
    val dimension: Int,
    val moves: List<Move>,
    val notationString: String,
    val difficulty: ChallengeDifficulty,
    val estimatedDistance: Int
)

object ScrambleGenerator {

    private val faces6 = charArrayOf('U', 'D', 'R', 'L', 'F', 'B')
    private val axisOf = mapOf('U' to 0, 'D' to 0, 'R' to 1, 'L' to 1, 'F' to 2, 'B' to 2)
    private val suffixes = arrayOf("", "'", "2")

    fun generateNxNScramble(
        dimension: Int,
        difficulty: ChallengeDifficulty = ChallengeDifficulty.EXPERT,
        random: Random = Random.Default
    ): ScrambleResult {
        val length = when (dimension) {
            2 -> when (difficulty) {
                ChallengeDifficulty.VERY_EASY -> random.nextInt(2, 4)
                ChallengeDifficulty.EASY -> random.nextInt(4, 6)
                ChallengeDifficulty.MEDIUM -> random.nextInt(6, 9)
                ChallengeDifficulty.HARD -> random.nextInt(9, 11)
                ChallengeDifficulty.VERY_HARD, ChallengeDifficulty.EXPERT -> 11
                ChallengeDifficulty.RANDOM -> random.nextInt(3, 12)
            }
            3 -> when (difficulty) {
                ChallengeDifficulty.VERY_EASY -> random.nextInt(2, 5)
                ChallengeDifficulty.EASY -> random.nextInt(5, 8)
                ChallengeDifficulty.MEDIUM -> random.nextInt(9, 13)
                ChallengeDifficulty.HARD -> random.nextInt(14, 18)
                ChallengeDifficulty.VERY_HARD -> random.nextInt(18, 21)
                ChallengeDifficulty.EXPERT -> random.nextInt(20, 26)
                ChallengeDifficulty.RANDOM -> random.nextInt(4, 24)
            }
            4 -> when (difficulty) {
                ChallengeDifficulty.VERY_EASY -> random.nextInt(4, 7)
                ChallengeDifficulty.EASY -> random.nextInt(8, 12)
                ChallengeDifficulty.MEDIUM -> random.nextInt(15, 22)
                ChallengeDifficulty.HARD -> random.nextInt(25, 32)
                ChallengeDifficulty.VERY_HARD, ChallengeDifficulty.EXPERT -> 40
                ChallengeDifficulty.RANDOM -> random.nextInt(10, 40)
            }
            5 -> when (difficulty) {
                ChallengeDifficulty.VERY_EASY -> random.nextInt(5, 9)
                ChallengeDifficulty.EASY -> random.nextInt(10, 16)
                ChallengeDifficulty.MEDIUM -> random.nextInt(20, 30)
                else -> 55
            }
            else -> 20 + dimension * 8
        }

        val maxWideDepth = dimension / 2
        val resultMoves = mutableListOf<Move>()
        var lastFace = ' '
        var lastAxis = -1
        var sameAxisCount = 0

        while (resultMoves.size < length) {
            val f = faces6[random.nextInt(faces6.size)]
            val axis = axisOf[f]!!
            if (f == lastFace) continue
            if (axis == lastAxis && sameAxisCount >= 2) continue

            val depth = if (dimension >= 4 && maxWideDepth >= 2 && random.nextFloat() < 0.42f) {
                random.nextInt(2, maxWideDepth + 1)
            } else 1
            val suffix = suffixes[random.nextInt(suffixes.size)]
            val baseStr = if (depth == 1) "$f$suffix"
            else if (depth == 2) "${f}w$suffix"
            else "${depth}${f}w$suffix"

            val m = Move.parse(baseStr, stage = "Scramble") ?: continue
            resultMoves.add(m)
            if (axis == lastAxis) sameAxisCount++ else sameAxisCount = 1
            lastFace = f
            lastAxis = axis
        }

        return ScrambleResult(
            puzzleId = when (dimension) {
                2 -> "cube_2x2"
                3 -> "cube_3x3"
                4 -> "cube_4x4"
                5 -> "cube_5x5"
                else -> "cube_nxn"
            },
            dimension = dimension,
            moves = resultMoves,
            notationString = resultMoves.joinToString(" ") { it.notation },
            difficulty = difficulty,
            estimatedDistance = resultMoves.size
        )
    }

    fun generatePyraminxScramble(
        difficulty: ChallengeDifficulty = ChallengeDifficulty.EXPERT,
        random: Random = Random.Default
    ): ScrambleResult {
        val bodyCount = when (difficulty) {
            ChallengeDifficulty.VERY_EASY -> 3
            ChallengeDifficulty.EASY -> 5
            ChallengeDifficulty.MEDIUM -> 8
            else -> 11
        }
        val axes = charArrayOf('U', 'L', 'R', 'B')
        val moves = mutableListOf<Move>()
        var last = ' '
        while (moves.size < bodyCount) {
            val a = axes[random.nextInt(axes.size)]
            if (a == last) continue
            last = a
            val ccw = random.nextBoolean()
            val tok = if (ccw) "$a'" else "$a"
            moves.add(
                Move(
                    notation = tok,
                    baseFace = a,
                    layerDepth = 2,
                    turns = if (ccw) 3 else 1,
                    stage = "Scramble",
                    explanationVi = Move.describeMoveVi(tok)
                )
            )
        }
        // Add random tip twists
        for (tip in charArrayOf('u', 'l', 'r', 'b')) {
            val r = random.nextInt(3)
            if (r == 1 || r == 2) {
                val tok = if (r == 2) "$tip'" else "$tip"
                moves.add(
                    Move(
                        notation = tok,
                        baseFace = tip,
                        layerDepth = 1,
                        turns = if (r == 2) 3 else 1,
                        stage = "Scramble"
                    )
                )
            }
        }
        return ScrambleResult(
            puzzleId = "pyraminx",
            dimension = 3,
            moves = moves,
            notationString = moves.joinToString(" ") { it.notation },
            difficulty = difficulty,
            estimatedDistance = moves.size
        )
    }

    fun generateSkewbScramble(
        difficulty: ChallengeDifficulty = ChallengeDifficulty.EXPERT,
        random: Random = Random.Default
    ): ScrambleResult {
        val count = when (difficulty) {
            ChallengeDifficulty.VERY_EASY -> 3
            ChallengeDifficulty.EASY -> 5
            ChallengeDifficulty.MEDIUM -> 8
            else -> 11
        }
        val axes = charArrayOf('R', 'L', 'U', 'B')
        val moves = mutableListOf<Move>()
        var last = ' '
        while (moves.size < count) {
            val a = axes[random.nextInt(axes.size)]
            if (a == last) continue
            last = a
            val ccw = random.nextBoolean()
            val tok = if (ccw) "$a'" else "$a"
            moves.add(
                Move(
                    notation = tok,
                    baseFace = a,
                    layerDepth = 1,
                    turns = if (ccw) 3 else 1,
                    stage = "Scramble"
                )
            )
        }
        return ScrambleResult(
            puzzleId = "skewb",
            dimension = 2,
            moves = moves,
            notationString = moves.joinToString(" ") { it.notation },
            difficulty = difficulty,
            estimatedDistance = moves.size
        )
    }

    fun generateMegaminxScrambleString(random: Random = Random.Default): String {
        val sb = StringBuilder()
        repeat(7) { row ->
            repeat(10) { col ->
                val move = if (col % 2 == 0) {
                    if (random.nextBoolean()) "R++" else "R--"
                } else {
                    if (random.nextBoolean()) "D++" else "D--"
                }
                sb.append(move).append(' ')
            }
            sb.append(if (random.nextBoolean()) "U" else "U'")
            if (row < 6) sb.append('\n')
        }
        return sb.toString()
    }

    fun generateScrambledNxN(
        dimension: Int,
        difficulty: ChallengeDifficulty,
        random: Random = Random.Default
    ): Pair<NxNCubeState, ScrambleResult> {
        val scramble = generateNxNScramble(dimension, difficulty, random)
        val state = NxNCubeState.solved(dimension).applyMoves(scramble.moves)
        return state to scramble
    }

    fun generateScrambledPyraminx(
        difficulty: ChallengeDifficulty,
        random: Random = Random.Default
    ): Pair<PyraminxState, ScrambleResult> {
        val scramble = generatePyraminxScramble(difficulty, random)
        val state = PyraminxState.solved().applyMoves(scramble.moves.map { it.notation })
        return state to scramble
    }

    fun generateScrambledSkewb(
        difficulty: ChallengeDifficulty,
        random: Random = Random.Default
    ): Pair<SkewbState, ScrambleResult> {
        val scramble = generateSkewbScramble(difficulty, random)
        val state = SkewbState.solved().applyMoves(scramble.moves.map { it.notation })
        return state to scramble
    }
}
