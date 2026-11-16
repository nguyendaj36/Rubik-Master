package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class SavedCube(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val puzzleId: String = "cube_3x3",
    val dimension: Long = 3L,
    val stateString: String = "",
    val source: String = "manual",
    val solutionMoves: String = "",
    val solveMode: String = "fast",
    val metric: String = "HTM",
    val moveCount: Long = 0L,
    val isFavorite: Boolean = false,
    val isVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SolveRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val puzzleId: String = "cube_3x3",
    val dimension: Long = 3L,
    val scramble: String = "",
    val durationMs: Long = 0L,
    val inspectionUsedMs: Long = 0L,
    val mode: String = "timer",
    val difficulty: String = "free",
    val penalty: String = "none",
    val completed: Boolean = true,
    val isFavorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class LearningProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    val practiceCount: Long = 0L,
    val bestQuizScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val syncEnabled: Boolean = true,
    val inspectionSeconds: Long = 15L,
    val preferredMetric: String = "HTM",
    val targetTimeMs: Long = 20000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
