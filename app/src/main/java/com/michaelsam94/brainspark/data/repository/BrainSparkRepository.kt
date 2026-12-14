package com.michaelsam94.brainspark.data.repository

import android.content.Context
import com.michaelsam94.brainspark.R
import com.michaelsam94.brainspark.data.firestore.OperationType
import com.michaelsam94.brainspark.data.firestore.handleFirestoreError
import com.michaelsam94.brainspark.data.model.FocusSession
import com.michaelsam94.brainspark.data.model.GameType
import com.michaelsam94.brainspark.data.model.HabitCatalog
import com.michaelsam94.brainspark.data.model.HabitLog
import com.michaelsam94.brainspark.data.model.MetricType
import com.michaelsam94.brainspark.data.model.MicroHabit
import com.michaelsam94.brainspark.data.model.UserProfile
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

class BrainSparkRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user profile read." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.GET, path)
                }
        )
    }

    fun observeHabits(userId: String): Flow<List<MicroHabit>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user habits read." }
        val path = "users/$uid/habits"
        emitAll(
            db.collection("users").document(uid).collection("habits")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MicroHabit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observeHabitLogsForDates(userId: String, dateKeys: List<String>): Flow<List<HabitLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user habitLogs read." }
        val path = "users/$uid/habitLogs"
        val safeDates = dateKeys.distinct().take(10)
        if (safeDates.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(uid).collection("habitLogs")
                .whereIn("dateKey", safeDates)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HabitLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                }
        )
    }

    fun observeRecentSessions(userId: String): Flow<List<FocusSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user sessions read." }
        val path = "users/$uid/focusSessions"
        emitAll(
            db.collection("users").document(uid).collection("focusSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, uid, OperationType.LIST, path)
                }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        expectedUid: String,
        opType: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
        throw error
    }

    suspend fun ensureUserProfileAndDefaults(userId: String, displayName: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val safeName = displayName.trim().ifBlank { "Focus Explorer" }.take(80)

            if (!userSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyFocusGoalMinutes" to 5L,
                    "totalSessions" to 0L,
                    "bestMemoryScore" to 0L,
                    "bestReactionMs" to 0L,
                    "bestDualScore" to 0L,
                    "currentFocusStreak" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            }

            val habitsCollection = userRef.collection("habits")
            path = "users/$uid/habits"
            val existingHabits = habitsCollection.limit(1).get().await()
            if (existingHabits.isEmpty) {
                val starterPresets = HabitCatalog.presets.take(3)
                val batch = db.batch()
                starterPresets.forEachIndexed { index, preset ->
                    val docRef = habitsCollection.document()
                    val habitPayload = mapOf(
                        "userId" to uid,
                        "title" to preset.title,
                        "metricType" to preset.metricType.name,
                        "unit" to preset.unit,
                        "dailyTarget" to preset.dailyTarget.toLong(),
                        "stepAmount" to preset.stepAmount.toLong(),
                        "currentStreak" to 0L,
                        "sortOrder" to index.toLong(),
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, habitPayload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logHabitProgress(
        userId: String,
        habit: MicroHabit,
        dateKey: String,
        yesterdayKey: String,
        newProgress: Long
    ): Result<Unit> {
        var path = "users/$userId/habitLogs/${habit.id}_$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(habit.id.isNotBlank()) { "Habit ID must not be blank." }
            require(dateKey.length == 10) { "Invalid dateKey format." }

            val clampedProgress = newProgress.coerceIn(0L, 200000L)
            val target = habit.dailyTarget.coerceIn(1L, 100000L)
            val isCompleted = clampedProgress >= target

            val logId = "${habit.id}_$dateKey"
            val logRef = db.collection("users").document(uid).collection("habitLogs").document(logId)
            path = logRef.path
            val existingLog = logRef.get().await()

            if (!existingLog.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "habitId" to habit.id,
                    "dateKey" to dateKey,
                    "progressValue" to clampedProgress,
                    "targetValue" to target,
                    "completed" to isCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                logRef.set(payload).await()
            } else {
                logRef.update(
                    mapOf(
                        "progressValue" to clampedProgress,
                        "targetValue" to target,
                        "completed" to isCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (isCompleted && habit.lastCompletedDate != dateKey) {
                val habitRef = db.collection("users").document(uid).collection("habits").document(habit.id)
                path = habitRef.path
                val nextStreak = if (habit.lastCompletedDate == yesterdayKey) {
                    (habit.currentStreak + 1L).coerceAtMost(36500L)
                } else {
                    1L
                }
                habitRef.update(
                    mapOf(
                        "currentStreak" to nextStreak,
                        "lastCompletedDate" to dateKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createHabit(
        userId: String,
        title: String,
        metricType: MetricType,
        unit: String,
        dailyTarget: Long,
        stepAmount: Long,
        sortOrder: Long
    ): Result<Unit> {
        var path = "users/$userId/habits"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val cleanTitle = title.trim().take(40)
            val cleanUnit = unit.trim().take(16)
            require(cleanTitle.isNotEmpty()) { "Habit title is required." }
            require(cleanUnit.isNotEmpty()) { "Unit is required." }

            val docRef = db.collection("users").document(uid).collection("habits").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "metricType" to metricType.name,
                "unit" to cleanUnit,
                "dailyTarget" to dailyTarget.coerceIn(1L, 100000L),
                "stepAmount" to stepAmount.coerceIn(1L, 50000L),
                "currentStreak" to 0L,
                "sortOrder" to sortOrder.coerceIn(0L, 50L),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(
        userId: String,
        habitId: String,
        title: String,
        dailyTarget: Long,
        stepAmount: Long,
        active: Boolean
    ): Result<Unit> {
        var path = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            val cleanTitle = title.trim().take(40)
            require(cleanTitle.isNotEmpty()) { "Habit title is required." }

            val docRef = db.collection("users").document(uid).collection("habits").document(habitId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "dailyTarget" to dailyTarget.coerceIn(1L, 100000L),
                    "stepAmount" to stepAmount.coerceIn(1L, 50000L),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        var path = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(habitId.isNotBlank()) { "Habit ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("habits").document(habitId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordFocusSession(
        userId: String,
        gameType: GameType,
        score: Int,
        accuracyPercent: Int,
        durationSeconds: Int,
        avgReactionMs: Int,
        maxLevel: Int,
        dateKey: String,
        yesterdayKey: String
    ): Result<Unit> {
        var path = "users/$userId/focusSessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(dateKey.length == 10) { "Invalid dateKey." }

            val safeScore = score.coerceIn(0, 100000).toLong()
            val safeAcc = accuracyPercent.coerceIn(0, 100).toLong()
            val safeDuration = durationSeconds.coerceIn(1, 1800).toLong()
            val safeReaction = avgReactionMs.coerceIn(0, 10000).toLong()
            val safeLevel = maxLevel.coerceIn(0, 100).toLong()

            val sessionRef = db.collection("users").document(uid).collection("focusSessions").document()
            path = sessionRef.path
            val sessionPayload = mapOf(
                "userId" to uid,
                "gameType" to gameType.name,
                "score" to safeScore,
                "accuracyPercent" to safeAcc,
                "durationSeconds" to safeDuration,
                "avgReactionMs" to safeReaction,
                "maxLevel" to safeLevel,
                "dateKey" to dateKey,
                "createdAt" to FieldValue.serverTimestamp()
            )
            sessionRef.set(sessionPayload).await()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val profileSnap = userRef.get().await()
            val existingProfile = profileSnap.toObject(UserProfile::class.java)

            if (existingProfile != null) {
                val nextTotal = (existingProfile.totalSessions + 1L).coerceAtMost(1000000L)
                val nextStreak = when (existingProfile.lastFocusDate) {
                    dateKey -> maxOf(1L, existingProfile.currentFocusStreak)
                    yesterdayKey -> (existingProfile.currentFocusStreak + 1L).coerceAtMost(36500L)
                    else -> 1L
                }
                val updates = mutableMapOf<String, Any>(
                    "totalSessions" to nextTotal,
                    "currentFocusStreak" to nextStreak,
                    "lastFocusDate" to dateKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                when (gameType) {
                    GameType.MEMORY_GRID -> {
                        if (safeScore > existingProfile.bestMemoryScore) {
                            updates["bestMemoryScore"] = safeScore
                        }
                    }
                    GameType.REACTION_SPEED -> {
                        if (safeReaction > 0L && (existingProfile.bestReactionMs == 0L || safeReaction < existingProfile.bestReactionMs)) {
                            updates["bestReactionMs"] = safeReaction
                        }
                    }
                    GameType.DUAL_ATTENTION -> {
                        if (safeScore > existingProfile.bestDualScore) {
                            updates["bestDualScore"] = safeScore
                        }
                    }
                }
                userRef.update(updates).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDailyFocusGoal(userId: String, minutes: Int): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "dailyFocusGoalMinutes" to minutes.coerceIn(1, 60).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            for (collectionName in listOf("habits", "habitLogs", "focusSessions")) {
                val collection = userRef.collection(collectionName)
                while (true) {
                    val snapshot = collection.limit(400).get().await()
                    if (snapshot.isEmpty) break
                    val batch = db.batch()
                    snapshot.documents.forEach { document -> batch.delete(document.reference) }
                    batch.commit().await()
                }
            }
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
