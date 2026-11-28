package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.repository.ShikshaRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.ShikshaAppShell
import com.example.ui.screens.SplashAndAuthScreen
import com.example.ui.theme.ShikshaHubTheme
import com.example.ui.viewmodel.ShikshaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureChannel(this)
        setContent {
            ShikshaHubApp()
        }
    }
}

@Composable
fun ShikshaHubApp() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        ShikshaHubTheme {
            SplashAndAuthScreen(onAuthSuccess = { /* AuthStateListener drives transition */ })
        }
    } else {
        val uid = user.uid
        key(uid) {
            val shikshaViewModel: ShikshaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ShikshaViewModel(ShikshaRepository(db), uid)
                    }
                }
            )
            ShikshaAppShell(viewModel = shikshaViewModel)
        }
    }
}
