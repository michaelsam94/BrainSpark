package com.michaelsam94.brainspark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.michaelsam94.brainspark.data.model.FocusSession
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.data.model.HabitLog
import com.michaelsam94.brainspark.data.model.MetricType
import com.michaelsam94.brainspark.data.model.MicroHabit
import com.michaelsam94.brainspark.data.model.UserProfile
import com.michaelsam94.brainspark.ui.screens.FocusArenaScreen
import com.michaelsam94.brainspark.ui.screens.FocusGamePlayScreen
import com.michaelsam94.brainspark.ui.screens.InsightsScreen
import com.michaelsam94.brainspark.ui.screens.TodayDashboardScreen
import com.michaelsam94.brainspark.ui.theme.BrainSparkTheme
import com.michaelsam94.brainspark.ui.viewmodel.DashboardData

/** Debug-only host used to capture Play screenshots of the real screens. Not in release builds. */
class ScreenshotActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val screen = intent.getStringExtra("screen") ?: "today"
        val data = demoData()
        setContent {
            BrainSparkTheme(darkTheme = true) {
                when (screen) {
                    "focus" -> FocusArenaScreen(data, onLaunchGame = { _, _ -> })
                    "game" -> FocusGamePlayScreen(
                        gameType = GameType.MEMORY_GRID,
                        durationSeconds = 180,
                        onCompleteWorkout = { _, _, _, _, _ -> },
                        onExit = {}
                    )
                    "insights" -> InsightsScreen(
                        data = data,
                        onUpdateFocusGoal = {},
                        onSignOut = {},
                        onDeleteAccount = {}
                    )
                    else -> TodayDashboardScreen(
                        data = data,
                        onIncrementHabit = { _, _, _ -> },
                        onAddHabit = { _, _, _, _, _, _ -> },
                        onUpdateHabit = { _, _, _, _, _ -> },
                        onDeleteHabit = {},
                        onQuickStartFocus = {}
                    )
                }
            }
        }
    }
}

private fun demoData(): DashboardData {
    val days = listOf(
        "2026-12-08",
        "2026-12-09",
        "2026-12-10",
        "2026-12-11",
        "2026-12-12",
        "2026-12-13",
        "2026-12-14"
    )
    val habits = listOf(
        habit("hydration", "Hydration", MetricType.HYDRATION, "ml", 2000, 250, 6, 0),
        habit("steps", "Daily Steps", MetricType.STEPS, "steps", 8000, 1000, 4, 1),
        habit("sunlight", "Morning Sunlight", MetricType.FOCUS, "min", 15, 5, 6, 2)
    )
    val logs = mapOf(
        ("hydration" to days.last()) to log("hydration", days.last(), 1500, 2000, false),
        ("steps" to days.last()) to log("steps", days.last(), 5000, 8000, false),
        ("sunlight" to days.last()) to log("sunlight", days.last(), 15, 15, true)
    )
    val sessions = listOf(
        session(GameType.MEMORY_GRID, days[6], 180, 840),
        session(GameType.REACTION_SPEED, days[5], 180, 12),
        session(GameType.DUAL_ATTENTION, days[4], 120, 70),
        session(GameType.MEMORY_GRID, days[3], 180, 760),
        session(GameType.DUAL_ATTENTION, days[1], 180, 64)
    )
    return DashboardData(
        profile = UserProfile(
            id = "demo",
            userId = "demo",
            displayName = "Maya Adel",
            dailyFocusGoalMinutes = 8,
            totalSessions = 24,
            bestMemoryScore = 860,
            bestReactionMs = 240,
            bestDualScore = 91,
            currentFocusStreak = 6,
            lastFocusDate = days.last()
        ),
        habits = habits,
        logsByHabitAndDate = logs,
        recentSessions = sessions,
        last7Days = days,
        todayKey = days.last(),
        yesterdayKey = days[5]
    )
}

private fun habit(
    id: String,
    title: String,
    type: MetricType,
    unit: String,
    target: Long,
    step: Long,
    streak: Long,
    order: Long
) = MicroHabit(
    id = id,
    userId = "demo",
    title = title,
    metricType = type.name,
    unit = unit,
    dailyTarget = target,
    stepAmount = step,
    currentStreak = streak,
    sortOrder = order,
    active = true
)

private fun log(habitId: String, date: String, progress: Long, target: Long, completed: Boolean) = HabitLog(
    id = "$habitId-$date",
    userId = "demo",
    habitId = habitId,
    dateKey = date,
    progressValue = progress,
    targetValue = target,
    completed = completed
)

private fun session(type: GameType, date: String, seconds: Long, score: Long) = FocusSession(
    id = "${type.name}-$date",
    userId = "demo",
    gameType = type.name,
    score = score,
    accuracyPercent = 92,
    durationSeconds = seconds,
    avgReactionMs = 280,
    maxLevel = 4,
    dateKey = date
)
