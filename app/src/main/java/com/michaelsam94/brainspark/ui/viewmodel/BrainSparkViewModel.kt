package com.michaelsam94.brainspark.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michaelsam94.brainspark.data.model.FocusSession
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.data.model.HabitLog
import com.michaelsam94.brainspark.data.model.MetricType
import com.michaelsam94.brainspark.data.model.MicroHabit
import com.michaelsam94.brainspark.data.model.UserProfile
import com.michaelsam94.brainspark.data.repository.BrainSparkRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DashboardData(
    val profile: UserProfile?,
    val habits: List<MicroHabit>,
    val logsByHabitAndDate: Map<Pair<String, String>, HabitLog>,
    val recentSessions: List<FocusSession>,
    val last7Days: List<String>,
    val todayKey: String,
    val yesterdayKey: String
) {
    val activeHabits: List<MicroHabit>
        get() = habits.filter { it.active }

    val todayFocusSeconds: Int
        get() = recentSessions.filter { it.dateKey == todayKey }.sumOf { it.durationSeconds.toInt() }

    val todayCompletedHabitsCount: Int
        get() = activeHabits.count { habit ->
            logsByHabitAndDate[habit.id to todayKey]?.completed == true
        }
}

class BrainSparkViewModel(
    private val repository: BrainSparkRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val last7Days: List<String> = buildList {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        repeat(7) {
            add(dateFormatter.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    val todayKey: String = last7Days.last()
    val yesterdayKey: String = last7Days[last7Days.lastIndex - 1]

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val uiState: StateFlow<UiState<DashboardData>> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeHabits(currentUserId),
        repository.observeHabitLogsForDates(currentUserId, last7Days),
        repository.observeRecentSessions(currentUserId)
    ) { profile, habits, logs, sessions ->
        val logMap = logs.associateBy { it.habitId to it.dateKey }
        DashboardData(
            profile = profile,
            habits = habits,
            logsByHabitAndDate = logMap,
            recentSessions = sessions,
            last7Days = last7Days,
            todayKey = todayKey,
            yesterdayKey = yesterdayKey
        )
    }
        .map<DashboardData, UiState<DashboardData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing BrainSpark state", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Unable to sync your BrainSpark data."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndDefaults(currentUserId, displayName)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to initialize profile."
                }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun incrementHabit(habit: MicroHabit, currentProgress: Long, delta: Long) {
        viewModelScope.launch {
            val next = (currentProgress + delta).coerceAtLeast(0L)
            repository.logHabitProgress(
                userId = currentUserId,
                habit = habit,
                dateKey = todayKey,
                yesterdayKey = yesterdayKey,
                newProgress = next
            ).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not log habit progress."
            }
        }
    }

    fun addHabit(
        title: String,
        metricType: MetricType,
        unit: String,
        dailyTarget: Long,
        stepAmount: Long,
        sortOrder: Long
    ) {
        viewModelScope.launch {
            repository.createHabit(
                userId = currentUserId,
                title = title,
                metricType = metricType,
                unit = unit,
                dailyTarget = dailyTarget,
                stepAmount = stepAmount,
                sortOrder = sortOrder
            ).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not add micro-habit."
            }
        }
    }

    fun updateHabit(
        habitId: String,
        title: String,
        dailyTarget: Long,
        stepAmount: Long,
        active: Boolean
    ) {
        viewModelScope.launch {
            repository.updateHabit(
                userId = currentUserId,
                habitId = habitId,
                title = title,
                dailyTarget = dailyTarget,
                stepAmount = stepAmount,
                active = active
            ).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update micro-habit."
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habitId)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not delete micro-habit."
                }
        }
    }

    fun saveFocusSession(
        gameType: GameType,
        score: Int,
        accuracyPercent: Int,
        durationSeconds: Int,
        avgReactionMs: Int,
        maxLevel: Int
    ) {
        viewModelScope.launch {
            repository.recordFocusSession(
                userId = currentUserId,
                gameType = gameType,
                score = score,
                accuracyPercent = accuracyPercent,
                durationSeconds = durationSeconds,
                avgReactionMs = avgReactionMs,
                maxLevel = maxLevel,
                dateKey = todayKey,
                yesterdayKey = yesterdayKey
            ).onSuccess {
                _actionMessage.value = "${gameType.title} saved • +${(durationSeconds / 60).coerceAtLeast(1)}m focus logged"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save workout score."
            }
        }
    }

    fun updateFocusGoal(minutes: Int) {
        viewModelScope.launch {
            repository.updateDailyFocusGoal(currentUserId, minutes)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not update daily goal."
                }
        }
    }

    fun showMessage(message: String) {
        _actionMessage.value = message
    }

    suspend fun deleteAllUserData(): Result<Unit> = repository.deleteAllUserData(currentUserId)

    private companion object {
        const val TAG = "BrainSparkVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
