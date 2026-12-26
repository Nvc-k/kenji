package com.kenji.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kenji.app.ui.KenjiTheme
import com.kenji.app.ui.KenjiViewModel
import com.kenji.app.ui.TodayScreen

class MainActivity : ComponentActivity() {
    private val viewModel: KenjiViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#21201C")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#21201C")),
        )
        super.onCreate(savedInstanceState)
        setContent {
            KenjiTheme {
                TodayScreen(viewModel = viewModel)
            }
        }
    }
}
