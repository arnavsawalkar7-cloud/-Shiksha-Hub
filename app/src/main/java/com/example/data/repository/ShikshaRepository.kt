package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.GameDifficulty
import com.example.data.model.GameScore
import com.example.data.model.GameType
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ShikshaCatalog
import com.example.data.model.StudyMode
import com.example.data.model.StudyNote
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.SubjectGoal
import com.example.data.model.TaskPriority
import com.example.data.model.TaskScope
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ShikshaRepository(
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

    private fun <T> Flow<T>.guardStream(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .guardStream(userId, OperationType.GET, path)
        )
    }

    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<StudyNote> { it.pinned }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .guardStream(userId, OperationType.LIST, path)
        )
    }

    fun observeTasks(userId: String): Flow<List<StudyTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StudyTask> { it.completed }
                                .thenBy { it.dueDateMillis }
                        )
                }
                .guardStream(userId, OperationType.LIST, path)
        )
    }

    fun observeStudySessions(userId: String): Flow<List<StudySession>> = flow {
        val path = "users/$userId/studySessions"
        emitAll(
            db.collection("users").document(userId).collection("studySessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardStream(userId, OperationType.LIST, path)
        )
    }

    fun observeSubjectGoals(userId: String): Flow<List<SubjectGoal>> = flow {
        val path = "users/$userId/subjectGoals"
        emitAll(
            db.collection("users").document(userId).collection("subjectGoals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SubjectGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.subject }
                }
                .guardStream(userId, OperationType.LIST, path)
        )
    }

    fun observeGameScores(userId: String): Flow<List<GameScore>> = flow {
        val path = "users/$userId/gameScores"
        emitAll(
            db.collection("users").document(userId).collection("gameScores")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameScore::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .guardStream(userId, OperationType.LIST, path)
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xpPoints }
                }
                .guardStream(userId, OperationType.LIST, path)
        )
    }

    suspend fun ensureProfileExists(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val user = auth.currentUser
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Student Scholar")
                    .trim()
                    .take(60)
                val safeEmail = (user?.email ?: "").trim().take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "studentClass" to "Grade 10",
                    "schoolName" to "SHIKSHA HUB Academy",
                    "dailyGoalMinutes" to 120L,
                    "totalStudyMinutes" to 0L,
                    "completedTasksCount" to 0L,
                    "xpPoints" to 0L,
                    "streakDays" to 0L,
                    "lastStudyDate" to "",
                    "unlockedBadges" to emptyList<String>(),
                    "darkModeEnabled" to false,
                    "remindersEnabled" to true,
                    "profileCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
                syncLeaderboard(uid, safeName, "Grade 10", 0L, 0L, 0L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        studentClass: String,
        schoolName: String,
        dailyGoalMinutes: Long,
        photoUri: String? = null,
        markCompleted: Boolean = true
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "users/$uidPreview"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Student Scholar" }.take(60)
            val cleanClass = studentClass.trim().take(40)
            val cleanSchool = schoolName.trim().take(80)
            val cleanGoal = dailyGoalMinutes.coerceIn(10L, 720L)

            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "studentClass" to cleanClass,
                "schoolName" to cleanSchool,
                "dailyGoalMinutes" to cleanGoal,
                "profileCompleted" to markCompleted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUri.isNullOrBlank()) {
                updates["photoUri"] = photoUri.take(500)
            }

            val userRef = db.collection("users").document(uid)
            userRef.update(updates).await()

            val snap = userRef.get().await()
            val xp = (snap.getLong("xpPoints") ?: 0L).coerceAtLeast(0L)
            val streak = (snap.getLong("streakDays") ?: 0L).coerceAtLeast(0L)
            syncLeaderboard(uid, cleanName, cleanClass, xp, null, streak)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setDarkModeEnabled(enabled: Boolean): Result<Unit> {
        val docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "darkModeEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setRemindersEnabled(enabled: Boolean): Result<Unit> {
        val docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "remindersEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveNote(
        noteId: String?,
        title: String,
        content: String,
        subject: String,
        pinned: Boolean,
        colorIndex: Long
    ): Result<String> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Untitled Note" }.take(120)
            val cleanContent = content.take(10000)
            val cleanSubject = subject.trim().ifBlank { "General" }.take(40)
            val cleanColor = colorIndex.coerceIn(0L, 5L)

            val notesCol = db.collection("users").document(uid).collection("notes")
            val targetId = if (noteId.isNullOrBlank()) {
                val newRef = notesCol.document()
                docPath = newRef.path
                newRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "subject" to cleanSubject,
                        "pinned" to pinned,
                        "colorIndex" to cleanColor,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                newRef.id
            } else {
                val docRef = notesCol.document(noteId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "subject" to cleanSubject,
                        "pinned" to pinned,
                        "colorIndex" to cleanColor,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                noteId
            }

            // Unlock Note Architect badge if >= 3 notes
            val count = notesCol.get().await().size()
            if (count >= 3) {
                awardBadgesIfMissing(uid, listOf("note_architect"))
            }
            Result.success(targetId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleNotePinned(note: StudyNote): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/${note.id}"
        return try {
            val uid = requireUserId()
            require(note.id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("notes").document(note.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to !note.pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTask(
        taskId: String?,
        title: String,
        subject: String,
        priority: TaskPriority,
        scope: TaskScope,
        dueDateMillis: Long,
        completed: Boolean = false
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Study Task" }.take(120)
            val cleanSubject = subject.trim().ifBlank { "General" }.take(40)
            val safeDue = dueDateMillis.coerceAtLeast(0L)
            val tasksCol = db.collection("users").document(uid).collection("tasks")

            if (taskId.isNullOrBlank()) {
                val newRef = tasksCol.document()
                docPath = newRef.path
                newRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "subject" to cleanSubject,
                        "priority" to priority.name,
                        "scope" to scope.name,
                        "dueDateMillis" to safeDue,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = tasksCol.document(taskId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "subject" to cleanSubject,
                        "priority" to priority.name,
                        "scope" to scope.name,
                        "dueDateMillis" to safeDue,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(task: StudyTask): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank())
            val newCompleted = !task.completed
            val docRef = db.collection("users").document(uid).collection("tasks").document(task.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to newCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val curCompleted = (userSnap.getLong("completedTasksCount") ?: 0L).coerceAtLeast(0L)
            val curXp = (userSnap.getLong("xpPoints") ?: 0L).coerceAtLeast(0L)
            val deltaCount = if (newCompleted) 1L else -1L
            val nextCompleted = (curCompleted + deltaCount).coerceAtLeast(0L)
            val nextXp = if (newCompleted) curXp + 15L else curXp

            val badges = (userSnap.get("unlockedBadges") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() ?: mutableSetOf()
            if (nextCompleted >= 5L) badges.add("task_crusher")
            if (nextXp >= 500L) badges.add("scholar_500")

            userRef.update(
                mapOf(
                    "completedTasksCount" to nextCompleted,
                    "xpPoints" to nextXp,
                    "unlockedBadges" to badges.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val name = userSnap.getString("displayName") ?: "Student Scholar"
            val sClass = userSnap.getString("studentClass") ?: ""
            val streak = (userSnap.getLong("streakDays") ?: 0L).coerceAtLeast(0L)
            syncLeaderboard(uid, name, sClass, nextXp, null, streak)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logStudySession(
        subject: String,
        durationMinutes: Long,
        mode: StudyMode
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/studySessions"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().ifBlank { "General" }.take(40)
            val cleanDuration = durationMinutes.coerceIn(1L, 300L)
            val todayKey = todayDateKey()

            val sessRef = db.collection("users").document(uid).collection("studySessions").document()
            docPath = sessRef.path
            sessRef.set(
                mapOf(
                    "userId" to uid,
                    "subject" to cleanSubject,
                    "durationMinutes" to cleanDuration,
                    "mode" to mode.name,
                    "dateKey" to todayKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (mode != StudyMode.BREAK) {
                val userRef = db.collection("users").document(uid)
                val snap = userRef.get().await()
                val curMinutes = (snap.getLong("totalStudyMinutes") ?: 0L).coerceAtLeast(0L)
                val curXp = (snap.getLong("xpPoints") ?: 0L).coerceAtLeast(0L)
                val curStreak = (snap.getLong("streakDays") ?: 0L).coerceAtLeast(0L)
                val lastDate = snap.getString("lastStudyDate") ?: ""

                val newStreak = computeUpdatedStreak(lastDate, todayKey, curStreak)
                val gainedXp = cleanDuration * 2L
                val nextXp = curXp + gainedXp

                val badges = (snap.get("unlockedBadges") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() ?: mutableSetOf()
                badges.add("first_focus")
                if (newStreak >= 3L) badges.add("streak_starter")
                if (nextXp >= 500L) badges.add("scholar_500")

                userRef.update(
                    mapOf(
                        "totalStudyMinutes" to (curMinutes + cleanDuration).coerceAtMost(1000000L),
                        "xpPoints" to nextXp,
                        "streakDays" to newStreak,
                        "lastStudyDate" to todayKey,
                        "unlockedBadges" to badges.take(30),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Update matching subject goal for today if present
                val goalsSnap = db.collection("users").document(uid).collection("subjectGoals").get().await()
                val matchingGoal = goalsSnap.documents.firstOrNull {
                    it.getString("subject").equals(cleanSubject, ignoreCase = true) &&
                        it.getString("dateKey") == todayKey
                }
                if (matchingGoal != null) {
                    val prevMin = (matchingGoal.getLong("completedMinutes") ?: 0L).coerceAtLeast(0L)
                    matchingGoal.reference.update(
                        mapOf(
                            "completedMinutes" to (prevMin + cleanDuration).coerceAtMost(1440L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                val name = snap.getString("displayName") ?: "Student Scholar"
                val sClass = snap.getString("studentClass") ?: ""
                syncLeaderboard(uid, name, sClass, nextXp, null, newStreak)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSubjectGoal(
        goalId: String?,
        subject: String,
        targetMinutes: Long,
        completedMinutes: Long = 0L
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/subjectGoals"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().ifBlank { "Mathematics" }.take(40)
            val cleanTarget = targetMinutes.coerceIn(5L, 600L)
            val cleanCompleted = completedMinutes.coerceIn(0L, 1440L)
            val todayKey = todayDateKey()
            val col = db.collection("users").document(uid).collection("subjectGoals")

            if (goalId.isNullOrBlank()) {
                val ref = col.document()
                docPath = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to cleanSubject,
                        "targetMinutes" to cleanTarget,
                        "completedMinutes" to cleanCompleted,
                        "dateKey" to todayKey,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = col.document(goalId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "subject" to cleanSubject,
                        "targetMinutes" to cleanTarget,
                        "completedMinutes" to cleanCompleted,
                        "dateKey" to todayKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSubjectGoal(goalId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/subjectGoals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("subjectGoals").document(goalId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordGameResult(
        gameType: GameType,
        difficulty: GameDifficulty,
        score: Long,
        xpEarned: Long,
        correctCount: Long,
        totalQuestions: Long
    ): Result<List<String>> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        var docPath = "users/$uidPreview/gameScores"
        return try {
            val uid = requireUserId()
            val safeTotal = totalQuestions.coerceIn(1L, 100L)
            val safeCorrect = correctCount.coerceIn(0L, safeTotal)
            val safeScore = score.coerceIn(0L, 10000L)
            val safeXp = xpEarned.coerceIn(0L, 1000L)

            val scoreRef = db.collection("users").document(uid).collection("gameScores").document()
            docPath = scoreRef.path
            scoreRef.set(
                mapOf(
                    "userId" to uid,
                    "gameType" to gameType.name,
                    "difficulty" to difficulty.name,
                    "score" to safeScore,
                    "xpEarned" to safeXp,
                    "correctCount" to safeCorrect,
                    "totalQuestions" to safeTotal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val curXp = (snap.getLong("xpPoints") ?: 0L).coerceAtLeast(0L)
            val nextXp = curXp + safeXp
            val oldBadges = (snap.get("unlockedBadges") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
            val newBadges = oldBadges.toMutableSet()

            val accuracy = (safeCorrect * 100L) / safeTotal
            if (accuracy >= 80L) {
                when (gameType) {
                    GameType.MATH -> newBadges.add("math_whiz")
                    GameType.SCIENCE -> newBadges.add("science_explorer")
                    GameType.BRAIN -> newBadges.add("brainiac")
                    GameType.ENGLISH -> newBadges.add("word_master")
                    GameType.GK -> newBadges.add("gk_champion")
                }
            }
            if (nextXp >= 500L) newBadges.add("scholar_500")

            userRef.update(
                mapOf(
                    "xpPoints" to nextXp,
                    "unlockedBadges" to newBadges.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val name = snap.getString("displayName") ?: "Student Scholar"
            val sClass = snap.getString("studentClass") ?: ""
            val streak = (snap.getLong("streakDays") ?: 0L).coerceAtLeast(0L)
            val totalGames = db.collection("users").document(uid).collection("gameScores").get().await().size().toLong()
            syncLeaderboard(uid, name, sClass, nextXp, totalGames, streak)

            val newlyUnlocked = (newBadges - oldBadges).toList()
            Result.success(newlyUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun awardBadgesIfMissing(uid: String, candidateBadges: List<String>) {
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        val current = (snap.get("unlockedBadges") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() ?: mutableSetOf()
        val before = current.size
        current.addAll(candidateBadges)
        if (current.size > before) {
            userRef.update(
                mapOf(
                    "unlockedBadges" to current.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun syncLeaderboard(
        uid: String,
        displayName: String,
        studentClass: String,
        xpPoints: Long,
        gamesPlayedOverride: Long?,
        streakDays: Long
    ) {
        val ref = db.collection("leaderboard").document(uid)
        val snap = ref.get().await()
        val level = ShikshaCatalog.levelForXp(xpPoints).toLong()
        val safeName = displayName.trim().ifBlank { "Scholar" }.take(60)
        val safeClass = studentClass.trim().take(40)
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "studentClass" to safeClass,
                    "xpPoints" to xpPoints,
                    "level" to level,
                    "gamesPlayed" to (gamesPlayedOverride ?: 0L),
                    "streakDays" to streakDays,
                    "publicVisible" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val games = gamesPlayedOverride ?: (snap.getLong("gamesPlayed") ?: 0L).coerceAtLeast(0L)
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "studentClass" to safeClass,
                    "xpPoints" to xpPoints,
                    "level" to level,
                    "gamesPlayed" to games,
                    "streakDays" to streakDays,
                    "publicVisible" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    companion object {
        fun todayDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun dateKeyDaysAgo(daysAgo: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }

        fun computeUpdatedStreak(lastDateKey: String, todayKey: String, currentStreak: Long): Long {
            if (lastDateKey == todayKey) return currentStreak.coerceAtLeast(1L)
            val yesterdayKey = dateKeyDaysAgo(1)
            return if (lastDateKey == yesterdayKey) (currentStreak + 1L).coerceAtMost(10000L) else 1L
        }
    }
}
