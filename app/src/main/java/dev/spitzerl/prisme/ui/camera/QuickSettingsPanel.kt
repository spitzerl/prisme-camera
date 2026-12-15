package dev.spitzerl.prisme.ui.camera

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.settings.AppSettings
import dev.spitzerl.prisme.settings.FlashSetting
import dev.spitzerl.prisme.settings.PhotoPrivacy
import dev.spitzerl.prisme.settings.TimerSetting
import dev.spitzerl.prisme.settings.photoPrivacy
import dev.spitzerl.prisme.ui.components.labelRes

/**
 * Quick photo settings, opened from the top-left button. Tapping a row changes
 * its value; the last row opens the full settings screen.
 */
@Composable
internal fun QuickSettingsPanel(
    settings: AppSettings,
    onCycleRatio: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCyclePrivacy: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleShutterSound: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val privacy = settings.photoPrivacy
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(role = Role.Button, onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CameraGlassStrong,
            border = BorderStroke(1.dp, CameraStroke),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 84.dp, start = 14.dp, end = 14.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    text = stringResource(R.string.quick_settings_title),
                    color = CameraWhite,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                QuickRow(
                    icon = Icons.Rounded.AspectRatio,
                    title = stringResource(R.string.setting_ratio_title),
                    value = stringResource(settings.photoRatio.labelRes()),
                    active = true,
                    onClick = onCycleRatio,
                )
                QuickRow(
                    icon = settings.flash.icon(),
                    title = stringResource(R.string.setting_flash_title),
                    value = settings.flash.label(),
                    active = settings.flash != FlashSetting.AUTO,
                    onClick = onCycleFlash,
                )
                QuickRow(
                    icon = Icons.Rounded.Timer,
                    title = stringResource(R.string.setting_timer_title),
                    value = settings.timer.label(),
                    active = settings.timer != TimerSetting.OFF,
                    onClick = onCycleTimer,
                )
                QuickRow(
                    icon = privacy.icon(),
                    title = stringResource(R.string.quick_privacy_title),
                    value = privacy.label(),
                    active = privacy != PhotoPrivacy.ANONYMOUS,
                    onClick = onCyclePrivacy,
                )
                QuickRow(
                    icon = Icons.Rounded.GridOn,
                    title = stringResource(R.string.setting_grid_title),
                    value = stringResource(if (settings.gridEnabled) R.string.state_on else R.string.state_off),
                    active = settings.gridEnabled,
                    onClick = onToggleGrid,
                )
                QuickRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.setting_shutter_sound_title),
                    value = stringResource(if (settings.shutterSound) R.string.state_on else R.string.state_off),
                    active = settings.shutterSound,
                    onClick = onToggleShutterSound,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button, onClick = onOpenFullSettings)
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.quick_settings_all),
                        color = CameraWhite,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = CameraWhite.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickRow(
    icon: ImageVector,
    title: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (active) CameraWhite else CameraGlass,
        label = "quickRowBackground",
    )
    val tint by animateColorAsState(
        targetValue = if (active) Color(0xFF0B0F0D) else CameraWhite,
        label = "quickRowTint",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = CameraWhite.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = value,
                color = CameraWhite,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(background)
                .semantics { contentDescription = "$title : $value" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
