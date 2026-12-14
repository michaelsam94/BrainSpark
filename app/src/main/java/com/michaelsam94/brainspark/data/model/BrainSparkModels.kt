package com.michaelsam94.brainspark.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MetricType(val label: String) {
    STEPS("Steps"),
    HYDRATION("Hydration"),
    FASTING("Fasting"),
    SUPPLEMENTS("Supplements"),
    FOCUS("Deep Focus"),
    CUSTOM("Micro-Habit");

    companion object {
        fun fromRaw(raw: String?): MetricType =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class GameType(
    val title: String,
    val subtitle: String,
    val skillTag: String
) {
    MEMORY_GRID(
        title = "Echo Grid",
        subtitle = "Recall expanding spatial sequences without distraction",
        skillTag = "Working Memory"
    ),
    REACTION_SPEED(
        title = "Spark Reflex",
        subtitle = "Tap amber sparks in milliseconds; resist decoy rings",
        skillTag = "Reaction Speed"
    ),
    DUAL_ATTENTION(
        title = "Dual Pulse",
        subtitle = "Classify word-color rules while catching edge beacons",
        skillTag = "Dual-Attention"
    );

    companion object {
        fun fromRaw(raw: String?): GameType =
            entries.firstOrNull { it.name == raw } ?: MEMORY_GRID
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val dailyFocusGoalMinutes: Long = 5L,
    val totalSessions: Long = 0L,
    val bestMemoryScore: Long = 0L,
    val bestReactionMs: Long = 0L,
    val bestDualScore: Long = 0L,
    val currentFocusStreak: Long = 0L,
    val lastFocusDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MicroHabit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val metricType: String = MetricType.CUSTOM.name,
    val unit: String = "",
    val dailyTarget: Long = 1L,
    val stepAmount: Long = 1L,
    val currentStreak: Long = 0L,
    val lastCompletedDate: String? = null,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dateKey: String = "",
    val progressValue: Long = 0L,
    val targetValue: Long = 1L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = GameType.MEMORY_GRID.name,
    val score: Long = 0L,
    val accuracyPercent: Long = 0L,
    val durationSeconds: Long = 180L,
    val avgReactionMs: Long = 0L,
    val maxLevel: Long = 1L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class HabitPreset(
    val title: String,
    val metricType: MetricType,
    val unit: String,
    val dailyTarget: Int,
    val stepAmount: Int,
    val tagline: String
)

object HabitCatalog {
    val presets = listOf(
        HabitPreset(
            title = "Hydration",
            metricType = MetricType.HYDRATION,
            unit = "ml",
            dailyTarget = 2000,
            stepAmount = 250,
            tagline = "250 ml per quick tap"
        ),
        HabitPreset(
            title = "Daily Steps",
            metricType = MetricType.STEPS,
            unit = "steps",
            dailyTarget = 8000,
            stepAmount = 1000,
            tagline = "1,000 steps per increment"
        ),
        HabitPreset(
            title = "Supplements",
            metricType = MetricType.SUPPLEMENTS,
            unit = "dose",
            dailyTarget = 2,
            stepAmount = 1,
            tagline = "Morning & evening stack"
        ),
        HabitPreset(
            title = "Fasting Window",
            metricType = MetricType.FASTING,
            unit = "hrs",
            dailyTarget = 16,
            stepAmount = 2,
            tagline = "16:8 longevity protocol"
        ),
        HabitPreset(
            title = "Morning Sunlight",
            metricType = MetricType.FOCUS,
            unit = "min",
            dailyTarget = 15,
            stepAmount = 5,
            tagline = "Circadian anchor"
        )
    )
}
