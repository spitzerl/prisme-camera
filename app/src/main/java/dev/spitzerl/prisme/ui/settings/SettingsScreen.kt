package dev.spitzerl.prisme.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.spitzerl.prisme.BuildConfig
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.DocumentTreeStorage
import dev.spitzerl.prisme.settings.AppIconOption
import dev.spitzerl.prisme.settings.AppNameOption
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.DefaultCameraApp
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoPrivacy
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.QuickBarButton
import dev.spitzerl.prisme.settings.ThemeMode
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.settings.VideoQuality
import dev.spitzerl.prisme.settings.ZOOM_SENSITIVITY_RANGE
import dev.spitzerl.prisme.settings.photoPrivacy
import dev.spitzerl.prisme.settings.withPhotoPrivacy
import dev.spitzerl.prisme.ui.components.LOCATION_PERMISSIONS
import dev.spitzerl.prisme.ui.components.PrismeSectionHeader
import dev.spitzerl.prisme.ui.components.SecondaryScreenHeader
import dev.spitzerl.prisme.ui.components.confirmationRes
import dev.spitzerl.prisme.ui.components.hasLocationPermission
import dev.spitzerl.prisme.ui.components.labelRes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Flat list items, in display order; ordinals give stable scroll positions. */
private enum class SettingsItem {
    CAPTURE_HEADER,
    RATIO,
    GRID,
    TIMER,
    FLASH,
    MIRROR_SELFIE,
    HDR,
    STABILIZATION,
    SHUTTER_SOUND,

    VIDEO_HEADER,
    VIDEO_QUALITY,
    RECORD_AUDIO,

    PRIVACY_HEADER,
    PRIVACY_MODE,

    QUICK_BAR_HEADER,
    QUICK_BAR_PHOTO,
    QUICK_BAR_VIDEO,

    ZOOM_HEADER,
    ZOOM_ADAPTIVE,
    ZOOM_SENSITIVITY,

    APPEARANCE_HEADER,
    THEME,
    DYNAMIC_COLOR,

    APP_HEADER,
    APP_NAME,
    APP_ICON,
    DEFAULT_CAMERA,

    STORAGE_HEADER,
    PHOTO_FOLDER,
    VIDEO_FOLDER,
    RESET_FOLDERS,

    ABOUT_HEADER,
    PARITY,
    RESET,
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetSettings: () -> Unit,
    focus: QuickBarButton? = null,
    onBack: () -> Unit,
    onOpenParity: () -> Unit,
    onOpenQuickBar: (video: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val focusRequesters = remember {
        QuickBarButton.entries.associateWith { BringIntoViewRequester() }
    }
    var highlighted by remember { mutableStateOf<QuickBarButton?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showDefaultCameraDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    LaunchedEffect(focus) {
        val target = focus ?: return@LaunchedEffect
        listState.scrollToItem(target.settingsItem().ordinal)
        withFrameNanos { }
        focusRequesters.getValue(target).bringIntoView()
        highlighted = target
        delay(2_400)
        if (highlighted == target) highlighted = null
    }

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.any { it }) {
            onUpdateSettings { it.withPhotoPrivacy(PhotoPrivacy.DEVICE_LOCATION) }
            showMessage(resources.getString(R.string.privacy_changed_location))
        } else {
            onUpdateSettings { it.copy(saveLocation = false) }
            showMessage(resources.getString(R.string.location_denied))
        }
    }

    fun selectPrivacy(privacy: PhotoPrivacy) {
        when {
            privacy == settings.photoPrivacy -> Unit

            privacy == PhotoPrivacy.DEVICE_LOCATION && !context.hasLocationPermission() -> {
                locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
            }

            else -> {
                onUpdateSettings { it.withPhotoPrivacy(privacy) }
                showMessage(resources.getString(privacy.confirmationRes()))
            }
        }
    }

