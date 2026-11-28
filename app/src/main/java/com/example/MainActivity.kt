package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemePreferences
import com.example.model.AppColorPalette
import com.example.model.ThemeMode
import com.example.ui.MainAppShell
import com.example.ui.auth.AuthScreen
import com.example.ui.components.AppModalOverlayHost
import com.example.ui.theme.CrochetCraftTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppNavigation()
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    AppModalOverlayHost {
        if (user == null) {
            val context = LocalContext.current
            val prefs = remember(context) { ThemePreferences(context) }
            val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val colorPalette by prefs.colorPalette.collectAsStateWithLifecycle(initialValue = AppColorPalette.ARTISAN_TEAL)
            CrochetCraftTheme(themeMode = themeMode, colorPalette = colorPalette) {
                AuthScreen(
                    onAuthSuccess = {
                        // AuthStateListener updates currentUser reactively
                    }
                )
            }
        } else {
            key(user.uid) {
                MainAppShell(currentUserId = user.uid)
            }
        }
    }
}
