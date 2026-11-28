package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ShikshaCatalog
import com.example.data.model.StudyMode
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.SubjectGoal
import com.example.data.model.TaskScope
import com.example.data.model.UserProfile
import com.example.data.repository.ShikshaRepository
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuickAccessTile
import com.example.ui.components.ShikshaHeroGradient
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple600
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    tasks: List<StudyTask>,
    sessions: List<StudySession>,
    subjectGoals: List<SubjectGoal>,
    onNavigateRoute: (String) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenReminders: () -> Unit,
    onToggleTask: (StudyTask) -> Unit
) {
    val todayKey = ShikshaRepository.todayDateKey()
    val todayMinutes = sessions
        .filter { it.dateKey == todayKey && it.mode != StudyMode.BREAK.name }
        .sumOf { it.durationMinutes }
    val goalMinutes = profile.dailyGoalMinutes.coerceAtLeast(10L)
    val dailyFraction = (todayMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
    val animatedDailyProgress by animateFloatAsState(
        targetValue = dailyFraction,
        animationSpec = tween(700),
        label = "daily_progress"
    )

    val todayTasks = tasks.filter { it.scope == TaskScope.DAILY.name }
    val completedTasks = tasks.count { it.completed }
    val taskCompletionRatio = if (tasks.isEmpty()) 0f else completedTasks.toFloat() / tasks.size.toFloat()
    val overallProgressPercent = (((dailyFraction * 0.6f) + (taskCompletionRatio * 0.4f)) * 100f).toInt().coerceIn(0, 100)
    val totalHoursText = String.format(Locale.US, "%.1f hrs", profile.totalStudyMinutes / 60f)
    val level = ShikshaCatalog.levelForXp(profile.xpPoints)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Welcome Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ShikshaHeroGradient)
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    StudentAvatar(
                                        photoUri = profile.photoUri,
                                        contentDescription = "Profile photo of ${profile.displayName}",
                                        size = 56.dp,
                                        modifier = Modifier
                                            .clickable { onNavigateRoute("profile") }
                                            .testTag("dashboard_avatar")
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = "SHIKSHA HUB • शिक्षा हब",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Gold300,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Welcome back, ${profile.displayName.substringBefore(" ")}!",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${profile.studentClass.ifBlank { "Student" }} • Level $level ${ShikshaCatalog.levelTitle(level)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${profile.xpPoints} XP",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Daily Study Summary Bar
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Daily Study Summary",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "$todayMinutes / $goalMinutes min",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Gold300,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { animatedDailyProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp)),
                                        color = Gold300,
                                        trackColor = Color.White.copy(alpha = 0.2f),
                                        strokeCap = StrokeCap.Round
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = when {
                                            dailyFraction >= 1f -> "Daily target crushed! Keep shining!"
                                            dailyFraction >= 0.5f -> "Halfway there — stay focused, you're doing awesome!"
                                            else -> "Learn Smart. Play Smart. Grow Smart. Start a 25m focus session!"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onNavigateRoute("study") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_start_study_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start Studying", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onNavigateRoute("game_zone") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_game_zone_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Purple500,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Game Zone", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Key Metrics 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricTile(
                            title = "Study Streak",
                            value = "${profile.streakDays} days",
                            subtitle = "Active",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = Gold500,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateRoute("progress") }
                        )
                        StatMetricTile(
                            title = "Total Study Hours",
                            value = totalHoursText,
                            subtitle = "${profile.totalStudyMinutes}m",
                            icon = Icons.Rounded.Schedule,
                            accentColor = Cyan500,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateRoute("progress") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricTile(
                            title = "Completed Tasks",
                            value = "${profile.completedTasksCount}",
                            subtitle = "${tasks.size} total",
                            icon = Icons.Rounded.CheckCircle,
                            accentColor = Emerald500,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateRoute("tasks") }
                        )
                        StatMetricTile(
                            title = "Overall Progress",
                            value = "$overallProgressPercent%",
                            subtitle = "Today",
                            icon = Icons.Rounded.AutoGraph,
                            accentColor = Purple600,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateRoute("progress") }
                        )
                    }
                }
            }

            // 3. Quick Access to All Features
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Access",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAccessTile(
                            label = "Study Timer",
                            icon = Icons.Rounded.Timer,
                            tint = Purple600,
                            modifier = Modifier.weight(1f).testTag("qa_study"),
                            onClick = { onNavigateRoute("study") }
                        )
                        QuickAccessTile(
                            label = "Smart Notes",
                            icon = Icons.Rounded.EditNote,
                            tint = Cyan500,
                            modifier = Modifier.weight(1f).testTag("qa_notes"),
                            onClick = { onNavigateRoute("notes") }
                        )
                        QuickAccessTile(
                            label = "Tasks",
                            icon = Icons.Rounded.Checklist,
                            tint = Emerald500,
                            modifier = Modifier.weight(1f).testTag("qa_tasks"),
                            onClick = { onNavigateRoute("tasks") }
                        )
                        QuickAccessTile(
                            label = "Progress",
                            icon = Icons.Rounded.AutoGraph,
                            tint = Gold500,
                            modifier = Modifier.weight(1f).testTag("qa_progress"),
                            onClick = { onNavigateRoute("progress") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickAccessTile(
                            label = "Game Zone",
                            icon = Icons.Rounded.SportsEsports,
                            tint = Purple500,
                            modifier = Modifier.weight(1f).testTag("qa_game_zone"),
                            onClick = { onNavigateRoute("game_zone") }
                        )
                        QuickAccessTile(
                            label = "Calculator",
                            icon = Icons.Rounded.Calculate,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).testTag("qa_calculator"),
                            onClick = onOpenCalculator
                        )
                        QuickAccessTile(
                            label = "Daily Goals",
                            icon = Icons.Rounded.Flag,
                            tint = Emerald500,
                            modifier = Modifier.weight(1f).testTag("qa_goals"),
                            onClick = onOpenGoals
                        )
                        QuickAccessTile(
                            label = "Reminders",
                            icon = Icons.Rounded.NotificationsActive,
                            tint = Gold500,
                            modifier = Modifier.weight(1f).testTag("qa_reminders"),
                            onClick = onOpenReminders
                        )
                    }
                }
            }

            // 4. Subject Goals Preview
            if (subjectGoals.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Subject Study Goals",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onOpenGoals) {
                                    Text("Manage")
                                }
                            }
                            subjectGoals.take(3).forEach { goal ->
                                val pct = (goal.completedMinutes.toFloat() / goal.targetMinutes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(goal.subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("${goal.completedMinutes}/${goal.targetMinutes}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }

            // 5. Today's Tasks Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Tasks",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { onNavigateRoute("tasks") },
                            modifier = Modifier.testTag("dashboard_view_all_tasks")
                        ) {
                            Text("View All")
                        }
                    }
                    if (todayTasks.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Checklist,
                            title = "No daily tasks yet",
                            message = "Add your homework or revision goals in Task Manager to track them here."
                        )
                    } else {
                        todayTasks.take(4).forEach { task ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleTask(task) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (task.completed) "Completed" else "Pending",
                                        tint = if (task.completed) Emerald500 else MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${task.subject} • ${task.priority}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}
