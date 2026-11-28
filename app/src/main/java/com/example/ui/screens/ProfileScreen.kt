package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.auth.signOut
import com.example.data.model.ShikshaCatalog
import com.example.data.model.UserProfile
import com.example.notifications.ReminderScheduler
import com.example.ui.components.ShikshaHeroGradient
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.Coral500
import com.example.ui.theme.Cyan500
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.Purple600
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: UserProfile,
    onEditProfile: (name: String, studentClass: String, school: String, goalMins: Long, photoUri: String?) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onOpenRemindersSheet: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var showEditDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onEditProfile(
                profile.displayName,
                profile.studentClass,
                profile.schoolName,
                profile.dailyGoalMinutes,
                uri.toString()
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleReminders(granted)
        if (granted) {
            ReminderScheduler.showImmediateNotification(
                context = context,
                notificationId = 1002,
                title = "SHIKSHA HUB Reminders Active",
                message = "You'll receive Pomodoro break alerts, task deadlines & daily challenges!"
            )
        }
    }

    val totalHours = String.format(Locale.US, "%.1f hrs", profile.totalStudyMinutes / 60f)
    val level = ShikshaCatalog.levelForXp(profile.xpPoints)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Hero Card
            item {
                Card(shape = RoundedCornerShape(26.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ShikshaHeroGradient)
                            .padding(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                StudentAvatar(
                                    photoUri = profile.photoUri,
                                    contentDescription = "Student photo",
                                    size = 92.dp,
                                    modifier = Modifier.clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Purple600,
                                    modifier = Modifier.clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = "Change Profile Photo",
                                        tint = Color.White,
                                        modifier = Modifier.padding(6.dp).size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${profile.studentClass.ifBlank { "Student" }} • ${profile.schoolName.ifBlank { "SHIKSHA HUB" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            if (profile.email.isNotBlank()) {
                                Text(
                                    text = profile.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Gold300
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("edit_profile_btn")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile")
                            }
                        }
                    }
                }
            }

            // Personal Study Statistics
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatMetricTile(
                            title = "Total Study Hours",
                            value = totalHours,
                            subtitle = "${profile.totalStudyMinutes} min",
                            icon = Icons.Rounded.Schedule,
                            accentColor = Cyan500,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            title = "Completed Tasks",
                            value = "${profile.completedTasksCount}",
                            subtitle = "All time",
                            icon = Icons.Rounded.CheckCircle,
                            accentColor = Emerald500,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatMetricTile(
                            title = "Scholar Level",
                            value = "Lvl $level",
                            subtitle = "${profile.xpPoints} XP",
                            icon = Icons.Rounded.EmojiEvents,
                            accentColor = Purple600,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricTile(
                            title = "Active Streak",
                            value = "${profile.streakDays} days",
                            subtitle = "Keep going",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = Gold500,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Unlocked Badges Summary
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Achievements & Badges (${profile.unlockedBadges.size}/${ShikshaCatalog.badges.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        if (profile.unlockedBadges.isEmpty()) {
                            Text(
                                text = "Complete a focus timer, create 3 notes, or score 80%+ in the Game Zone to earn your first badge!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            profile.unlockedBadges.forEach { id ->
                                val badge = ShikshaCatalog.badges.firstOrNull { it.id == id }
                                if (badge != null) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.School, contentDescription = null, tint = Gold500, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("${badge.title} — ${badge.description}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Preferences (Dark Mode + Notifications)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Preferences & Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DarkMode, contentDescription = "Dark Mode", tint = Purple600)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                                    Text("Deep navy night study theme", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = profile.darkModeEnabled,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("profile_dark_mode_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = "Reminders", tint = Gold500)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Study & Break Alerts", style = MaterialTheme.typography.titleSmall)
                                    Text("Pomodoro & task reminders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = profile.remindersEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && !ReminderScheduler.hasNotificationPermission(context)) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onToggleReminders(enable)
                                    }
                                },
                                modifier = Modifier.testTag("profile_reminders_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenRemindersSheet,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Schedule Custom Study Reminder")
                        }
                    }
                }
            }

            // Secure Logout
            item {
                Button(
                    onClick = { signOut(credentialManager, scope) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("logout_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Coral500,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Logout")
                    Spacer(Modifier.width(8.dp))
                    Text("Secure Logout", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showEditDialog) {
        StudentOnboardingDialog(
            profile = profile,
            onSave = { name, sClass, school, goal ->
                onEditProfile(name, sClass, school, goal, null)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }
}
