package com.example.domain.solver

import com.example.domain.model.Move
import com.example.domain.model.TurnMetric

data class SolutionStage(
    val name: String,
    val moves: List<Move>,
    val descriptionVi: String
)

data class SolveResult(
    val puzzleId: String,
    val dimension: Int,
    val moves: List<Move>,
    val stages: List<SolutionStage>,
    val htmCount: Int,
    val qtmCount: Int,
    val stmCount: Int,
    val computeTimeMs: Long,
    val algorithmName: String,
    val metricUsed: TurnMetric,
    val optimalityLabel: String,
    val isProvenOptimal: Boolean,
    val isInputValidated: Boolean,
    val isSolutionVerified: Boolean
) {
    fun moveCountFor(metric: TurnMetric): Int = when (metric) {
        TurnMetric.HTM -> htmCount
        TurnMetric.QTM -> qtmCount
        TurnMetric.STM -> stmCount
    }

    fun notationString(): String = moves.joinToString(" ") { it.notation }
}

object MoveOptimizer {

    fun simplify(moves: List<Move>): List<Move> {
        if (moves.isEmpty()) return emptyList()
        val stack = mutableListOf<Move>()
        for (m in moves) {
            if (stack.isNotEmpty()) {
                val top = stack.last()
                if (top.baseFace == m.baseFace &&
                    top.layerDepth == m.layerDepth &&
                    top.isSliceOnly == m.isSliceOnly
                ) {
                    val combinedTurns = (top.turns + m.turns) % 4
                    stack.removeAt(stack.lastIndex)
                    if (combinedTurns != 0) {
                        val notation = Move.notationWithTurns(
                            m.baseFace, m.layerDepth, m.isSliceOnly, combinedTurns
                        )
                        stack.add(
                            m.copy(
                                notation = notation,
                                turns = combinedTurns,
                                explanationVi = Move.describeMoveVi(notation)
                            )
                        )
                    }
                    continue
                }
            }
            stack.add(m)
        }
        return stack
    }

    fun countHtm(moves: List<Move>): Int =
        moves.count { it.baseFace !in listOf('x', 'y', 'z') }

    fun countQtm(moves: List<Move>): Int =
        moves.filter { it.baseFace !in listOf('x', 'y', 'z') }.sumOf { it.qtmCost() }

    fun countStm(moves: List<Move>): Int =
        moves.count { it.baseFace !in listOf('x', 'y', 'z') }
}
