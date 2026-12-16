package dev.spitzerl.prisme

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.spitzerl.prisme.ui.PrismeApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyMaxRefreshRate()
        val container = (application as PrismeApplication).container
        setContent {
            PrismeApp(container)
        }
    }

    @Suppress("DEPRECATION")
    private fun applyMaxRefreshRate() {
        val display = windowManager.defaultDisplay ?: return
        val mode = display.supportedModes.maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = mode.modeId
            preferredRefreshRate = mode.refreshRate
        }
    }
}
