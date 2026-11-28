package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StudentAvatar
import com.example.ui.theme.ShikshaHubTheme
import com.example.ui.viewmodel.ShikshaViewModel
import kotlinx.coroutines.launch

data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val AllShikshaDestinations = listOf(
    NavDestination("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination("study", "Study", Icons.Rounded.Timer, Icons.Outlined.Timer),
    NavDestination("notes", "Notes", Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    NavDestination("tasks", "Tasks", Icons.Rounded.Checklist, Icons.Outlined.Checklist),
    NavDestination("progress", "Progress", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
    NavDestination("game_zone", "Game Zone", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
    NavDestination("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

val MobileBottomDestinations = listOf(
    AllShikshaDestinations[0], // Home
    AllShikshaDestinations[1], // Study
    AllShikshaDestinations[2], // Notes
    AllShikshaDestinations[3], // Tasks
    AllShikshaDestinations[5]  // Game Zone
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShikshaAppShell(
    viewModel: ShikshaViewModel
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val goalsState by viewModel.subjectGoalsState.collectAsStateWithLifecycle()
    val gameScoresState by viewModel.gameScoresState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val darkMode = profile?.darkModeEnabled ?: false

    ShikshaHubTheme(darkTheme = darkMode) {
        val snackbarHostState = remember { SnackbarHostState() }
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        var currentRoute by rememberSaveable { mutableStateOf("home") }
        var showCalculator by rememberSaveable { mutableStateOf(false) }
        var showGoalsDialog by rememberSaveable { mutableStateOf(false) }
        var showRemindersDialog by rememberSaveable { mutableStateOf(false) }
        var onboardingDismissed by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(actionMessage) {
            val msg = actionMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearActionMessage()
            }
        }

        BackHandler(enabled = currentRoute != "home") {
            currentRoute = "home"
        }

        val currentTitle = AllShikshaDestinations.firstOrNull { it.route == currentRoute }?.label ?: "SHIKSHA HUB"

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            Text(
                                text = "SHIKSHA HUB",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "शिक्षा हब • Learn Smart. Play Smart.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        AllShikshaDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationDrawerItem(
                                selected = selected,
                                onClick = {
                                    currentRoute = dest.route
                                    scope.launch { drawerState.close() }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideScreen) {
                        NavigationRail(
                            windowInsets = WindowInsets.safeDrawing
                        ) {
                            Spacer(Modifier.height(8.dp))
                            AllShikshaDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentRoute = dest.route },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                navigationIcon = {
                                    if (!isWideScreen) {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("nav_drawer_btn")
                                        ) {
                                            Icon(Icons.Rounded.Menu, contentDescription = "Open Navigation Menu")
                                        }
                                    }
                                },
                                title = {
                                    Column {
                                        Text(
                                            text = if (currentRoute == "home") "SHIKSHA HUB" else currentTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (currentRoute == "home") {
                                            Text(
                                                text = "Learn Smart. Play Smart. Grow Smart.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { showCalculator = true },
                                        modifier = Modifier.testTag("topbar_calc_btn")
                                    ) {
                                        Icon(Icons.Rounded.Calculate, contentDescription = "Smart Calculator")
                                    }
                                    IconButton(
                                        onClick = { showRemindersDialog = true },
                                        modifier = Modifier.testTag("topbar_reminders_btn")
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = "Study Reminders")
                                    }
                                    IconButton(
                                        onClick = { viewModel.toggleDarkMode(!darkMode) },
                                        modifier = Modifier.testTag("topbar_theme_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (darkMode) "Switch to Light Mode" else "Switch to Dark Mode"
                                        )
                                    }
                                    if (!isWideScreen && profile != null) {
                                        IconButton(
                                            onClick = { currentRoute = "progress" },
                                            modifier = Modifier.testTag("topbar_progress_btn")
                                        ) {
                                            Icon(Icons.Rounded.AutoGraph, contentDescription = "Student Progress")
                                        }
                                        IconButton(
                                            onClick = { currentRoute = "profile" },
                                            modifier = Modifier.testTag("topbar_profile_btn")
                                        ) {
                                            StudentAvatar(
                                                photoUri = profile.photoUri,
                                                contentDescription = "Student Profile",
                                                size = 32.dp
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                )
                            )
                        },
                        bottomBar = {
                            if (!isWideScreen) {
                                NavigationBar {
                                    MobileBottomDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentRoute = dest.route },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label, maxLines = 1) },
                                            modifier = Modifier.testTag("bottom_nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (val pState = profileState) {
                                is UiState.Loading -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                                is UiState.Error -> {
                                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                                        ErrorBannerCard(message = pState.message)
                                    }
                                }
                                is UiState.Success -> {
                                    val userProfile = pState.data ?: UserProfile(userId = viewModel.currentUserId, displayName = "Student Scholar")
                                    val notes = (notesState as? UiState.Success)?.data ?: emptyList()
                                    val tasks = (tasksState as? UiState.Success)?.data ?: emptyList()
                                    val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()
                                    val goals = (goalsState as? UiState.Success)?.data ?: emptyList()
                                    val gameScores = (gameScoresState as? UiState.Success)?.data ?: emptyList()
                                    val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()

                                    Crossfade(targetState = currentRoute, label = "screen_crossfade") { route ->
                                        when (route) {
                                            "home" -> HomeDashboardScreen(
                                                profile = userProfile,
                                                tasks = tasks,
                                                sessions = sessions,
                                                subjectGoals = goals,
                                                onNavigateRoute = { currentRoute = it },
                                                onOpenCalculator = { showCalculator = true },
                                                onOpenGoals = { showGoalsDialog = true },
                                                onOpenReminders = { showRemindersDialog = true },
                                                onToggleTask = { viewModel.toggleTaskCompleted(it) }
                                            )
                                            "study" -> StudyTimerScreen(
                                                timerState = timerState,
                                                sessions = sessions,
                                                remindersEnabled = userProfile.remindersEnabled,
                                                onSelectMode = viewModel::selectTimerMode,
                                                onSelectSubject = viewModel::selectTimerSubject,
                                                onSetCustomDurations = viewModel::setCustomDurations,
                                                onStartOrPause = viewModel::startOrPauseTimer,
                                                onReset = viewModel::resetTimer,
                                                onCompleteEarly = viewModel::completeSessionEarly,
                                                onClearCompletedMessage = viewModel::clearTimerCompletedMessage,
                                                onOpenCalculator = { showCalculator = true },
                                                onOpenGoals = { showGoalsDialog = true }
                                            )
                                            "notes" -> SmartNotesScreen(
                                                notes = notes,
                                                isDarkTheme = darkMode,
                                                onSaveNote = viewModel::saveNoteAndReturnId,
                                                onTogglePin = viewModel::toggleNotePinned,
                                                onDeleteNote = viewModel::deleteNote
                                            )
                                            "tasks" -> TaskManagerScreen(
                                                tasks = tasks,
                                                onSaveTask = viewModel::saveTask,
                                                onToggleCompleted = viewModel::toggleTaskCompleted,
                                                onDeleteTask = viewModel::deleteTask
                                            )
                                            "progress" -> ProgressScreen(
                                                profile = userProfile,
                                                sessions = sessions,
                                                tasks = tasks
                                            )
                                            "game_zone" -> GameZoneScreen(
                                                profile = userProfile,
                                                gameScores = gameScores,
                                                leaderboard = leaderboard,
                                                onRecordResult = viewModel::recordGameResult
                                            )
                                            "profile" -> ProfileScreen(
                                                profile = userProfile,
                                                onEditProfile = viewModel::updateProfile,
                                                onToggleDarkMode = viewModel::toggleDarkMode,
                                                onToggleReminders = viewModel::toggleReminders,
                                                onOpenRemindersSheet = { showRemindersDialog = true }
                                            )
                                        }
                                    }

                                    if (!userProfile.profileCompleted && !onboardingDismissed) {
                                        StudentOnboardingDialog(
                                            profile = userProfile,
                                            onSave = { name, sClass, school, goal ->
                                                onboardingDismissed = true
                                                viewModel.updateProfile(name, sClass, school, goal)
                                            },
                                            onDismiss = { onboardingDismissed = true }
                                        )
                                    }

                                    if (showGoalsDialog) {
                                        DailyGoalsDialog(
                                            profile = userProfile,
                                            subjectGoals = goals,
                                            onUpdateDailyTarget = { mins ->
                                                viewModel.updateProfile(
                                                    userProfile.displayName,
                                                    userProfile.studentClass,
                                                    userProfile.schoolName,
                                                    mins
                                                )
                                            },
                                            onAddSubjectGoal = { subj, mins ->
                                                viewModel.upsertSubjectGoal(null, subj, mins)
                                            },
                                            onDeleteSubjectGoal = viewModel::deleteSubjectGoal,
                                            onDismiss = { showGoalsDialog = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCalculator) {
            SmartCalculatorDialog(onDismiss = { showCalculator = false })
        }

        if (showRemindersDialog) {
            RemindersDialog(
                onScheduledMessage = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onDismiss = { showRemindersDialog = false }
            )
        }
    }
}
