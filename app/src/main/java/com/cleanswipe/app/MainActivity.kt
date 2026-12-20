package com.cleanswipe.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cleanswipe.app.domain.model.UserPreferences
import com.cleanswipe.app.ui.navigation.CleanSwipeNavHost
import com.cleanswipe.app.ui.permission.PermissionGate
import com.cleanswipe.app.ui.theme.CleanSwipeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as CleanSwipeApp).container

        setContent {
            val prefs by container.preferencesStore.preferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            CleanSwipeTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColorEnabled
            ) {
                PermissionGate { accessLevel, onRequestMoreAccess ->
                    CleanSwipeNavHost(
                        container = container,
                        accessLevel = accessLevel,
                        onRequestFullAccess = onRequestMoreAccess
                    )
                }
            }
        }
    }
}
