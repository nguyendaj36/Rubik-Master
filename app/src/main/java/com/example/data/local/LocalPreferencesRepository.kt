package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LearningProgress
import com.example.data.model.SavedCube
import com.example.data.model.SolveRecord
import com.example.domain.model.CubeColorPalette
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rubik_master_prefs")

data class LocalPrefsState(
    val guestMode: Boolean = false,
    val language: String = "vi", // "vi", "en"
    val themeMode: String = "dark", // "system", "dark", "light"
    val accentTheme: String = "cyan", // "cyan", "cobalt", "emerald", "amber", "violet"
    val colorPalette: CubeColorPalette = CubeColorPalette(),
    val tempScanDimension: Int = 3,
    val tempScanState: String = "",
    val inspectionSeconds: Int = 15,
    val preferredMetric: String = "HTM",
    val syncEnabled: Boolean = true,
    val targetTimeMs: Long = 20000L
)

class LocalPreferencesRepository(private val context: Context) {

    private object Keys {
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val WHITE_HEX = longPreferencesKey("white_hex")
        val YELLOW_HEX = longPreferencesKey("yellow_hex")
        val RED_HEX = longPreferencesKey("red_hex")
        val ORANGE_HEX = longPreferencesKey("orange_hex")
        val GREEN_HEX = longPreferencesKey("green_hex")
        val BLUE_HEX = longPreferencesKey("blue_hex")
        val TEMP_SCAN_DIM = intPreferencesKey("temp_scan_dim")
        val TEMP_SCAN_STATE = stringPreferencesKey("temp_scan_state")
        val INSPECTION_SECONDS = intPreferencesKey("inspection_seconds")
        val PREFERRED_METRIC = stringPreferencesKey("preferred_metric")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val TARGET_TIME_MS = longPreferencesKey("target_time_ms")
        val GUEST_CUBES_JSON = stringPreferencesKey("guest_cubes_json")
        val GUEST_RECORDS_JSON = stringPreferencesKey("guest_records_json")
        val GUEST_LEARNING_JSON = stringPreferencesKey("guest_learning_json")
    }

    val preferencesFlow: Flow<LocalPrefsState> = context.dataStore.data.map { prefs ->
        LocalPrefsState(
            guestMode = prefs[Keys.GUEST_MODE] ?: false,
            language = prefs[Keys.LANGUAGE] ?: "vi",
            themeMode = prefs[Keys.THEME_MODE] ?: "dark",
            accentTheme = prefs[Keys.ACCENT_THEME] ?: "cyan",
            colorPalette = CubeColorPalette(
                whiteHex = prefs[Keys.WHITE_HEX] ?: 0xFFF8FAFC,
                yellowHex = prefs[Keys.YELLOW_HEX] ?: 0xFFFFD600,
                redHex = prefs[Keys.RED_HEX] ?: 0xFFE53935,
                orangeHex = prefs[Keys.ORANGE_HEX] ?: 0xFFFF6D00,
                greenHex = prefs[Keys.GREEN_HEX] ?: 0xFF00C853,
                blueHex = prefs[Keys.BLUE_HEX] ?: 0xFF2979FF
            ),
            tempScanDimension = prefs[Keys.TEMP_SCAN_DIM] ?: 3,
            tempScanState = prefs[Keys.TEMP_SCAN_STATE] ?: "",
            inspectionSeconds = prefs[Keys.INSPECTION_SECONDS] ?: 15,
            preferredMetric = prefs[Keys.PREFERRED_METRIC] ?: "HTM",
            syncEnabled = prefs[Keys.SYNC_ENABLED] ?: true,
            targetTimeMs = prefs[Keys.TARGET_TIME_MS] ?: 20000L
        )
    }

    val guestSavedCubesFlow: Flow<List<SavedCube>> = context.dataStore.data.map { prefs ->
        parseSavedCubes(prefs[Keys.GUEST_CUBES_JSON])
    }

    val guestSolveRecordsFlow: Flow<List<SolveRecord>> = context.dataStore.data.map { prefs ->
        parseSolveRecords(prefs[Keys.GUEST_RECORDS_JSON])
    }

