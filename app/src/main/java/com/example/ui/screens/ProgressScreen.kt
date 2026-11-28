package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ShikshaCatalog
import com.example.data.model.StudyMode
import com.example.data.model.StudySession
import com.example.data.model.StudyTask
import com.example.data.model.UserProfile
import com.example.data.repository.ShikshaRepository
import com.example.ui.components.ShikshaHeroGradient
import com.example.ui.components.StatMetricTile
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple600
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProgressScreen(
    profile: UserProfile,
    sessions: List<StudySession>,
    tasks: List<StudyTask>
) {
    var selectedTab by remember { mutableIntStateOf(1) } // 0=Daily, 1=Weekly, 2=Monthly

    val studySessionsOnly = remember(sessions) {
        sessions.filter { it.mode != StudyMode.BREAK.name }
    }

    val chartPoints: List<Pair<String, Long>> = remember(studySessionsOnly, selectedTab) {
        when (selectedTab) {
            0 -> { // Daily by subject today
                val today = ShikshaRepository.todayDateKey()
                val todayGrouped = studySessionsOnly.filter { it.dateKey == today }
                    .groupBy { it.subject }
                    .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
                ShikshaCatalog.subjects.take(5).map { subj ->
                    subj.take(4) to (todayGrouped[subj] ?: 0L)
                }
            }
            1 -> { // Weekly (last 7 days)
                val fmt = SimpleDateFormat("EEE", Locale.US)
                (6 downTo 0).map { daysAgo ->
                    val key = ShikshaRepository.dateKeyDaysAgo(daysAgo)
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
                    val label = fmt.format(cal.time)
                    val mins = studySessionsOnly.filter { it.dateKey == key }.sumOf { it.durationMinutes }
                    label to mins
                }
            }
            else -> { // Monthly (4 rolling 7-day buckets)
                (3 downTo 0).map { weekOffset ->
                    val startAgo = weekOffset * 7 + 6
                    val endAgo = weekOffset * 7
                    val keys = (endAgo..startAgo).map { ShikshaRepository.dateKeyDaysAgo(it) }.toSet()
                    val mins = studySessionsOnly.filter { it.dateKey in keys }.sumOf { it.durationMinutes }
                    "Wk ${4 - weekOffset}" to mins
                }
            }
        }
    }

    val subjectTotals = remember(studySessionsOnly) {
        studySessionsOnly.groupBy { it.subject }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries
            .sortedByDescending { it.value }
    }

    val completedTasks = tasks.count { it.completed }
    val pendingTasks = tasks.count { !it.completed }
    val taskRatio = if (tasks.isEmpty()) 0f else completedTasks.toFloat() / tasks.size.toFloat()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Streak & Level Hero
            item {
                Card(shape = RoundedCornerShape(24.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ShikshaHeroGradient)
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Study Analytics & Achievements",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                val lvl = ShikshaCatalog.levelForXp(profile.xpPoints)
                                Text(
                                    text = "Level $lvl ${ShikshaCatalog.levelTitle(lvl)} • ${profile.xpPoints} XP",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Gold300
                                )
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { ShikshaCatalog.xpProgressInLevel(profile.xpPoints) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = Gold300,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Streak", tint = Gold300, modifier = Modifier.size(28.dp))
                                    Text("${profile.streakDays}d", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Streak", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }
                }
            }

            // Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMetricTile(
                        title = "Total Study Time",
                        value = "${profile.totalStudyMinutes} min",
                        subtitle = "${studySessionsOnly.size} sessions",
                        icon = Icons.Rounded.Schedule,
                        accentColor = Cyan500,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricTile(
                        title = "Task Completion",
                        value = "${(taskRatio * 100).toInt()}%",
                        subtitle = "$completedTasks done / $pendingTasks left",
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = Emerald500,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Study Time Bar Chart Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Study Time Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        TabRow(selectedTabIndex = selectedTab) {
                            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Daily") })
                            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Weekly") })
                            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Monthly") })
                        }
                        Spacer(Modifier.height(18.dp))

                        val maxVal = (chartPoints.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(30L)
                        val barTrack = MaterialTheme.colorScheme.surfaceVariant
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .padding(horizontal = 8.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val count = chartPoints.size.coerceAtLeast(1)
                                val slotWidth = size.width / count
                                val barWidth = (slotWidth * 0.46f).coerceAtMost(42.dp.toPx())
                                chartPoints.forEachIndexed { index, (_, value) ->
                                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                                    drawRoundRect(
                                        color = barTrack,
                                        topLeft = Offset(left, 0f),
                                        size = Size(barWidth, size.height),
                                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                    )
                                    val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                    val barHeight = (size.height * ratio).coerceAtLeast(if (value > 0) 10.dp.toPx() else 0f)
                                    if (barHeight > 0f) {
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(listOf(Purple500, Purple600, Cyan500)),
                                            topLeft = Offset(left, size.height - barHeight),
                                            size = Size(barWidth, barHeight),
                                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            chartPoints.forEach { (label, mins) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${mins}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Subject Breakdown
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Subject Focus Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        if (subjectTotals.isEmpty()) {
                            Text(
                                text = "Complete a study session to see your subject time distribution.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val totalMins = subjectTotals.sumOf { it.value }.coerceAtLeast(1L)
                            subjectTotals.forEach { (subject, mins) ->
                                val pct = (mins.toFloat() / totalMins.toFloat()).coerceIn(0f, 1f)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("$mins min (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = Purple600)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }
                }
            }

            // Achievements & Badges
            item {
                Text(
                    text = "Learning Achievements & Badges",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShikshaCatalog.badges.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { badge ->
                                val unlocked = badge.id in profile.unlockedBadges
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (unlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = if (unlocked) Icons.Rounded.Verified else Icons.Rounded.Lock,
                                                contentDescription = if (unlocked) "Unlocked" else "Locked",
                                                tint = if (unlocked) Gold500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = badge.xpHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (unlocked) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = badge.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = badge.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
