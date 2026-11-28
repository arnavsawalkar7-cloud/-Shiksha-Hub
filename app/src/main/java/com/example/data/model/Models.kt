package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskScope(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly");

    companion object {
        fun fromRaw(raw: String): TaskScope =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class StudyMode(val label: String) {
    POMODORO("Pomodoro"),
    CUSTOM("Custom"),
    BREAK("Break");

    companion object {
        fun fromRaw(raw: String): StudyMode =
            entries.firstOrNull { it.name == raw } ?: POMODORO
    }
}

enum class GameType(val title: String, val subtitle: String) {
    MATH("Math Challenge", "Mental arithmetic, algebra & speed sums"),
    SCIENCE("Science Quiz", "Physics, chemistry, biology & space"),
    BRAIN("Brain Booster", "Memory grid, patterns & logic puzzles"),
    ENGLISH("English Word Master", "Vocabulary, spelling, matching & grammar"),
    GK("GK Challenge", "History, geography & world wonders");

    companion object {
        fun fromRaw(raw: String): GameType =
            entries.firstOrNull { it.name == raw } ?: MATH
    }
}

enum class GameDifficulty(val label: String, val xpMultiplier: Int, val secondsPerQuestion: Int) {
    EASY("Easy", 1, 25),
    MEDIUM("Medium", 2, 20),
    HARD("Hard", 3, 15);

    companion object {
        fun fromRaw(raw: String): GameDifficulty =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val studentClass: String = "",
    val schoolName: String = "",
    val photoUri: String? = null,
    val dailyGoalMinutes: Long = 120L,
    val totalStudyMinutes: Long = 0L,
    val completedTasksCount: Long = 0L,
    val xpPoints: Long = 0L,
    val streakDays: Long = 0L,
    val lastStudyDate: String = "",
    val unlockedBadges: List<String> = emptyList(),
    val darkModeEnabled: Boolean = false,
    val remindersEnabled: Boolean = true,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val studentClass: String = "",
    val xpPoints: Long = 0L,
    val level: Long = 1L,
    val gamesPlayed: Long = 0L,
    val streakDays: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val subject: String = "General",
    val pinned: Boolean = false,
    val colorIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val priority: String = TaskPriority.MEDIUM.name,
    val scope: String = TaskScope.DAILY.name,
    val dueDateMillis: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "General",
    val durationMinutes: Long = 25L,
    val mode: String = StudyMode.POMODORO.name,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "Mathematics",
    val targetMinutes: Long = 45L,
    val completedMinutes: Long = 0L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameScore(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = GameType.MATH.name,
    val difficulty: String = GameDifficulty.MEDIUM.name,
    val score: Long = 0L,
    val xpEarned: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val xpHint: String
)

object ShikshaCatalog {
    val subjects = listOf(
        "Mathematics",
        "Science",
        "English",
        "Social Studies",
        "Computer",
        "Hindi",
        "General"
    )

    val badges = listOf(
        BadgeInfo("first_focus", "First Focus", "Complete your first study timer session", "25+ min"),
        BadgeInfo("streak_starter", "Streak Starter", "Maintain a 3-day study streak", "3 Days"),
        BadgeInfo("note_architect", "Note Architect", "Create 3 or more smart study notes", "3 Notes"),
        BadgeInfo("task_crusher", "Task Crusher", "Complete 5 study tasks on schedule", "5 Tasks"),
        BadgeInfo("math_whiz", "Math Whiz", "Score 80%+ in Math Challenge", "80%+"),
        BadgeInfo("science_explorer", "Science Explorer", "Score 80%+ in Science Quiz", "80%+"),
        BadgeInfo("brainiac", "Brainiac", "Ace Brain Booster logic & memory", "80%+"),
        BadgeInfo("word_master", "Word Master", "Score 80%+ in English Word Master", "80%+"),
        BadgeInfo("gk_champion", "GK Champion", "Score 80%+ in General Knowledge", "80%+"),
        BadgeInfo("scholar_500", "Rising Scholar", "Earn 500 total XP points", "500 XP")
    )

    fun levelForXp(xp: Long): Int = ((xp / 150L).toInt() + 1).coerceIn(1, 100)

    fun xpProgressInLevel(xp: Long): Float = ((xp % 150L).toFloat() / 150f).coerceIn(0f, 1f)

    fun levelTitle(level: Int): String = when {
        level >= 15 -> "Grand Scholar"
        level >= 10 -> "Master Thinker"
        level >= 6 -> "Knowledge Explorer"
        level >= 3 -> "Dedicated Learner"
        else -> "Curious Starter"
    }
}
