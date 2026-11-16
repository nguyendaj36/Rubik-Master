package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.LearningProgress
import com.example.data.model.SavedCube
import com.example.data.model.SolveRecord
import com.example.data.model.UserSettings
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class RubikRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Người dùng cần đăng nhập Google trước khi truy cập dữ liệu đám mây.")
    }

    fun observeSavedCubes(userId: String): Flow<List<SavedCube>> = flow {
        val path = "users/$userId/saved_cubes"
        emitAll(
            db.collection("users").document(userId).collection("saved_cubes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedCube::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveCube(cube: SavedCube): Result<String> {
        val uid = requireUserId()
        val id = cube.id.ifBlank { "cube_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val docRef = db.collection("users").document(uid).collection("saved_cubes").document(id)
        val payload = mapOf(
            "userId" to uid,
            "name" to cube.name.take(100).ifBlank { "Rubik ${cube.puzzleId}" },
            "puzzleId" to cube.puzzleId,
            "dimension" to cube.dimension,
            "stateString" to cube.stateString,
            "source" to cube.source,
            "solutionMoves" to cube.solutionMoves,
            "solveMode" to cube.solveMode,
            "metric" to cube.metric,
            "moveCount" to cube.moveCount,
            "isFavorite" to cube.isFavorite,
            "isVerified" to cube.isVerified,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun getSavedCube(cubeId: String): Result<SavedCube?> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("saved_cubes").document(cubeId)
        return try {
            val snap = docRef.get().await()
            val item = snap.toObject(
                SavedCube::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateSavedCubeMeta(cubeId: String, name: String, isFavorite: Boolean): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("saved_cubes").document(cubeId)
        return try {
            docRef.update(
                mapOf(
                    "name" to name.take(100).ifBlank { "Rubik" },
                    "isFavorite" to isFavorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedCube(cubeId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("saved_cubes").document(cubeId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeSolveRecords(userId: String): Flow<List<SolveRecord>> = flow {
        val path = "users/$userId/solve_records"
        emitAll(
            db.collection("users").document(userId).collection("solve_records")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SolveRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addSolveRecord(record: SolveRecord): Result<String> {
        val uid = requireUserId()
        val id = record.id.ifBlank { "rec_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val docRef = db.collection("users").document(uid).collection("solve_records").document(id)
        val payload = mapOf(
            "userId" to uid,
            "puzzleId" to record.puzzleId,
            "dimension" to record.dimension,
            "scramble" to record.scramble.take(1000),
            "durationMs" to record.durationMs.coerceIn(0L, 36000000L),
            "inspectionUsedMs" to record.inspectionUsedMs.coerceIn(0L, 600000L),
            "mode" to record.mode,
            "difficulty" to record.difficulty,
            "penalty" to record.penalty,
            "completed" to record.completed,
            "isFavorite" to record.isFavorite,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateSolveRecord(recordId: String, penalty: String, isFavorite: Boolean): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("solve_records").document(recordId)
        return try {
            docRef.update(
                mapOf(
                    "penalty" to penalty,
                    "isFavorite" to isFavorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSolveRecord(recordId: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("solve_records").document(recordId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeLearningProgress(userId: String): Flow<List<LearningProgress>> = flow {
        val path = "users/$userId/learning_progress"
        emitAll(
            db.collection("users").document(userId).collection("learning_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LearningProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun upsertLearningProgress(
        lessonId: String,
        completed: Boolean,
        practiceCount: Long,
        bestQuizScore: Long
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("learning_progress").document(lessonId)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "practiceCount" to practiceCount.coerceIn(0L, 100000L),
                        "bestQuizScore" to bestQuizScore.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "lessonId" to lessonId,
                        "completed" to completed,
                        "practiceCount" to practiceCount.coerceIn(0L, 100000L),
                        "bestQuizScore" to bestQuizScore.coerceIn(0L, 100L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserSettings(userId: String): Flow<UserSettings?> = flow {
        val path = "users/$userId/preferences/settings"
        emitAll(
            db.collection("users").document(userId).collection("preferences").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveUserSettings(settings: UserSettings): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("preferences").document("settings")
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "syncEnabled" to settings.syncEnabled,
                        "inspectionSeconds" to settings.inspectionSeconds.coerceIn(0L, 60L),
                        "preferredMetric" to settings.preferredMetric,
                        "targetTimeMs" to settings.targetTimeMs.coerceIn(1000L, 3600000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "syncEnabled" to settings.syncEnabled,
                        "inspectionSeconds" to settings.inspectionSeconds.coerceIn(0L, 60L),
                        "preferredMetric" to settings.preferredMetric,
                        "targetTimeMs" to settings.targetTimeMs.coerceIn(1000L, 3600000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun exportBackupJson(cubes: List<SavedCube>, records: List<SolveRecord>): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMs", System.currentTimeMillis())

        val cubesArr = JSONArray()
        cubes.forEach { c ->
            cubesArr.put(JSONObject().apply {
                put("name", c.name)
                put("puzzleId", c.puzzleId)
                put("dimension", c.dimension)
                put("stateString", c.stateString)
                put("source", c.source)
                put("solutionMoves", c.solutionMoves)
                put("solveMode", c.solveMode)
                put("metric", c.metric)
                put("moveCount", c.moveCount)
                put("isFavorite", c.isFavorite)
                put("isVerified", c.isVerified)
            })
        }
        root.put("savedCubes", cubesArr)

        val recArr = JSONArray()
        records.forEach { r ->
            recArr.put(JSONObject().apply {
                put("puzzleId", r.puzzleId)
                put("dimension", r.dimension)
                put("scramble", r.scramble)
                put("durationMs", r.durationMs)
                put("inspectionUsedMs", r.inspectionUsedMs)
                put("mode", r.mode)
                put("difficulty", r.difficulty)
                put("penalty", r.penalty)
                put("completed", r.completed)
                put("isFavorite", r.isFavorite)
            })
        }
        root.put("solveRecords", recArr)
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Result<Int> {
        return try {
            val root = JSONObject(jsonString)
            var importedCount = 0
            val cubesArr = root.optJSONArray("savedCubes") ?: JSONArray()
            for (i in 0 until cubesArr.length()) {
                val obj = cubesArr.getJSONObject(i)
                val cube = SavedCube(
                    name = obj.optString("name", "Imported Cube"),
                    puzzleId = obj.optString("puzzleId", "cube_3x3"),
                    dimension = obj.optLong("dimension", 3L),
                    stateString = obj.optString("stateString", ""),
                    source = "import",
                    solutionMoves = obj.optString("solutionMoves", ""),
                    solveMode = obj.optString("solveMode", "none"),
                    metric = obj.optString("metric", "HTM"),
                    moveCount = obj.optLong("moveCount", 0L),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    isVerified = obj.optBoolean("isVerified", false)
                )
                if (cube.stateString.isNotBlank()) {
                    if (saveCube(cube).isSuccess) importedCount++
                }
            }
            val recArr = root.optJSONArray("solveRecords") ?: JSONArray()
            for (i in 0 until recArr.length()) {
                val obj = recArr.getJSONObject(i)
                val rec = SolveRecord(
                    puzzleId = obj.optString("puzzleId", "cube_3x3"),
                    dimension = obj.optLong("dimension", 3L),
                    scramble = obj.optString("scramble", ""),
                    durationMs = obj.optLong("durationMs", 0L),
                    inspectionUsedMs = obj.optLong("inspectionUsedMs", 0L),
                    mode = obj.optString("mode", "timer"),
                    difficulty = obj.optString("difficulty", "free"),
                    penalty = obj.optString("penalty", "none"),
                    completed = obj.optBoolean("completed", true),
                    isFavorite = obj.optBoolean("isFavorite", false)
                )
                if (addSolveRecord(rec).isSuccess) importedCount++
            }
            Result.success(importedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
