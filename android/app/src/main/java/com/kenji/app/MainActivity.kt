package com.kenji.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.kenji.app.data.anki.AnkiContentProviderReader
import com.kenji.app.ui.KenjiAppShell
import com.kenji.app.ui.KenjiTheme

class MainActivity : ComponentActivity() {

    private var pendingStartTab by mutableStateOf<String?>(null)
    private var pendingOpenTimerPillar by mutableStateOf<String?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Refresh is handled in ON_RESUME by KenjiAppShell
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#21201C")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#21201C")),
        )
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)
        requestHighestRefreshRate()
        requestStartupPermissions()

        val container = (application as KenjiApplication).container
        setContent {
            KenjiTheme {
                KenjiAppShell(
                    container = container,
                    pendingStartTab = pendingStartTab,
                    pendingOpenTimerPillar = pendingOpenTimerPillar,
                    onConsumeLaunchExtras = {
                        pendingStartTab = null
                        pendingOpenTimerPillar = null
                    },
                    onRequestAnkiPermission = {
                        permissionLauncher.launch(AnkiContentProviderReader.ANKI_PERMISSION)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getStringExtra(EXTRA_START_TAB)
        if (!tab.isNullOrBlank()) {
            pendingStartTab = tab
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_TIMER, false)) {
            pendingOpenTimerPillar = intent.getStringExtra(EXTRA_TIMER_PILLAR) ?: "CBSE"
        }
    }

    private fun requestStartupPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun requestHighestRefreshRate() {
        runCatching {
            val activeDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return

            val params = window.attributes
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }
    }

    companion object {
        const val EXTRA_START_TAB = "extra_start_tab"
        const val EXTRA_OPEN_TIMER = "extra_open_timer"
        const val EXTRA_TIMER_PILLAR = "extra_timer_pillar"
    }
}
