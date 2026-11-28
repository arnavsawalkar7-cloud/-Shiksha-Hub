package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShikshaCatalog
import com.example.data.model.SubjectGoal
import com.example.data.model.UserProfile
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.Coral500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Gold500
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Purple600

@Composable
fun SmartCalculatorDialog(
    onDismiss: () -> Unit
) {
    var display by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var accumulator by remember { mutableStateOf<Double?>(null) }
    var clearOnNextDigit by remember { mutableStateOf(false) }

    fun formatNum(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun applyOperation(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun onDigit(d: String) {
        if (display == "Error") display = "0"
        if (clearOnNextDigit) {
            display = if (d == ".") "0." else d
            clearOnNextDigit = false
        } else {
            if (d == "." && display.contains(".")) return
            display = if (display == "0" && d != ".") d else display + d
        }
    }

    fun onOp(op: String) {
        val current = display.toDoubleOrNull() ?: 0.0
        if (accumulator != null && pendingOp != null && !clearOnNextDigit) {
            val res = applyOperation(accumulator!!, current, pendingOp!!)
            accumulator = res
            display = formatNum(res)
        } else {
            accumulator = current
        }
        pendingOp = op
        clearOnNextDigit = true
    }

    fun onEquals() {
        val current = display.toDoubleOrNull() ?: 0.0
        val acc = accumulator
        val op = pendingOp
        if (acc != null && op != null) {
            val res = applyOperation(acc, current, op)
            display = formatNum(res)
            accumulator = null
            pendingOp = null
            clearOnNextDigit = true
        }
    }

    fun onPercent() {
        val current = display.toDoubleOrNull() ?: 0.0
        val acc = accumulator
        val result = if (acc != null && (pendingOp == "+" || pendingOp == "-")) {
            acc * (current / 100.0)
        } else {
            current / 100.0
        }
        display = formatNum(result)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Smart Calculator", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = if (accumulator != null && pendingOp != null) "${formatNum(accumulator!!)} $pendingOp" else " ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = MonoFontFamily
                        )
                        Text(
                            text = display,
                            fontFamily = MonoFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                val rows = listOf(
                    listOf("C", "⌫", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "-"),
                    listOf("1", "2", "3", "+"),
                    listOf("+/-", "0", ".", "=")
                )

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val isOperator = key in listOf("÷", "×", "-", "+", "=")
                            val isUtility = key in listOf("C", "⌫", "%")
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    key == "=" -> Purple600
                                    isOperator -> MaterialTheme.colorScheme.primaryContainer
                                    isUtility -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        when (key) {
                                            "C" -> {
                                                display = "0"
                                                accumulator = null
                                                pendingOp = null
                                                clearOnNextDigit = false
                                            }
                                            "⌫" -> {
                                                display = if (display.length > 1 && display != "Error") display.dropLast(1) else "0"
                                            }
                                            "%" -> onPercent()
                                            "+/-" -> {
                                                val v = display.toDoubleOrNull() ?: 0.0
                                                display = formatNum(-v)
                                            }
                                            "=" -> onEquals()
                                            "÷", "×", "-", "+" -> onOp(key)
                                            else -> onDigit(key)
                                        }
                                    }
                                    .testTag("calc_btn_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "⌫") {
                                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", modifier = Modifier.size(18.dp))
                                    } else {
                                        Text(
                                            text = key,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = if (key == "=") Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun DailyGoalsDialog(
    profile: UserProfile,
    subjectGoals: List<SubjectGoal>,
    onUpdateDailyTarget: (Long) -> Unit,
    onAddSubjectGoal: (subject: String, targetMinutes: Long) -> Unit,
    onDeleteSubjectGoal: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var dailyTargetText by remember(profile.dailyGoalMinutes) { mutableStateOf(profile.dailyGoalMinutes.toString()) }
    var newSubject by remember { mutableStateOf("Mathematics") }
    var newTargetText by remember { mutableStateOf("45") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Study Goals", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Overall Daily Target (Minutes)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyTargetText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) dailyTargetText = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val mins = dailyTargetText.toLongOrNull()?.coerceIn(10L, 720L) ?: 120L
                        onUpdateDailyTarget(mins)
                    }) {
                        Text("Save")
                    }
                }

                Text("Add Subject Goal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShikshaCatalog.subjects.forEach { subj ->
                        FilterChip(selected = newSubject == subj, onClick = { newSubject = subj }, label = { Text(subj) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTargetText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) newTargetText = it },
                        label = { Text("Target min") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val mins = newTargetText.toLongOrNull()?.coerceIn(5L, 600L) ?: 45L
                        onAddSubjectGoal(newSubject, mins)
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Goal")
                    }
                }

                subjectGoals.forEach { g ->
                    val pct = (g.completedMinutes.toFloat() / g.targetMinutes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${g.subject}: ${g.completedMinutes}/${g.targetMinutes} min", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = Emerald500,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                            IconButton(onClick = { onDeleteSubjectGoal(g.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Goal", tint = Coral500, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun RemindersDialog(
    onScheduledMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var delayMinutesText by remember { mutableStateOf("25") }
    var reminderType by remember { mutableStateOf("Study Session") }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled inline */ }

    val types = listOf("Study Session", "Break Reminder", "Task Deadline", "Daily Challenge")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Gold500)
                Spacer(Modifier.width(8.dp))
                Text("Notifications & Reminders", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Reminder Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { t ->
                        FilterChip(selected = reminderType == t, onClick = { reminderType = t }, label = { Text(t) })
                    }
                }

                OutlinedTextField(
                    value = delayMinutesText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) delayMinutesText = it },
                    label = { Text("Remind me in (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        if (!ReminderScheduler.hasNotificationPermission(context)) {
                            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ReminderScheduler.showImmediateNotification(
                                context = context,
                                notificationId = 3001,
                                title = "SHIKSHA HUB • $reminderType",
                                message = "Learn Smart. Play Smart. Grow Smart. Stay consistent today!"
                            )
                            onScheduledMessage("Sample notification sent!")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Test Notification Now")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (!ReminderScheduler.hasNotificationPermission(context)) {
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                val mins = delayMinutesText.toIntOrNull()?.coerceIn(1, 720) ?: 25
                ReminderScheduler.scheduleReminderInMinutes(
                    context = context,
                    requestCode = 3100 + types.indexOf(reminderType),
                    delayMinutes = mins,
                    title = "SHIKSHA HUB • $reminderType",
                    message = "Time for your $reminderType! Open SHIKSHA HUB and keep your streak glowing."
                )
                onScheduledMessage("$reminderType scheduled in $mins min")
                onDismiss()
            }) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