    val defaultCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            showMessage(resources.getString(R.string.default_camera_enabled))
        } else {
            showMessage(resources.getString(R.string.default_camera_denied))
        }
    }

    fun persistFolder(uri: Uri): Boolean = runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    }.isSuccess

    val photoFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (persistFolder(uri)) {
            onUpdateSettings { it.copy(photoFolderUri = uri.toString()) }
            showMessage(resources.getString(R.string.folder_photo_chosen))
        } else {
            showMessage(resources.getString(R.string.folder_picker_error))
        }
    }
    val videoFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (persistFolder(uri)) {
            onUpdateSettings { it.copy(videoFolderUri = uri.toString()) }
            showMessage(resources.getString(R.string.folder_video_chosen))
        } else {
            showMessage(resources.getString(R.string.folder_picker_error))
        }
    }
    val photoFolderName = remember(settings.photoFolderUri) {
        settings.photoFolderUri?.let { DocumentTreeStorage.folderName(context, it.toUri()) }
    }
    val videoFolderName = remember(settings.videoFolderUri) {
        settings.videoFolderUri?.let { DocumentTreeStorage.folderName(context, it.toUri()) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SecondaryScreenHeader(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle),
                onBack = onBack,
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = SettingsItem.CAPTURE_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_capture))
                }
                item(key = SettingsItem.RATIO.name, contentType = "choice") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.RATIO,
                        requester = focusRequesters.getValue(QuickBarButton.RATIO),
                    ) {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.AspectRatio,
                            title = stringResource(R.string.setting_ratio_title),
                            description = stringResource(R.string.setting_ratio_desc),
                            options = PhotoRatio.entries.map { ratio ->
                                ratio to stringResource(ratio.labelRes())
                            },
                            selected = settings.photoRatio,
                            onSelect = { value -> onUpdateSettings { it.copy(photoRatio = value) } },
                        )
                    }
                }
                item(key = SettingsItem.GRID.name, contentType = "switch") {
                    SettingsRowCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.GridOn,
                            title = stringResource(R.string.setting_grid_title),
                            description = stringResource(R.string.setting_grid_desc),
                            checked = settings.gridEnabled,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(gridEnabled = value) } },
                        )
                    }
                }
                item(key = SettingsItem.TIMER.name, contentType = "choice") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.TIMER,
                        requester = focusRequesters.getValue(QuickBarButton.TIMER),
                    ) {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.Timer,
                            title = stringResource(R.string.setting_timer_title),
                            description = stringResource(R.string.setting_timer_desc),
                            options = listOf(
                                TimerSetting.OFF to stringResource(R.string.timer_off),
                                TimerSetting.THREE to stringResource(R.string.timer_3),
                                TimerSetting.TEN to stringResource(R.string.timer_10),
                            ),
                            selected = settings.timer,
                            onSelect = { value -> onUpdateSettings { it.copy(timer = value) } },
                        )
                    }
                }
                item(key = SettingsItem.FLASH.name, contentType = "choice") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.FLASH,
                        requester = focusRequesters.getValue(QuickBarButton.FLASH),
                    ) {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.FlashOn,
                            title = stringResource(R.string.setting_flash_title),
                            description = stringResource(R.string.setting_flash_desc),
                            options = listOf(
                                FlashSetting.AUTO to stringResource(R.string.flash_auto),
                                FlashSetting.ON to stringResource(R.string.flash_on),
                                FlashSetting.OFF to stringResource(R.string.flash_off),
                            ),
                            selected = settings.flash,
                            onSelect = { value -> onUpdateSettings { it.copy(flash = value) } },
                        )
                    }
                }
                item(key = SettingsItem.MIRROR_SELFIE.name, contentType = "switch") {
                    SettingsRowCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Cameraswitch,
                            title = stringResource(R.string.setting_mirror_selfie_title),
                            description = stringResource(R.string.setting_mirror_selfie_desc),
                            checked = settings.mirrorSelfie,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(mirrorSelfie = value) } },
                        )
                    }
                }
                item(key = SettingsItem.HDR.name, contentType = "switch") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.HDR,
                        requester = focusRequesters.getValue(QuickBarButton.HDR),
                    ) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.HdrOn,
                            title = stringResource(R.string.setting_hdr_title),
                            description = stringResource(R.string.setting_hdr_desc),
                            checked = settings.hdrEnabled,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(hdrEnabled = value) } },
                        )
                    }
                }
                item(key = SettingsItem.STABILIZATION.name, contentType = "switch") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.STABILIZATION,
                        requester = focusRequesters.getValue(QuickBarButton.STABILIZATION),
                    ) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.CenterFocusStrong,
                            title = stringResource(R.string.setting_stabilization_title),
                            description = stringResource(R.string.setting_stabilization_desc),
                            checked = settings.imageStabilization,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(imageStabilization = value) } },
                        )
                    }
                }
                item(key = SettingsItem.SHUTTER_SOUND.name, contentType = "switch") {
                    SettingsRowCard {
                        SettingsSwitchRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = stringResource(R.string.setting_shutter_sound_title),
                            description = stringResource(R.string.setting_shutter_sound_desc),
                            checked = settings.shutterSound,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(shutterSound = value) } },
                        )
                    }
                }

                item(key = SettingsItem.VIDEO_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_video))
                }
                item(key = SettingsItem.VIDEO_QUALITY.name, contentType = "choice") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.QUALITY,
                        requester = focusRequesters.getValue(QuickBarButton.QUALITY),
                    ) {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.Videocam,
                            title = stringResource(R.string.setting_video_quality_title),
                            description = stringResource(R.string.setting_video_quality_desc),
                            options = listOf(
                                VideoQuality.FHD to stringResource(R.string.quality_fhd),
                                VideoQuality.UHD to stringResource(R.string.quality_uhd),
                            ),
                            selected = settings.videoQuality,
                            onSelect = { value -> onUpdateSettings { it.copy(videoQuality = value) } },
                        )
                    }
                }
                item(key = SettingsItem.RECORD_AUDIO.name, contentType = "switch") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.AUDIO,
                        requester = focusRequesters.getValue(QuickBarButton.AUDIO),
                    ) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Mic,
                            title = stringResource(R.string.setting_record_audio_title),
                            description = stringResource(R.string.setting_record_audio_desc),
                            checked = settings.recordAudio,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(recordAudio = value) } },
                        )
                    }
                }

                item(key = SettingsItem.PRIVACY_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_privacy))
                }
                item(key = SettingsItem.PRIVACY_MODE.name, contentType = "privacy_dropdown") {
                    SettingsRowCard(
                        highlighted = highlighted == QuickBarButton.PRIVACY,
                        requester = focusRequesters.getValue(QuickBarButton.PRIVACY),
                    ) {
                        SettingsPrivacyRow(
                            selected = settings.photoPrivacy,
                            onSelect = ::selectPrivacy,
                        )
                    }
                }

                item(key = SettingsItem.QUICK_BAR_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_quick_bar))
                }
                item(key = SettingsItem.QUICK_BAR_PHOTO.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.AspectRatio,
                            title = stringResource(R.string.quick_bar_photo_title),
                            description = stringResource(R.string.quick_bar_photo_desc),
                            onClick = { onOpenQuickBar(false) },
                            trailingChevron = true,
                        )
                    }
                }
                item(key = SettingsItem.QUICK_BAR_VIDEO.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.Videocam,
                            title = stringResource(R.string.quick_bar_video_title),
                            description = stringResource(R.string.quick_bar_video_desc),
                            onClick = { onOpenQuickBar(true) },
                            trailingChevron = true,
                        )
                    }
                }

                item(key = SettingsItem.ZOOM_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_zoom))
                }
                item(key = SettingsItem.ZOOM_ADAPTIVE.name, contentType = "switch") {
                    SettingsRowCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Straighten,
                            title = stringResource(R.string.setting_zoom_adaptive_title),
                            description = stringResource(R.string.setting_zoom_adaptive_desc),
                            checked = settings.zoomAdaptiveScroll,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(zoomAdaptiveScroll = value) } },
                        )
                    }
                }
                item(key = SettingsItem.ZOOM_SENSITIVITY.name, contentType = "slider") {
                    SettingsRowCard {
                        SettingsSliderRow(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.setting_zoom_sensitivity_title),
                            description = stringResource(R.string.setting_zoom_sensitivity_desc),
                            value = settings.zoomSensitivity,
                            valueLabel = { "${(it * 100).roundToInt()} %" },
                            valueRange = ZOOM_SENSITIVITY_RANGE,
                            onValueChangeFinished = { value -> onUpdateSettings { it.copy(zoomSensitivity = value) } },
                        )
                    }
                }

                item(key = SettingsItem.APPEARANCE_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_appearance))
                }
                item(key = SettingsItem.THEME.name, contentType = "choice") {
                    SettingsRowCard {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.setting_theme_title),
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                                ThemeMode.DARK to stringResource(R.string.theme_dark),
                            ),
                            selected = settings.themeMode,
                            onSelect = { value -> onUpdateSettings { it.copy(themeMode = value) } },
                        )
                    }
                }
                item(key = SettingsItem.DYNAMIC_COLOR.name, contentType = "switch") {
                    SettingsRowCard {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.setting_dynamic_color_title),
                            description = stringResource(R.string.setting_dynamic_color_desc),
                            checked = settings.dynamicColor,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(dynamicColor = value) } },
                        )
                    }
                }

                item(key = SettingsItem.APP_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_app))
                }
                item(key = SettingsItem.APP_NAME.name, contentType = "choice") {
                    SettingsRowCard {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.Badge,
                            title = stringResource(R.string.setting_app_name_title),
                            description = stringResource(R.string.setting_app_name_desc),
                            options = listOf(
                                AppNameOption.PRISM_CAMERA to stringResource(R.string.app_name_prism_camera),
                                AppNameOption.CAMERA to stringResource(R.string.app_name_camera),
                            ),
                            selected = settings.appName,
                            onSelect = { value -> onUpdateSettings { it.copy(appName = value) } },
                        )
                    }
                }
                item(key = SettingsItem.APP_ICON.name, contentType = "choice") {
                    SettingsRowCard {
                        SettingsDropdownRow(
                            icon = Icons.Rounded.Home,
                            title = stringResource(R.string.setting_app_icon_title),
                            description = stringResource(R.string.setting_app_icon_desc),
                            options = listOf(
                                AppIconOption.PRISM to stringResource(R.string.app_icon_prism),
                                AppIconOption.CAMERA to stringResource(R.string.app_icon_camera),
                            ),
                            selected = settings.appIcon,
                            onSelect = { value -> onUpdateSettings { it.copy(appIcon = value) } },
                        )
                    }
                }
                item(key = SettingsItem.DEFAULT_CAMERA.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.PhotoCamera,
                            title = stringResource(R.string.setting_default_camera_title),
                            description = if (DefaultCameraApp.isDefault(context)) {
                                stringResource(R.string.setting_default_camera_active)
                            } else {
                                stringResource(R.string.setting_default_camera_desc)
                            },
                            onClick = {
                                if (DefaultCameraApp.isDefault(context)) {
                                    showMessage(resources.getString(R.string.default_camera_enabled))
                                } else {
                                    val roleIntent = DefaultCameraApp.requestRole(context)
                                    if (roleIntent != null) {
                                        defaultCameraLauncher.launch(roleIntent)
                                    } else {
                                        showDefaultCameraDialog = true
                                    }
                                }
                            },
                            trailingChevron = true,
                        )
                    }
                }

                item(key = SettingsItem.STORAGE_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_storage))
                }
                item(key = SettingsItem.PHOTO_FOLDER.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.Folder,
                            title = stringResource(R.string.setting_photo_folder_title),
                            description = if (photoFolderName != null) {
                                stringResource(R.string.setting_folder_custom, photoFolderName)
                            } else {
                                stringResource(R.string.setting_photo_folder_default)
                            },
                            onClick = { photoFolderLauncher.launch(null) },
                            trailingChevron = true,
                        )
                    }
                }
                item(key = SettingsItem.VIDEO_FOLDER.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.Folder,
                            title = stringResource(R.string.setting_video_folder_title),
                            description = if (videoFolderName != null) {
                                stringResource(R.string.setting_folder_custom, videoFolderName)
                            } else {
                                stringResource(R.string.setting_video_folder_default)
                            },
                            onClick = { videoFolderLauncher.launch(null) },
                            trailingChevron = true,
                        )
                    }
                }
                if (settings.photoFolderUri != null || settings.videoFolderUri != null) {
                    item(key = SettingsItem.RESET_FOLDERS.name, contentType = "action") {
                        SettingsRowCard {
                            SettingsActionRow(
                                icon = Icons.Rounded.RestartAlt,
                                title = stringResource(R.string.setting_folders_reset_title),
                                description = stringResource(R.string.setting_folders_reset_desc),
                                onClick = {
                                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                    listOfNotNull(settings.photoFolderUri, settings.videoFolderUri).forEach { value ->
                                        try {
                                            context.contentResolver.releasePersistableUriPermission(value.toUri(), flags)
                                        } catch (_: SecurityException) {
                                        }
                                    }
                                    onUpdateSettings { it.copy(photoFolderUri = null, videoFolderUri = null) }
                                    showMessage(resources.getString(R.string.folders_reset_done))
                                },
                                trailingChevron = false,
                            )
                        }
                    }
                }

                item(key = SettingsItem.ABOUT_HEADER.name, contentType = "section_header") {
                    SettingsHeader(stringResource(R.string.section_about))
                }
                item(key = SettingsItem.PARITY.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.CompareArrows,
                            title = stringResource(R.string.setting_parity_title),
                            description = stringResource(R.string.setting_parity_desc),
                            onClick = onOpenParity,
                            trailingChevron = true,
                        )
                    }
                }
                item(key = SettingsItem.RESET.name, contentType = "action") {
                    SettingsRowCard {
                        SettingsActionRow(
                            icon = Icons.Rounded.RestartAlt,
                            title = stringResource(R.string.setting_reset_title),
                            description = stringResource(R.string.setting_reset_desc),
                            tint = MaterialTheme.colorScheme.error,
                            titleColor = MaterialTheme.colorScheme.error,
                            onClick = { showResetDialog = true },
                        )
                    }
                }
                item(key = "about_footer", contentType = "footer") {
                    Text(
                        text = stringResource(R.string.setting_about_version, BuildConfig.VERSION_NAME) +
                            "\n" + stringResource(R.string.setting_about_license),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    if (showDefaultCameraDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultCameraDialog = false },
            icon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null) },
            title = { Text(stringResource(R.string.default_camera_dialog_title)) },
            text = { Text(stringResource(R.string.default_camera_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDefaultCameraDialog = false
                        if (!DefaultCameraApp.openSystemSettings(context)) {
                            showMessage(resources.getString(R.string.default_camera_settings_unavailable))
                        }
                    },
                ) {
                    Text(stringResource(R.string.default_camera_open_settings), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefaultCameraDialog = false }) {
                    Text(stringResource(R.string.reset_cancel))
                }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
            title = { Text(stringResource(R.string.reset_dialog_title)) },
            text = { Text(stringResource(R.string.reset_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetSettings()
                        showMessage(resources.getString(R.string.reset_done))
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.reset_confirm), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.reset_cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsHeader(text: String) {
    PrismeSectionHeader(
        text = text,
        modifier = Modifier.padding(top = 12.dp),
    )
}

private fun QuickBarButton.settingsItem(): SettingsItem = when (this) {
    QuickBarButton.RATIO -> SettingsItem.RATIO
    QuickBarButton.FLASH -> SettingsItem.FLASH
    QuickBarButton.TIMER -> SettingsItem.TIMER
    QuickBarButton.HDR -> SettingsItem.HDR
    QuickBarButton.STABILIZATION -> SettingsItem.STABILIZATION
    QuickBarButton.AUDIO -> SettingsItem.RECORD_AUDIO
    QuickBarButton.QUALITY -> SettingsItem.VIDEO_QUALITY
    QuickBarButton.PRIVACY -> SettingsItem.PRIVACY_MODE
}
