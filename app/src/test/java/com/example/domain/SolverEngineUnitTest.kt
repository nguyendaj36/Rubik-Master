package com.example.domain

import com.example.domain.model.CubeColor
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import com.example.domain.model.SolveMode
import com.example.domain.model.TurnMetric
import com.example.domain.solver.ChallengeDifficulty
import com.example.domain.solver.RubikSolverFacade
import com.example.domain.solver.ScrambleGenerator
import com.example.domain.solver.SolverOutcome
import com.example.domain.validation.CubeValidator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SolverEngineUnitTest {

    @Test
    fun solve2x2_multipleScrambles_allVerified() = runBlocking {
        val rng = Random(42)
        repeat(5) {
            val (scrambled, _) = ScrambleGenerator.generateScrambledNxN(2, ChallengeDifficulty.EXPERT, rng)
            val outcome = RubikSolverFacade.solveNxN(scrambled, SolveMode.OPTIMAL, TurnMetric.HTM)
            assertTrue("Expected Success for 2x2, got $outcome", outcome is SolverOutcome.Success)
            val res = (outcome as SolverOutcome.Success).result
            assertTrue(res.isSolutionVerified)
            assertTrue(scrambled.applyMoves(res.moves).isSolved())
        }
    }

    @Test
    fun solve3x3_kociembaAndBeginner_allVerified() = runBlocking {
        val rng = Random(123)
        repeat(5) {
            val (scrambled, _) = ScrambleGenerator.generateScrambledNxN(3, ChallengeDifficulty.EXPERT, rng)
            val fast = RubikSolverFacade.solveNxN(scrambled, SolveMode.FAST, TurnMetric.HTM)
            assertTrue("Expected Success for 3x3 FAST, got $fast", fast is SolverOutcome.Success)
            val fastRes = (fast as SolverOutcome.Success).result
            assertTrue(scrambled.applyMoves(fastRes.moves).isSolved())

            val beg = RubikSolverFacade.solveNxN(scrambled, SolveMode.BEGINNER, TurnMetric.HTM)
            assertTrue("Expected Success for 3x3 BEGINNER, got $beg", beg is SolverOutcome.Success)
            val begRes = (beg as SolverOutcome.Success).result
            assertTrue(scrambled.applyMoves(begRes.moves).isSolved())
        }
    }

    @Test
    fun solve4x4_moderateAndFullScrambles_verified() = runBlocking {
        val rng = Random(77)
        repeat(2) { idx ->
            val (scrambled, scSeq) = ScrambleGenerator.generateScrambledNxN(4, ChallengeDifficulty.MEDIUM, rng)
            val outcome = RubikSolverFacade.solveNxN(scrambled, SolveMode.FAST, TurnMetric.HTM)
            if (outcome !is SolverOutcome.Success) {
                val stages = com.example.domain.solver.NxNReductionSolver.solve4x4Stages(scrambled)
                var s = scrambled
                val report = buildString {
                    append("Run $idx scramble=${scSeq.notationString}\n")
                    for (st in stages) {
                        s = s.applyMoves(st.moves)
                        append("Stage '${st.name}' (${st.moves.size}m) -> centersSolved=${com.example.domain.solver.NxNReductionSolver.allCentersSolved4x4(s)}, pairedEdges=${com.example.domain.solver.NxNReductionSolver.countPairedEdges4x4(s)}, solved=${s.isSolved()}\n")
                    }
                }
                org.junit.Assert.fail("4x4 failed: $outcome\n$report")
            }
            val res = (outcome as SolverOutcome.Success).result
            assertTrue(scrambled.applyMoves(res.moves).isSolved())
        }
    }

    @Test
    fun solve5x5_moderateScrambles_verified() = runBlocking {
        val rng = Random(88)
        val (scrambled, scSeq) = ScrambleGenerator.generateScrambledNxN(5, ChallengeDifficulty.MEDIUM, rng)
        val outcome = RubikSolverFacade.solveNxN(scrambled, SolveMode.FAST, TurnMetric.HTM)
        if (outcome !is SolverOutcome.Success) {
            val stages = com.example.domain.solver.NxNReductionSolver.solve5x5Stages(scrambled)
            var s = scrambled
            val report = buildString {
                append("scramble=${scSeq.notationString}\n")
                for (st in stages) {
                    s = s.applyMoves(st.moves)
                    append("Stage '${st.name}' (${st.moves.size}m) -> centersSolved=${com.example.domain.solver.NxNReductionSolver.allCentersSolved5x5(s)}, pairedWings=${com.example.domain.solver.NxNReductionSolver.countPairedWings5x5(s)}, solved=${s.isSolved()}\n")
                }
            }
            org.junit.Assert.fail("5x5 failed: $outcome\n$report")
        }
        val res = (outcome as SolverOutcome.Success).result
        assertTrue(scrambled.applyMoves(res.moves).isSolved())
    }

    @Test
    fun solvePyraminxAndSkewb_allVerified() = runBlocking {
        val rng = Random(99)
        repeat(4) {
            val (pyr, _) = ScrambleGenerator.generateScrambledPyraminx(ChallengeDifficulty.EXPERT, rng)
            val pyrOut = RubikSolverFacade.solvePyraminx(pyr, TurnMetric.HTM)
            assertTrue("Expected Success for Pyraminx, got $pyrOut", pyrOut is SolverOutcome.Success)
            val pyrRes = (pyrOut as SolverOutcome.Success).result
            assertTrue(pyr.applyMoves(pyrRes.moves.map { it.notation }).isSolved())

            val (skewb, _) = ScrambleGenerator.generateScrambledSkewb(ChallengeDifficulty.EXPERT, rng)
            val skOut = RubikSolverFacade.solveSkewb(skewb, TurnMetric.HTM)
            assertTrue("Expected Success for Skewb, got $skOut", skOut is SolverOutcome.Success)
            val skRes = (skOut as SolverOutcome.Success).result
            assertTrue(skewb.applyMoves(skRes.moves.map { it.notation }).isSolved())
        }
    }

    @Test
    fun validator_detectsTwistedCornerAndFlippedEdge() {
        val solved = NxNCubeState.solved(3)
        assertTrue(CubeValidator.validateNxN(solved).isValid)

        // Twist URF corner (U[2,2] <-> R[0,0] <-> F[0,2])
        val twisted = solved.copyState()
        val u = twisted.get(0, 2, 2)
        val r = twisted.get(1, 0, 0)
        val f = twisted.get(2, 0, 2)
        twisted.set(0, 2, 2, r)
        twisted.set(1, 0, 0, f)
        twisted.set(2, 0, 2, u)
        val twistRes = CubeValidator.validateNxN(twisted)
        assertFalse(twistRes.isValid)
        assertTrue(twistRes.errors.isNotEmpty())

        // Flip UF edge (U[2,1] <-> F[0,1])
        val flipped = solved.copyState()
        val eu = flipped.get(0, 2, 1)
        val ef = flipped.get(2, 0, 1)
        flipped.set(0, 2, 1, ef)
        flipped.set(2, 0, 1, eu)
        val flipRes = CubeValidator.validateNxN(flipped)
        assertFalse(flipRes.isValid)
    }
}
