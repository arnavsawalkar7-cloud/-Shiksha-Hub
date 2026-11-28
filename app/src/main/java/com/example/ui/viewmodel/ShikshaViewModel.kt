package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GameDifficulty
import com.example.data.model.GameScore
import com.example.data.model.GameType
import com.example.data.model.LeaderboardEntry
import com.example.data.model.StudyMode
import com.example.data.model.StudyNote
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.SubjectGoal
import com.example.data.model.TaskPriority
import com.example.data.model.TaskScope
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.ShikshaRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimerUiState(
    val mode: StudyMode = StudyMode.POMODORO,
    val subject: String = "Mathematics",
    val studyDurationMinutes: Int = 25,
    val breakDurationMinutes: Int = 5,
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedPomodorosToday: Int = 0,
    val lastCompletedMessage: String? = null
)

class ShikshaViewModel(
    private val repository: ShikshaRepository,
    val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId)
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Failed to initialize profile"
                }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("ShikshaVM:$tag", "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiStateFlow("profile")

    val notesState: StateFlow<UiState<List<StudyNote>>> =
        repository.observeNotes(currentUserId).toUiStateFlow("notes")

    val tasksState: StateFlow<UiState<List<StudyTask>>> =
        repository.observeTasks(currentUserId).toUiStateFlow("tasks")

    val sessionsState: StateFlow<UiState<List<StudySession>>> =
        repository.observeStudySessions(currentUserId).toUiStateFlow("studySessions")

    val subjectGoalsState: StateFlow<UiState<List<SubjectGoal>>> =
        repository.observeSubjectGoals(currentUserId).toUiStateFlow("subjectGoals")

    val gameScoresState: StateFlow<UiState<List<GameScore>>> =
        repository.observeGameScores(currentUserId).toUiStateFlow("gameScores")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard(currentUserId).toUiStateFlow("leaderboard")

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearTimerCompletedMessage() {
        _timerState.update { it.copy(lastCompletedMessage = null) }
    }

    fun updateProfile(
        displayName: String,
        studentClass: String,
        schoolName: String,
        dailyGoalMinutes: Long,
        photoUri: String? = null
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, studentClass, schoolName, dailyGoalMinutes, photoUri)
                .onSuccess { _actionMessage.value = "Student profile saved!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not save profile" }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkModeEnabled(enabled)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update theme" }
        }
    }

    fun toggleReminders(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRemindersEnabled(enabled)
                .onSuccess {
                    _actionMessage.value = if (enabled) "Study reminders enabled" else "Study reminders paused"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update reminders" }
        }
    }

    // --- Study Timer Controls ---
    fun selectTimerMode(mode: StudyMode) {
        timerJob?.cancel()
        _timerState.update { cur ->
            val mins = when (mode) {
                StudyMode.POMODORO -> 25
                StudyMode.BREAK -> cur.breakDurationMinutes
                StudyMode.CUSTOM -> cur.studyDurationMinutes
            }
            cur.copy(
                mode = mode,
                isRunning = false,
                totalSeconds = mins * 60,
                remainingSeconds = mins * 60
            )
        }
    }

    fun selectTimerSubject(subject: String) {
        _timerState.update { it.copy(subject = subject) }
    }

    fun setCustomDurations(studyMinutes: Int, breakMinutes: Int) {
        timerJob?.cancel()
        val safeStudy = studyMinutes.coerceIn(5, 180)
        val safeBreak = breakMinutes.coerceIn(1, 45)
        _timerState.update { cur ->
            val activeMins = if (cur.mode == StudyMode.BREAK) safeBreak else safeStudy
            cur.copy(
                mode = if (cur.mode == StudyMode.POMODORO && safeStudy != 25) StudyMode.CUSTOM else cur.mode,
                studyDurationMinutes = safeStudy,
                breakDurationMinutes = safeBreak,
                isRunning = false,
                totalSeconds = activeMins * 60,
                remainingSeconds = activeMins * 60
            )
        }
    }

    fun startOrPauseTimer() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            _timerState.update { it.copy(isRunning = true, lastCompletedMessage = null) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.isRunning && _timerState.value.remainingSeconds > 0) {
                    delay(1000L)
                    _timerState.update { st ->
                        if (!st.isRunning) st else st.copy(remainingSeconds = (st.remainingSeconds - 1).coerceAtLeast(0))
                    }
                }
                if (_timerState.value.remainingSeconds == 0 && _timerState.value.isRunning) {
                    onTimerFinished()
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.update { cur ->
            val mins = when (cur.mode) {
                StudyMode.POMODORO -> 25
                StudyMode.BREAK -> cur.breakDurationMinutes
                StudyMode.CUSTOM -> cur.studyDurationMinutes
            }
            cur.copy(
                isRunning = false,
                totalSeconds = mins * 60,
                remainingSeconds = mins * 60
            )
        }
    }

    fun completeSessionEarly() {
        val st = _timerState.value
        val elapsedMinutes = ((st.totalSeconds - st.remainingSeconds) / 60).coerceAtLeast(1)
        timerJob?.cancel()
        viewModelScope.launch {
            repository.logStudySession(st.subject, elapsedMinutes.toLong(), st.mode)
                .onSuccess {
                    val resetMins = when (st.mode) {
                        StudyMode.POMODORO -> 25
                        StudyMode.BREAK -> st.breakDurationMinutes
                        StudyMode.CUSTOM -> st.studyDurationMinutes
                    }
                    _timerState.update {
                        it.copy(
                            isRunning = false,
                            totalSeconds = resetMins * 60,
                            remainingSeconds = resetMins * 60,
                            completedPomodorosToday = if (st.mode != StudyMode.BREAK) it.completedPomodorosToday + 1 else it.completedPomodorosToday,
                            lastCompletedMessage = "Logged $elapsedMinutes min of ${st.subject}! +${elapsedMinutes * 2} XP"
                        )
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to log study session" }
        }
    }

    private fun onTimerFinished() {
        val st = _timerState.value
        val loggedMinutes = (st.totalSeconds / 60).coerceAtLeast(1).toLong()
        viewModelScope.launch {
            repository.logStudySession(st.subject, loggedMinutes, st.mode)
                .onSuccess {
                    val nextMode = if (st.mode == StudyMode.BREAK) StudyMode.POMODORO else StudyMode.BREAK
                    val nextMins = if (nextMode == StudyMode.BREAK) st.breakDurationMinutes else 25
                    _timerState.update {
                        it.copy(
                            mode = nextMode,
                            isRunning = false,
                            totalSeconds = nextMins * 60,
                            remainingSeconds = nextMins * 60,
                            completedPomodorosToday = if (st.mode != StudyMode.BREAK) it.completedPomodorosToday + 1 else it.completedPomodorosToday,
                            lastCompletedMessage = if (st.mode == StudyMode.BREAK) {
                                "Break complete! Ready to focus again."
                            } else {
                                "Great focus! $loggedMinutes min of ${st.subject} logged (+${loggedMinutes * 2} XP). Time for a ${st.breakDurationMinutes}m break!"
                            }
                        )
                    }
                }
                .onFailure {
                    _timerState.update { s -> s.copy(isRunning = false) }
                    _actionMessage.value = it.localizedMessage ?: "Failed to record session"
                }
        }
    }

    // --- Smart Notes ---
    suspend fun saveNoteAndReturnId(
        noteId: String?,
        title: String,
        content: String,
        subject: String,
        pinned: Boolean,
        colorIndex: Long
    ): Result<String> = repository.saveNote(noteId, title, content, subject, pinned, colorIndex)

    fun toggleNotePinned(note: StudyNote) {
        viewModelScope.launch {
            repository.toggleNotePinned(note)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not pin note" }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
                .onSuccess { _actionMessage.value = "Note deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete note" }
        }
    }

    // --- Task Manager ---
    fun saveTask(
        taskId: String?,
        title: String,
        subject: String,
        priority: TaskPriority,
        scope: TaskScope,
        dueDateMillis: Long,
        completed: Boolean = false
    ) {
        viewModelScope.launch {
            repository.saveTask(taskId, title, subject, priority, scope, dueDateMillis, completed)
                .onSuccess { _actionMessage.value = if (taskId == null) "Task added" else "Task updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not save task" }
        }
    }

    fun toggleTaskCompleted(task: StudyTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update task" }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onSuccess { _actionMessage.value = "Task removed" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not remove task" }
        }
    }

    // --- Daily & Subject Goals ---
    fun upsertSubjectGoal(goalId: String?, subject: String, targetMinutes: Long, completedMinutes: Long = 0L) {
        viewModelScope.launch {
            repository.upsertSubjectGoal(goalId, subject, targetMinutes, completedMinutes)
                .onSuccess { _actionMessage.value = "Goal saved for $subject" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not save goal" }
        }
    }

    fun deleteSubjectGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteSubjectGoal(goalId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete goal" }
        }
    }

    // --- Educational Game Zone ---
    fun recordGameResult(
        gameType: GameType,
        difficulty: GameDifficulty,
        score: Long,
        xpEarned: Long,
        correctCount: Long,
        totalQuestions: Long,
        onComplete: (List<String>) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordGameResult(gameType, difficulty, score, xpEarned, correctCount, totalQuestions)
                .onSuccess { unlocked -> onComplete(unlocked) }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not save game score" }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