    val guestLearningProgressFlow: Flow<List<LearningProgress>> = context.dataStore.data.map { prefs ->
        parseLearningProgress(prefs[Keys.GUEST_LEARNING_JSON])
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GUEST_MODE] = enabled }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = if (language == "en") "en" else "vi" }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setAccentTheme(accentTheme: String) {
        context.dataStore.edit { it[Keys.ACCENT_THEME] = accentTheme }
    }

    suspend fun setColorPalette(palette: CubeColorPalette) {
        context.dataStore.edit {
            it[Keys.WHITE_HEX] = palette.whiteHex
            it[Keys.YELLOW_HEX] = palette.yellowHex
            it[Keys.RED_HEX] = palette.redHex
            it[Keys.ORANGE_HEX] = palette.orangeHex
            it[Keys.GREEN_HEX] = palette.greenHex
            it[Keys.BLUE_HEX] = palette.blueHex
        }
    }

    suspend fun saveTempScan(dimension: Int, serializedState: String) {
        context.dataStore.edit {
            it[Keys.TEMP_SCAN_DIM] = dimension
            it[Keys.TEMP_SCAN_STATE] = serializedState
        }
    }

    suspend fun clearTempScan() {
        context.dataStore.edit {
            it.remove(Keys.TEMP_SCAN_STATE)
        }
    }

    suspend fun updateLocalSettings(
        inspectionSeconds: Int,
        preferredMetric: String,
        syncEnabled: Boolean,
        targetTimeMs: Long
    ) {
        context.dataStore.edit {
            it[Keys.INSPECTION_SECONDS] = inspectionSeconds
            it[Keys.PREFERRED_METRIC] = preferredMetric
            it[Keys.SYNC_ENABLED] = syncEnabled
            it[Keys.TARGET_TIME_MS] = targetTimeMs
        }
    }

    // --- Offline Guest CRUD ---

    suspend fun saveGuestCube(cube: SavedCube): Result<String> = runCatching {
        val id = cube.id.ifBlank { "local_cube_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val nowTs = Timestamp.now()
        val entry = cube.copy(
            id = id,
            userId = "guest",
            name = cube.name.take(100).ifBlank { "Rubik ${cube.puzzleId}" },
            createdAt = cube.createdAt ?: nowTs,
            updatedAt = nowTs
        )
        context.dataStore.edit { prefs ->
            val current = parseSavedCubes(prefs[Keys.GUEST_CUBES_JSON]).toMutableList()
            current.removeAll { it.id == id }
            current.add(0, entry)
            prefs[Keys.GUEST_CUBES_JSON] = serializeSavedCubes(current)
        }
        id
    }

    suspend fun updateGuestCubeMeta(cubeId: String, name: String, isFavorite: Boolean): Result<Unit> = runCatching {
        context.dataStore.edit { prefs ->
            val current = parseSavedCubes(prefs[Keys.GUEST_CUBES_JSON]).map { c ->
                if (c.id == cubeId) {
                    c.copy(
                        name = name.take(100).ifBlank { "Rubik" },
                        isFavorite = isFavorite,
                        updatedAt = Timestamp.now()
                    )
                } else c
            }
            prefs[Keys.GUEST_CUBES_JSON] = serializeSavedCubes(current)
        }
    }

    suspend fun deleteGuestCube(cubeId: String): Result<Unit> = runCatching {
        context.dataStore.edit { prefs ->
            val current = parseSavedCubes(prefs[Keys.GUEST_CUBES_JSON]).filterNot { it.id == cubeId }
            prefs[Keys.GUEST_CUBES_JSON] = serializeSavedCubes(current)
        }
    }

    suspend fun addGuestSolveRecord(record: SolveRecord): Result<String> = runCatching {
        val id = record.id.ifBlank { "local_rec_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
        val nowTs = Timestamp.now()
        val entry = record.copy(
            id = id,
            userId = "guest",
            scramble = record.scramble.take(1000),
            durationMs = record.durationMs.coerceIn(0L, 36000000L),
            inspectionUsedMs = record.inspectionUsedMs.coerceIn(0L, 600000L),
            createdAt = record.createdAt ?: nowTs,
            updatedAt = nowTs
        )
        context.dataStore.edit { prefs ->
            val current = parseSolveRecords(prefs[Keys.GUEST_RECORDS_JSON]).toMutableList()
            current.removeAll { it.id == id }
            current.add(0, entry)
            prefs[Keys.GUEST_RECORDS_JSON] = serializeSolveRecords(current)
        }
        id
    }

    suspend fun updateGuestSolveRecord(recordId: String, penalty: String, isFavorite: Boolean): Result<Unit> = runCatching {
        context.dataStore.edit { prefs ->
            val current = parseSolveRecords(prefs[Keys.GUEST_RECORDS_JSON]).map { r ->
                if (r.id == recordId) {
                    r.copy(penalty = penalty, isFavorite = isFavorite, updatedAt = Timestamp.now())
                } else r
            }
            prefs[Keys.GUEST_RECORDS_JSON] = serializeSolveRecords(current)
        }
    }

    suspend fun deleteGuestSolveRecord(recordId: String): Result<Unit> = runCatching {
        context.dataStore.edit { prefs ->
            val current = parseSolveRecords(prefs[Keys.GUEST_RECORDS_JSON]).filterNot { it.id == recordId }
            prefs[Keys.GUEST_RECORDS_JSON] = serializeSolveRecords(current)
        }
    }

    suspend fun upsertGuestLearningProgress(
        lessonId: String,
        completed: Boolean,
        practiceCount: Long,
        bestQuizScore: Long
    ): Result<Unit> = runCatching {
        context.dataStore.edit { prefs ->
            val current = parseLearningProgress(prefs[Keys.GUEST_LEARNING_JSON]).toMutableList()
            val existingIdx = current.indexOfFirst { it.lessonId == lessonId || it.id == lessonId }
            val nowTs = Timestamp.now()
            val updated = LearningProgress(
                id = lessonId,
                userId = "guest",
                lessonId = lessonId,
                completed = completed,
                practiceCount = practiceCount.coerceIn(0L, 100000L),
                bestQuizScore = bestQuizScore.coerceIn(0L, 100L),
                createdAt = if (existingIdx >= 0) current[existingIdx].createdAt else nowTs,
                updatedAt = nowTs
            )
            if (existingIdx >= 0) current[existingIdx] = updated else current.add(updated)
            prefs[Keys.GUEST_LEARNING_JSON] = serializeLearningProgress(current)
        }
    }

    suspend fun importGuestBackupJson(jsonString: String): Result<Int> = runCatching {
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
            if (cube.stateString.isNotBlank() && saveGuestCube(cube).isSuccess) {
                importedCount++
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
            if (addGuestSolveRecord(rec).isSuccess) {
                importedCount++
            }
        }
        importedCount
    }

    private fun parseSavedCubes(raw: String?): List<SavedCube> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val sec = o.optLong("createdSec", 0L)
                SavedCube(
                    id = o.optString("id", ""),
                    userId = "guest",
                    name = o.optString("name", ""),
                    puzzleId = o.optString("puzzleId", "cube_3x3"),
                    dimension = o.optLong("dimension", 3L),
                    stateString = o.optString("stateString", ""),
                    source = o.optString("source", "manual"),
                    solutionMoves = o.optString("solutionMoves", ""),
                    solveMode = o.optString("solveMode", "fast"),
                    metric = o.optString("metric", "HTM"),
                    moveCount = o.optLong("moveCount", 0L),
                    isFavorite = o.optBoolean("isFavorite", false),
                    isVerified = o.optBoolean("isVerified", false),
                    createdAt = if (sec > 0L) Timestamp(sec, 0) else null
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeSavedCubes(items: List<SavedCube>): String {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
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
                put("createdSec", c.createdAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseSolveRecords(raw: String?): List<SolveRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val sec = o.optLong("createdSec", 0L)
                SolveRecord(
                    id = o.optString("id", ""),
                    userId = "guest",
                    puzzleId = o.optString("puzzleId", "cube_3x3"),
                    dimension = o.optLong("dimension", 3L),
                    scramble = o.optString("scramble", ""),
                    durationMs = o.optLong("durationMs", 0L),
                    inspectionUsedMs = o.optLong("inspectionUsedMs", 0L),
                    mode = o.optString("mode", "timer"),
                    difficulty = o.optString("difficulty", "free"),
                    penalty = o.optString("penalty", "none"),
                    completed = o.optBoolean("completed", true),
                    isFavorite = o.optBoolean("isFavorite", false),
                    createdAt = if (sec > 0L) Timestamp(sec, 0) else null
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeSolveRecords(items: List<SolveRecord>): String {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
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
                put("createdSec", r.createdAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseLearningProgress(raw: String?): List<LearningProgress> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val lid = o.optString("lessonId", "")
                LearningProgress(
                    id = lid,
                    userId = "guest",
                    lessonId = lid,
                    completed = o.optBoolean("completed", false),
                    practiceCount = o.optLong("practiceCount", 0L),
                    bestQuizScore = o.optLong("bestQuizScore", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeLearningProgress(items: List<LearningProgress>): String {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(JSONObject().apply {
                put("lessonId", p.lessonId)
                put("completed", p.completed)
                put("practiceCount", p.practiceCount)
                put("bestQuizScore", p.bestQuizScore)
            })
        }
        return arr.toString()
    }
}
