package dev.spitzerl.prisme.ui

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.spitzerl.prisme.core.AppContainer
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.LauncherIdentity
import dev.spitzerl.prisme.settings.QuickBarButton
import dev.spitzerl.prisme.settings.ThemeMode
import dev.spitzerl.prisme.ui.camera.CameraScreen
import dev.spitzerl.prisme.ui.settings.ParityScreen
import dev.spitzerl.prisme.ui.settings.QuickBarScreen
import dev.spitzerl.prisme.ui.settings.SettingsScreen
import dev.spitzerl.prisme.ui.theme.PrismeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppScreen { CAMERA, SETTINGS, QUICK_BAR_PHOTO, QUICK_BAR_VIDEO, PARITY }

@Composable
fun PrismeApp(container: AppContainer) {
    val initialSettings = androidx.compose.runtime.remember { container.settingsRepository.peek() }
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = initialSettings,
    )
    var screen by rememberSaveable { mutableStateOf(AppScreen.CAMERA) }
    var settingsFocus by rememberSaveable { mutableStateOf<QuickBarButton?>(null) }
    val scope = rememberCoroutineScope()

    val updateSettings: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        scope.launch { container.settingsRepository.update(transform) }
    }
    val resetSettings: () -> Unit = {
        scope.launch { container.settingsRepository.reset() }
    }
    val context = LocalContext.current
    LaunchedEffect(settings.appName, settings.appIcon) {
        withContext(Dispatchers.IO) {
            LauncherIdentity.apply(context, settings.appName, settings.appIcon)
        }
    }

    PrismeTheme(settings = settings) {
        val systemDark = isSystemInDarkTheme()
        val darkTheme = when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        SystemBarAppearance(lightIcons = screen == AppScreen.CAMERA || darkTheme)

        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val slideIn = slideInHorizontally(tween(240)) { width -> if (forward) width / 5 else -width / 5 }
                val slideOut = slideOutHorizontally(tween(200)) { width -> if (forward) -width / 6 else width / 6 }
                (slideIn + fadeIn(tween(220))) togetherWith (slideOut + fadeOut(tween(160)))
            },
            label = "screenTransition",
        ) { target ->
            when (target) {
                AppScreen.CAMERA -> CameraScreen(
                    container = container,
                    settings = settings,
                    onUpdateSettings = updateSettings,
                    onOpenSettings = { focus ->
                        settingsFocus = focus
                        screen = AppScreen.SETTINGS
                    },
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    onUpdateSettings = updateSettings,
                    onResetSettings = resetSettings,
                    focus = settingsFocus,
                    onBack = {
                        settingsFocus = null
                        screen = AppScreen.CAMERA
                    },
                    onOpenParity = {
                        settingsFocus = null
                        screen = AppScreen.PARITY
                    },
                    onOpenQuickBar = { video ->
                        settingsFocus = null
                        screen = if (video) AppScreen.QUICK_BAR_VIDEO else AppScreen.QUICK_BAR_PHOTO
                    },
                )

                AppScreen.QUICK_BAR_PHOTO -> QuickBarScreen(
                    isVideo = false,
                    buttons = settings.quickBarPhotoButtons,
                    onUpdateButtons = { buttons ->
                        updateSettings { it.copy(quickBarPhotoButtons = buttons) }
                    },
                    onBack = { screen = AppScreen.SETTINGS },
                )

                AppScreen.QUICK_BAR_VIDEO -> QuickBarScreen(
                    isVideo = true,
                    buttons = settings.quickBarVideoButtons,
                    onUpdateButtons = { buttons ->
                        updateSettings { it.copy(quickBarVideoButtons = buttons) }
                    },
                    onBack = { screen = AppScreen.SETTINGS },
                )

                AppScreen.PARITY -> ParityScreen(
                    onBack = { screen = AppScreen.SETTINGS },
                )
            }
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
