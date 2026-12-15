package dev.spitzerl.prisme.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.spitzerl.prisme.core.AppContainer
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.ThemeMode
import dev.spitzerl.prisme.ui.camera.CameraScreen
import dev.spitzerl.prisme.ui.settings.ParityScreen
import dev.spitzerl.prisme.ui.settings.SettingsScreen
import dev.spitzerl.prisme.ui.studio.StudioScreen
import dev.spitzerl.prisme.ui.theme.PrismeTheme
import kotlinx.coroutines.launch

private enum class AppScreen { CAMERA, SETTINGS, STUDIO, PARITY }

@Composable
fun PrismeApp(container: AppContainer) {
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings(),
    )
    var screen by rememberSaveable { mutableStateOf(AppScreen.CAMERA) }
    val scope = rememberCoroutineScope()

    val updateSettings: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        scope.launch { container.settingsRepository.update(transform) }
    }
    val resetSettings: () -> Unit = {
        scope.launch { container.settingsRepository.reset() }
    }

    PrismeTheme(settings = settings) {
        val systemDark = isSystemInDarkTheme()
        val darkTheme = when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        SystemBarAppearance(lightIcons = screen == AppScreen.CAMERA || darkTheme)

        when (screen) {
            AppScreen.CAMERA -> CameraScreen(
                container = container,
                settings = settings,
                onUpdateSettings = updateSettings,
                onOpenSettings = { screen = AppScreen.SETTINGS },
                onOpenStudio = { screen = AppScreen.STUDIO },
            )

            AppScreen.SETTINGS -> SettingsScreen(
                settings = settings,
                onUpdateSettings = updateSettings,
                onResetSettings = resetSettings,
                onBack = { screen = AppScreen.CAMERA },
                onOpenParity = { screen = AppScreen.PARITY },
            )

            AppScreen.STUDIO -> StudioScreen(
                container = container,
                settings = settings,
                onBack = { screen = AppScreen.CAMERA },
                onOpenCamera = { screen = AppScreen.CAMERA },
            )

            AppScreen.PARITY -> ParityScreen(
                onBack = { screen = AppScreen.SETTINGS },
            )
        }
    }
}

@Composable
private fun SystemBarAppearance(lightIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !lightIcons
        controller.isAppearanceLightNavigationBars = !lightIcons
    }
}
