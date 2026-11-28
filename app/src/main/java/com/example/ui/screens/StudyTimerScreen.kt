package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShikshaCatalog
import com.example.data.model.StudyMode
import com.example.data.model.StudySession
import com.example.data.repository.ShikshaRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Purple500
import com.example.ui.theme.Purple600
import com.example.ui.viewmodel.TimerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudyTimerScreen(
    timerState: TimerUiState,
    sessions: List<StudySession>,
    remindersEnabled: Boolean,
    onSelectMode: (StudyMode) -> Unit,
    onSelectSubject: (String) -> Unit,
    onSetCustomDurations: (Int, Int) -> Unit,
    onStartOrPause: () -> Unit,
    onReset: () -> Unit,
    onCompleteEarly: () -> Unit,
    onClearCompletedMessage: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val context = LocalContext.current
    var showCustomDialog by remember { mutableStateOf(false) }

    LaunchedEffect(timerState.lastCompletedMessage) {
        val msg = timerState.lastCompletedMessage
        if (!msg.isNullOrBlank() && remindersEnabled) {
            ReminderScheduler.showImmediateNotification(
                context = context,
                notificationId = 2001,
                title = "SHIKSHA HUB Study Timer",
                message = msg
            )
        }
    }

    val todayKey = ShikshaRepository.todayDateKey()
    val todayMinutes = sessions
        .filter { it.dateKey == todayKey && it.mode != StudyMode.BREAK.name }
        .sumOf { it.durationMinutes }

    val progress = if (timerState.totalSeconds > 0) {
        timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
    } else 0f
    val animatedSweep by animateFloatAsState(
        targetValue = progress * 360f,
        animationSpec = tween(350),
        label = "timer_sweep"
    )

    val mins = timerState.remainingSeconds / 60
    val secs = timerState.remainingSeconds % 60
    val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Utility Row (Custom Timer, Calculator, Daily Goals)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showCustomDialog = true },
                        modifier = Modifier.weight(1f).testTag("timer_custom_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Custom", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenGoals,
                        modifier = Modifier.weight(1f).testTag("timer_goals_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Goals", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenCalculator,
                        modifier = Modifier.weight(1f).testTag("timer_calc_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Calc", maxLines = 1)
                    }
                }
            }

            // Completion Banner
            if (!timerState.lastCompletedMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Emerald500.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = timerState.lastCompletedMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Emerald500,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearCompletedMessage) {
                                Text("OK")
                            }
                        }
                    }
                }
            }

            // Main Timer Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Mode Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            StudyMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    StudyMode.POMODORO -> "Pomodoro (25m)"
                                    StudyMode.BREAK -> "Break (${timerState.breakDurationMinutes}m)"
                                    StudyMode.CUSTOM -> "Custom (${timerState.studyDurationMinutes}m)"
                                }
                                FilterChip(
                                    selected = timerState.mode == mode,
                                    onClick = { onSelectMode(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("timer_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Subject Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            ShikshaCatalog.subjects.forEach { subject ->
                                FilterChip(
                                    selected = timerState.subject == subject,
                                    onClick = { onSelectSubject(subject) },
                                    label = { Text(subject) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Circular Progress Ring
                        val ringColor = if (timerState.mode == StudyMode.BREAK) Emerald500 else Purple600
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Box(
                            modifier = Modifier.size(220.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(ringColor, Cyan500, Purple500, ringColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formattedTime,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (timerState.mode == StudyMode.BREAK) "Recharge Break" else timerState.subject,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                IconButton(
                                    onClick = onReset,
                                    modifier = Modifier.size(52.dp).testTag("timer_reset_btn")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset Timer")
                                }
                            }

                            Button(
                                onClick = onStartOrPause,
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(150.dp)
                                    .testTag("timer_start_pause_btn"),
                                shape = RoundedCornerShape(28.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timerState.mode == StudyMode.BREAK) Emerald500 else Purple600,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (timerState.isRunning) "Pause" else "Start"
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (timerState.isRunning) "Pause" else "Start",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = Emerald500.copy(alpha = 0.16f)
                            ) {
                                IconButton(
                                    onClick = onCompleteEarly,
                                    modifier = Modifier.size(52.dp).testTag("timer_finish_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Log Session Now",
                                        tint = Emerald500
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Today's Focused Time: $todayMinutes min  •  Tap checkmark to log session early",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Session History
            item {
                Text(
                    text = "Study Session History",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (sessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "No study sessions logged yet",
                        message = "Complete a Pomodoro or Custom study session to build your streak and earn XP."
                    )
                }
            } else {
                items(sessions.take(15), key = { it.id }) { session ->
                    val timeLabel = session.createdAt?.toDate()?.let {
                        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(it)
                    } ?: session.dateKey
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
                                Text(
                                    text = "${session.subject} (${StudyMode.fromRaw(session.mode).label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "+${session.durationMinutes} min",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var studySlider by remember { mutableFloatStateOf(timerState.studyDurationMinutes.toFloat()) }
        var breakSlider by remember { mutableFloatStateOf(timerState.breakDurationMinutes.toFloat()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom Timer Settings", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Study Duration: ${studySlider.toInt()} minutes", fontWeight = FontWeight.Medium)
                    Slider(
                        value = studySlider,
                        onValueChange = { studySlider = it },
                        valueRange = 5f..120f
                    )
                    Text("Break Duration: ${breakSlider.toInt()} minutes", fontWeight = FontWeight.Medium)
                    Slider(
                        value = breakSlider,
                        onValueChange = { breakSlider = it },
                        valueRange = 1f..30f
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetCustomDurations(studySlider.toInt(), breakSlider.toInt())
                    showCustomDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
            }
        )
    }
}
