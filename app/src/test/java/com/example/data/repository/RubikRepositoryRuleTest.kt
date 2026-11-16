package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.SavedCube
import com.example.data.model.SolveRecord
import com.example.data.model.UserSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class RubikRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun saveCube_authenticatedOwner_persistsAndObserves() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repository = RubikRepository(firestore, auth)
        val cubeId = "cube_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val saveResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveCube(
                SavedCube(
                    id = cubeId,
                    name = "Test 3x3 Solve",
                    puzzleId = "cube_3x3",
                    dimension = 3L,
                    stateString = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB",
                    source = "manual",
                    solutionMoves = "R U R' U'",
                    solveMode = "fast",
                    metric = "HTM",
                    moveCount = 4L,
                    isFavorite = false,
                    isVerified = true
                )
            )
        }
        assertTrue(saveResult.isSuccess)

        val observed = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeSavedCubes(uid).first { list -> list.any { it.id == cubeId } }
        }
        assertTrue(observed.any { it.id == cubeId && it.name == "Test 3x3 Solve" })

        val updateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.updateSavedCubeMeta(cubeId, "Renamed 3x3", true)
        }
        assertTrue(updateRes.isSuccess)
    }

    @Test
    fun addSolveRecord_andUserSettings_authenticatedOwner_succeeds() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repository = RubikRepository(firestore, auth)

        val recRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addSolveRecord(
                SolveRecord(
                    puzzleId = "cube_3x3",
                    dimension = 3L,
                    scramble = "R U2 F' L D",
                    durationMs = 13540L,
                    inspectionUsedMs = 4500L,
                    mode = "speed_challenge",
                    difficulty = "medium",
                    penalty = "none",
                    completed = true,
                    isFavorite = false
                )
            )
        }
        assertTrue(recRes.isSuccess)

        val prefRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveUserSettings(
                UserSettings(
                    syncEnabled = true,
                    inspectionSeconds = 15L,
                    preferredMetric = "HTM",
                    targetTimeMs = 15000L
                )
            )
        }
        assertTrue(prefRes.isSuccess)
    }

    @Test
    fun crossUserAccess_savedCubes_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = RubikRepository(firestore, auth)
        val cubeId = "cube_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveCube(
                SavedCube(
                    id = cubeId,
                    name = "Alice Private Cube",
                    puzzleId = "cube_3x3",
                    dimension = 3L,
                    stateString = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB",
                    source = "manual",
                    solutionMoves = "",
                    solveMode = "none",
                    metric = "HTM",
                    moveCount = 0L,
                    isFavorite = false,
                    isVerified = false
                )
            ).getOrThrow()
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = RubikRepository(firestore, auth)

        var thrown: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeSavedCubes(aliceUid).first()
            }
        } catch (e: Throwable) {
            thrown = e
        }
        val firestoreEx = thrown?.unwrapFirestoreException()
        assertNotNull("Expected FirebaseFirestoreException, got $thrown", firestoreEx)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
    }

    @Test
    fun unauthenticatedUser_observeSavedCubes_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = RubikRepository(firestore, auth)

        var thrown: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeSavedCubes("alice_unauth").first()
            }
        } catch (e: Throwable) {
            thrown = e
        }
        val firestoreEx = thrown?.unwrapFirestoreException()
        assertNotNull("Expected FirebaseFirestoreException, got $thrown", firestoreEx)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx?.code)
    }

    private companion object {
        const val ALICE_EMAIL = "alice_rubik@test.com"
        const val BOB_EMAIL = "bob_rubik@test.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
