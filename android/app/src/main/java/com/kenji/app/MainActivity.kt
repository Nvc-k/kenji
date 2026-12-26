package com.kenji.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kenji.app.ui.KenjiAppShell
import com.kenji.app.ui.KenjiTheme
import com.kenji.app.ui.KenjiViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: KenjiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#21201C")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#21201C")),
        )
        super.onCreate(savedInstanceState)
        requestHighestRefreshRate()
        setContent {
            KenjiTheme {
                KenjiAppShell(viewModel = viewModel)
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
}
