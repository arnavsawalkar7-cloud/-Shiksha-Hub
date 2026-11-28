package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameDifficulty
import com.example.data.model.GameScore
import com.example.data.model.GameType
import com.example.data.model.LeaderboardEntry
import com.example.data.model.ShikshaCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShikshaHeroGradient
import com.example.ui.theme.Coral500
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple600
import kotlinx.coroutines.delay

@Composable
fun GameZoneScreen(
    profile: UserProfile,
    gameScores: List<GameScore>,
    leaderboard: List<LeaderboardEntry>,
    onRecordResult: (
        gameType: GameType,
        difficulty: GameDifficulty,
        score: Long,
        xpEarned: Long,
        correctCount: Long,
        totalQuestions: Long,
        onComplete: (List<String>) -> Unit
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Play, 1 = Leaderboard, 2 = History
    var selectedDifficulty by remember { mutableStateOf(GameDifficulty.MEDIUM) }
    var activeSession by remember { mutableStateOf<ActiveGameSession?>(null) }

    val active = activeSession
    if (active != null) {
        GamePlayArena(
            session = active,
            onExit = { activeSession = null },
            onFinish = { score, xp, correct, total, onSaved ->
                onRecordResult(active.gameType, active.difficulty, score, xp, correct, total, onSaved)
            }
        )
        return
    }

    val level = ShikshaCatalog.levelForXp(profile.xpPoints)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Game Zone Banner
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_game_zone_banner_1795695122697),
                            contentDescription = "SHIKSHA GAME ZONE Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(175.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(175.dp)
                                .background(Color(0xAA0A1128))
                                .padding(18.dp)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.BottomStart)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Purple600
                                ) {
                                    Text(
                                        text = "SHIKSHA GAME ZONE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Play Smart. Level Up Your Brain!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Level $level ${ShikshaCatalog.levelTitle(level)} • ${profile.xpPoints} XP • ${profile.unlockedBadges.size}/${ShikshaCatalog.badges.size} Badges",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Gold300
                                )
                            }
                        }
                    }
                }
            }

            // Tabs: Games / Leaderboard / My Scores
            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Games") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Leaderboard") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Scores") })
                }
            }

            if (selectedTab == 0) {
                // Daily Learning Challenge Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ShikshaHeroGradient)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Gold300, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "DAILY CHALLENGE (+50 BONUS XP)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Gold300,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Today's General Knowledge Sprint",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    activeSession = ActiveGameSession(
                                        gameType = GameType.GK,
                                        difficulty = GameDifficulty.MEDIUM,
                                        isDailyChallenge = true,
                                        challenges = GameQuestionBank.generateSession(GameType.GK, GameDifficulty.MEDIUM, isDailyChallenge = true)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Gold500, contentColor = Color(0xFF0F172A)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("daily_challenge_play_btn")
                            ) {
                                Text("Play", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Difficulty Selector
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Difficulty:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        GameDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff,
                                onClick = { selectedDifficulty = diff },
                                label = { Text("${diff.label} (${diff.xpMultiplier}x XP)") }
                            )
                        }
                    }
                }

                // 5 Educational Games
                itemsIndexed(GameType.entries) { _, game ->
                    val (icon, tint) = when (game) {
                        GameType.MATH -> Icons.Rounded.Calculate to Purple600
                        GameType.SCIENCE -> Icons.Rounded.Science to Cyan500
                        GameType.BRAIN -> Icons.Rounded.Psychology to Gold500
                        GameType.ENGLISH -> Icons.Rounded.Spellcheck to Emerald500
                        GameType.GK -> Icons.Rounded.Public to Purple500
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeSession = ActiveGameSession(
                                    gameType = game,
                                    difficulty = selectedDifficulty,
                                    isDailyChallenge = false,
                                    challenges = GameQuestionBank.generateSession(game, selectedDifficulty)
                                )
                            }
                            .testTag("game_card_${game.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = game.title, tint = tint, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(game.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(game.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tint
                            ) {
                                Text(
                                    text = "Play",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // Leaderboard
                if (leaderboard.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Leaderboard,
                            title = "Leaderboard is warming up",
                            message = "Play an educational game or complete a study session to claim the #1 rank!"
                        )
                    }
                } else {
                    itemsIndexed(leaderboard) { index, entry ->
                        val isMe = entry.userId == profile.userId
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when (index) {
                                        0 -> Gold500
                                        1 -> Color(0xFF94A3B8)
                                        2 -> Color(0xFFB45309)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "#${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (index < 3) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${entry.studentClass.ifBlank { "Scholar" }} • Level ${entry.level} • ${entry.streakDays}d streak",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${entry.xpPoints} XP",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Purple600
                                )
                            }
                        }
                    }
                }
            } else {
                // Recent Game Scores
                if (gameScores.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "No game scores yet",
                            message = "Play any Game Zone challenge to track your accuracy and XP growth."
                        )
                    }
                } else {
                    itemsIndexed(gameScores.take(20)) { _, gs ->
                        val game = GameType.fromRaw(gs.gameType)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${game.title} (${gs.difficulty})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${gs.correctCount}/${gs.totalQuestions} correct • Score ${gs.score}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape = RoundedCornerShape(12.dp), color = Emerald500.copy(alpha = 0.14f)) {
                                    Text(
                                        text = "+${gs.xpEarned} XP",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Emerald500,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ActiveGameSession(
    val gameType: GameType,
    val difficulty: GameDifficulty,
    val isDailyChallenge: Boolean,
    val challenges: List<GameChallenge>
)

@Composable
private fun GamePlayArena(
    session: ActiveGameSession,
    onExit: () -> Unit,
    onFinish: (score: Long, xp: Long, correct: Long, total: Long, onSaved: (List<String>) -> Unit) -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var timeLeft by remember(index) { mutableIntStateOf(session.difficulty.secondsPerQuestion) }
    var answeredFeedback by remember(index) { mutableStateOf<Pair<Boolean, String>?>(null) }
    var finished by remember { mutableStateOf(false) }
    var newlyUnlockedBadges by remember { mutableStateOf<List<String>>(emptyList()) }
    var resultSaved by remember { mutableStateOf(false) }

    val total = session.challenges.size
    val current = session.challenges.getOrNull(index)

    // Countdown timer per question
    LaunchedEffect(index, answeredFeedback, finished) {
        if (finished || answeredFeedback != null) return@LaunchedEffect
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft--
        }
        if (answeredFeedback == null && !finished && current != null) {
            val expl = when (current) {
                is GameChallenge.MultipleChoice -> current.explanation
                is GameChallenge.MemoryGrid -> current.explanation
                is GameChallenge.WordMatch -> current.explanation
            }
            answeredFeedback = false to "Time's up! $expl"
        }
    }

    val earnedXp = remember(finished, correctCount, session) {
        val base = correctCount * 10 * session.difficulty.xpMultiplier
        val bonus = if (session.isDailyChallenge) 50 else 0
        (base + bonus).toLong().coerceIn(5L, 1000L)
    }

    LaunchedEffect(finished) {
        if (finished && !resultSaved) {
            resultSaved = true
            onFinish(score.toLong(), earnedXp, correctCount.toLong(), total.toLong()) { badges ->
                newlyUnlockedBadges = badges
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Arena Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Game Zone")
                    }
                    Column {
                        Text(session.gameType.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (session.isDailyChallenge) "Daily Challenge" else session.difficulty.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = Purple600
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = "Score: $score",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    if (!finished) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (timeLeft <= 5) Coral500.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Timer",
                                    tint = if (timeLeft <= 5) Coral500 else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${timeLeft}s",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (timeLeft <= 5) Coral500 else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { ((index + if (finished) 1 else 0).toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                strokeCap = StrokeCap.Round
            )
            Spacer(Modifier.height(16.dp))

            if (finished) {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Gold500, modifier = Modifier.size(60.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Challenge Complete!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "You answered $correctCount out of $total correctly",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$score", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Purple600)
                                Text("Score", style = MaterialTheme.typography.labelMedium)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("+$earnedXp XP", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Emerald500)
                                Text("XP Earned", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (newlyUnlockedBadges.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Gold500.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Gold500)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "New Badge Unlocked: ${newlyUnlockedBadges.joinToString()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Back to Game Zone", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (current != null) {
                Text(
                    text = "Question ${index + 1} of $total",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(8.dp))

                when (current) {
                    is GameChallenge.MultipleChoice -> {
                        MultipleChoiceChallengeView(
                            challenge = current,
                            answeredFeedback = answeredFeedback,
                            onAnswer = { pickedIdx ->
                                val isRight = pickedIdx == current.correctIndex
                                if (isRight) {
                                    correctCount++
                                    score += (50 + timeLeft * 2) * session.difficulty.xpMultiplier
                                }
                                answeredFeedback = isRight to current.explanation
                            }
                        )
                    }
                    is GameChallenge.MemoryGrid -> {
                        MemoryGridChallengeView(
                            challenge = current,
                            answeredFeedback = answeredFeedback,
                            onComplete = { isRight ->
                                if (isRight) {
                                    correctCount++
                                    score += (75 + timeLeft * 2) * session.difficulty.xpMultiplier
                                }
                                answeredFeedback = isRight to current.explanation
                            }
                        )
                    }
                    is GameChallenge.WordMatch -> {
                        WordMatchChallengeView(
                            challenge = current,
                            answeredFeedback = answeredFeedback,
                            onComplete = { isRight ->
                                if (isRight) {
                                    correctCount++
                                    score += (75 + timeLeft * 2) * session.difficulty.xpMultiplier
                                }
                                answeredFeedback = isRight to current.explanation
                            }
                        )
                    }
                }

                if (answeredFeedback != null) {
                    val (isRight, explanation) = answeredFeedback!!
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isRight) Emerald500.copy(alpha = 0.14f) else Coral500.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isRight) "Correct! Great job!" else "Not quite — keep learning!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isRight) Emerald500 else Coral500
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (index + 1 < total) {
                                index++
                            } else {
                                finished = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (index + 1 < total) "Next Challenge" else "See Results", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MultipleChoiceChallengeView(
    challenge: GameChallenge.MultipleChoice,
    answeredFeedback: Pair<Boolean, String>?,
    onAnswer: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = challenge.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text(challenge.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            challenge.options.forEachIndexed { idx, opt ->
                val isAnswered = answeredFeedback != null
                val borderColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.outline
                    idx == challenge.correctIndex -> Emerald500
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                }
                val bgColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    idx == challenge.correctIndex -> Emerald500.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isAnswered) { onAnswer(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${('A' + idx)}.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Purple600
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(opt, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryGridChallengeView(
    challenge: GameChallenge.MemoryGrid,
    answeredFeedback: Pair<Boolean, String>?,
    onComplete: (Boolean) -> Unit
) {
    var showingPattern by remember(challenge) { mutableStateOf(true) }
    var selectedCells by remember(challenge) { mutableStateOf<Set<Int>>(emptySet()) }

    LaunchedEffect(challenge) {
        showingPattern = true
        delay(2200L)
        showingPattern = false
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (showingPattern) "Memorize these highlighted tiles!" else challenge.prompt,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0 until challenge.gridSize) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0 until challenge.gridSize) {
                            val cellId = r * challenge.gridSize + c
                            val isTarget = cellId in challenge.targetCells
                            val isPicked = cellId in selectedCells
                            val tileColor by animateColorAsState(
                                targetValue = when {
                                    showingPattern && isTarget -> Gold500
                                    answeredFeedback != null && isTarget -> Emerald500
                                    answeredFeedback != null && isPicked && !isTarget -> Coral500
                                    isPicked -> Purple600
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                label = "tile_color"
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (challenge.gridSize == 4) 58.dp else 74.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tileColor)
                                    .clickable(enabled = !showingPattern && answeredFeedback == null) {
                                        val updated = if (isPicked) selectedCells - cellId else selectedCells + cellId
                                        selectedCells = updated
                                        if (updated.size == challenge.targetCells.size) {
                                            onComplete(updated == challenge.targetCells)
                                        }
                                    }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (showingPattern) "Watch closely..." else "Tap ${challenge.targetCells.size} tiles (${selectedCells.size}/${challenge.targetCells.size})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WordMatchChallengeView(
    challenge: GameChallenge.WordMatch,
    answeredFeedback: Pair<Boolean, String>?,
    onComplete: (Boolean) -> Unit
) {
    val leftWords = remember(challenge) { challenge.pairs.map { it.first } }
    val rightWords = remember(challenge) { challenge.pairs.map { it.second }.shuffled() }
    var selectedLeft by remember(challenge) { mutableStateOf<String?>(null) }
    var matchedPairs by remember(challenge) { mutableStateOf<Set<String>>(emptySet()) }
    var mistakes by remember(challenge) { mutableIntStateOf(0) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(challenge.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "Tap a word on the left, then its match on the right (${matchedPairs.size}/${challenge.pairs.size} matched)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    leftWords.forEach { left ->
                        val isMatched = left in matchedPairs
                        val isSelected = selectedLeft == left
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isMatched -> Emerald500.copy(alpha = 0.16f)
                                isSelected -> Purple600
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isMatched && answeredFeedback == null) {
                                    selectedLeft = left
                                }
                        ) {
                            Text(
                                text = left,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rightWords.forEach { right ->
                        val matchingLeft = challenge.pairs.firstOrNull { it.second == right }?.first
                        val isMatched = matchingLeft != null && matchingLeft in matchedPairs
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMatched) Emerald500.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isMatched && selectedLeft != null && answeredFeedback == null) {
                                    val left = selectedLeft ?: return@clickable
                                    val expectedRight = challenge.pairs.firstOrNull { it.first == left }?.second
                                    if (expectedRight == right) {
                                        val next = matchedPairs + left
                                        matchedPairs = next
                                        selectedLeft = null
                                        if (next.size == challenge.pairs.size) {
                                            onComplete(mistakes <= 1)
                                        }
                                    } else {
                                        mistakes++
                                        selectedLeft = null
                                    }
                                }
                        ) {
                            Text(
                                text = right,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
