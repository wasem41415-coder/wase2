package com.masahati.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.masahati.app.data.prefs.ThemeMode
import com.masahati.app.navigation.MasahatiNavGraph
import com.masahati.app.ui.theme.MasahatiTheme
import com.masahati.app.ui.theme.MasahatiThemes
import com.masahati.app.ui.theme.ThemeBackground
import com.masahati.app.workers.NotificationHelper

class MainActivity : ComponentActivity() {

    private val notifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not — reminders simply won't show without it */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val container = (application as MasahatiApp).container
        val openNoteId = intent?.getStringExtra("open_note_id")

        setContent {
            val prefs by container.prefs.prefs.collectAsState(initial = com.masahati.app.data.prefs.AppPrefs())
            val systemDark = isSystemInDarkTheme()
            val themeId = remember(prefs, systemDark) {
                MasahatiThemes.effectiveId(
                    themeId = prefs.themeId,
                    mode = prefs.themeMode,
                    powerSave = prefs.powerSave,
                    lastDark = prefs.lastDarkTheme,
                    lastLight = prefs.lastLightTheme,
                    systemDark = systemDark
                )
            }
            MasahatiTheme(themeId = themeId) {
                ThemeBackground {
                    val nav = rememberNavController()
                    MasahatiNavGraph(
                        navController = nav,
                        container = container,
                        openNoteId = openNoteId
                    )
                }
            }
        }
    }
}
