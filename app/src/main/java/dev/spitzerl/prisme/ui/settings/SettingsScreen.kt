@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package dev.spitzerl.prisme.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.spitzerl.prisme.BuildConfig
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.data.DocumentTreeStorage
import dev.spitzerl.prisme.settings.AppIconOption
import dev.spitzerl.prisme.settings.AppNameOption
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.ZOOM_SENSITIVITY_RANGE
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.MetadataMode
import dev.spitzerl.prisme.settings.PhotoRatio
import dev.spitzerl.prisme.settings.ThemeMode
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.settings.VideoQuality
import dev.spitzerl.prisme.ui.components.PrismeMark
import dev.spitzerl.prisme.ui.components.PrismeSectionCard
import dev.spitzerl.prisme.ui.components.SecondaryScreenHeader
import dev.spitzerl.prisme.ui.components.labelRes
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit,
    onOpenParity: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showResetDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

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
            onUpdateSettings { it.copy(saveLocation = true) }
        } else {
            onUpdateSettings { it.copy(saveLocation = false) }
            showMessage(resources.getString(R.string.location_denied))
        }
    }

    fun requestLocationOrEnable() {
        if (settings.metadataMode != MetadataMode.EXPERT) return
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            onUpdateSettings { it.copy(saveLocation = true) }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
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
        settings.photoFolderUri?.let { DocumentTreeStorage.folderName(context, Uri.parse(it)) }
    }
    val videoFolderName = remember(settings.videoFolderUri) {
        settings.videoFolderUri?.let { DocumentTreeStorage.folderName(context, Uri.parse(it)) }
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
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                item { PrivacyStatusCard(settings) }

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_capture)) {
                        SettingsChoiceRow(
                            icon = Icons.Rounded.AspectRatio,
                            title = stringResource(R.string.setting_ratio_title),
                            description = stringResource(R.string.setting_ratio_desc),
                            options = PhotoRatio.entries.map { ratio ->
                                ratio to stringResource(ratio.labelRes())
                            },
                            selected = settings.photoRatio,
                            onSelect = { value -> onUpdateSettings { it.copy(photoRatio = value) } },
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.GridOn,
                            title = stringResource(R.string.setting_grid_title),
                            description = stringResource(R.string.setting_grid_desc),
                            checked = settings.gridEnabled,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(gridEnabled = value) } },
                        )
                        SettingsDivider()
                        SettingsChoiceRow(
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
                        SettingsDivider()
                        SettingsChoiceRow(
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
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.HdrOn,
                            title = stringResource(R.string.setting_hdr_title),
                            description = stringResource(R.string.setting_hdr_desc),
                            checked = settings.hdrEnabled,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(hdrEnabled = value) } },
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.CenterFocusStrong,
                            title = stringResource(R.string.setting_stabilization_title),
                            description = stringResource(R.string.setting_stabilization_desc),
                            checked = settings.imageStabilization,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(imageStabilization = value) } },
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = stringResource(R.string.setting_shutter_sound_title),
                            description = stringResource(R.string.setting_shutter_sound_desc),
                            checked = settings.shutterSound,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(shutterSound = value) } },
                        )
                    }
                }

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_zoom)) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Straighten,
                            title = stringResource(R.string.setting_zoom_adaptive_title),
                            description = stringResource(R.string.setting_zoom_adaptive_desc),
                            checked = settings.zoomAdaptiveScroll,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(zoomAdaptiveScroll = value) } },
                        )
                        SettingsDivider()
                        SettingsSliderRow(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.setting_zoom_sensitivity_title),
                            description = stringResource(R.string.setting_zoom_sensitivity_desc),
                            value = settings.zoomSensitivity,
                            valueLabel = "${(settings.zoomSensitivity * 100).roundToInt()} %",
                            valueRange = ZOOM_SENSITIVITY_RANGE,
                            onValueChangeFinished = { value -> onUpdateSettings { it.copy(zoomSensitivity = value) } },
                        )
                    }
                }

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_video)) {
                        SettingsChoiceRow(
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
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Mic,
                            title = stringResource(R.string.setting_record_audio_title),
                            description = stringResource(R.string.setting_record_audio_desc),
                            checked = settings.recordAudio,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(recordAudio = value) } },
                        )
                    }
                }

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_privacy)) {
                        SettingsChoiceRow(
                            icon = if (settings.metadataMode == MetadataMode.STRICT) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            title = stringResource(R.string.setting_metadata_title),
                            description = stringResource(R.string.setting_metadata_desc),
                            options = listOf(
                                MetadataMode.STRICT to stringResource(R.string.metadata_strict),
                                MetadataMode.EXPERT to stringResource(R.string.metadata_expert),
                            ),
                            selected = settings.metadataMode,
                            onSelect = { value ->
                                onUpdateSettings { current ->
                                    if (value == MetadataMode.STRICT) {
                                        current.copy(metadataMode = value, saveLocation = false)
                                    } else {
                                        current.copy(metadataMode = value)
                                    }
                                }
                            },
                        )
                        AnimatedContent(
                            targetState = settings.metadataMode == MetadataMode.STRICT,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "metadataExplainer",
                        ) { strict ->
                            Text(
                                text = stringResource(
                                    if (strict) R.string.metadata_strict_explainer else R.string.metadata_expert_explainer,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 50.dp, end = 4.dp, bottom = 12.dp),
                            )
                        }
                        SettingsDivider()
                        val expert = settings.metadataMode == MetadataMode.EXPERT
                        SettingsSwitchRow(
                            icon = if (settings.effectiveLocationEnabled) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                            title = stringResource(R.string.setting_location_title),
                            description = stringResource(
                                if (expert) R.string.setting_location_desc else R.string.setting_location_locked,
                            ),
                            checked = settings.effectiveLocationEnabled,
                            enabled = expert,
                            onCheckedChange = { value ->
                                if (value) requestLocationOrEnable() else onUpdateSettings { it.copy(saveLocation = false) }
                            },
                        )
                        SettingsDivider()
                        SettingsInfoRow(
                            icon = Icons.Rounded.Movie,
                            title = stringResource(R.string.setting_video_meta_title),
                            description = stringResource(R.string.setting_video_meta_desc),
                            badge = stringResource(R.string.setting_video_meta_badge),
                        )
                        SettingsDivider()
                        SettingsInfoRow(
                            icon = Icons.Rounded.WifiOff,
                            title = stringResource(R.string.setting_no_network_title),
                            description = stringResource(R.string.setting_no_network_desc),
                        )
                    }
                }

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_app)) {
                        SettingsChoiceRow(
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
                        SettingsDivider()
                        SettingsChoiceRow(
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

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_storage)) {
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
                        SettingsDivider()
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
                        if (settings.photoFolderUri != null || settings.videoFolderUri != null) {
                            SettingsDivider()
                            SettingsActionRow(
                                icon = Icons.Rounded.RestartAlt,
                                title = stringResource(R.string.setting_folders_reset_title),
                                description = stringResource(R.string.setting_folders_reset_desc),
                                onClick = {
                                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                    listOfNotNull(settings.photoFolderUri, settings.videoFolderUri).forEach { value ->
                                        runCatching {
                                            context.contentResolver.releasePersistableUriPermission(Uri.parse(value), flags)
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

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_appearance)) {
                        SettingsChoiceRow(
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
                        SettingsDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.ColorLens,
                            title = stringResource(R.string.setting_dynamic_color_title),
                            description = stringResource(R.string.setting_dynamic_color_desc),
                            checked = settings.dynamicColor,
                            onCheckedChange = { value -> onUpdateSettings { it.copy(dynamicColor = value) } },
                        )
                    }
                }

                item {
                    PrismeSectionCard(title = stringResource(R.string.section_about)) {
                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Rounded.CompareArrows,
                            title = stringResource(R.string.setting_parity_title),
                            description = stringResource(R.string.setting_parity_desc),
                            onClick = onOpenParity,
                            trailingChevron = true,
                        )
                        SettingsDivider()
                        SettingsInfoRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.setting_about_version, BuildConfig.VERSION_NAME),
                            description = stringResource(R.string.setting_about_license),
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Rounded.RestartAlt,
                            title = stringResource(R.string.setting_reset_title),
                            description = stringResource(R.string.setting_reset_desc),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showResetDialog = true },
                        )
                    }
                }
            }
        }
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
private fun PrivacyStatusCard(settings: AppSettings) {
    val strict = settings.metadataMode == MetadataMode.STRICT
    val location = settings.effectiveLocationEnabled
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_status_title).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                PrismeMark(
                    modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(18.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusChip(
                    icon = if (strict) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    label = stringResource(
                        if (strict) R.string.status_metadata_stripped else R.string.status_metadata_kept,
                    ),
                )
                StatusChip(
                    icon = if (location) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                    label = stringResource(if (location) R.string.status_location_on else R.string.status_location_off),
                )
                StatusChip(icon = Icons.Rounded.WifiOff, label = stringResource(R.string.status_no_network))
            }
        }
    }
}

@Composable
private fun StatusChip(icon: ImageVector, label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.11f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SettingsIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun SettingsSliderRow(
    icon: ImageVector,
    title: String,
    description: String,
    value: Float,
    valueLabel: String,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: (Float) -> Unit,
) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIcon(icon)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onValueChangeFinished(local) },
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon, tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun <T> SettingsChoiceRow(
    icon: ImageVector,
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    description: String? = null,
) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            SettingsIcon(icon)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    options.forEach { (value, label) ->
                        ChoicePill(
                            label = label,
                            selected = value == selected,
                            onClick = { onSelect(value) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "pillBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "pillForeground",
    )
    Surface(
        shape = CircleShape,
        color = background,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = foreground,
            )
        }
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    description: String,
    badge: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (badge != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
    trailingChevron: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon, tint = tint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = tint)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (trailingChevron) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
