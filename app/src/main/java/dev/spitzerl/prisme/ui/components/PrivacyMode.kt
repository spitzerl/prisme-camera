package dev.spitzerl.prisme.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import dev.spitzerl.prisme.R
import dev.spitzerl.prisme.settings.PhotoPrivacy

/** Manifest permissions requested only when the user picks Expert + position. */
internal val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

internal fun Context.hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any { permission ->
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}

internal fun PhotoPrivacy.icon(): ImageVector = when (this) {
    PhotoPrivacy.ANONYMOUS -> Icons.Rounded.Lock
    PhotoPrivacy.DEVICE -> Icons.Rounded.LockOpen
    PhotoPrivacy.DEVICE_LOCATION -> Icons.Rounded.LocationOn
}

/** Short label used on the compact viewfinder button and dropdown trigger. */
@Composable
internal fun PhotoPrivacy.label(): String = stringResource(
    when (this) {
        PhotoPrivacy.ANONYMOUS -> R.string.privacy_strict
        PhotoPrivacy.DEVICE -> R.string.privacy_expert
        PhotoPrivacy.DEVICE_LOCATION -> R.string.privacy_location_short
    },
)

/** Full label used in menus and accessibility descriptions. */
@Composable
internal fun PhotoPrivacy.title(): String = stringResource(
    when (this) {
        PhotoPrivacy.ANONYMOUS -> R.string.privacy_strict
        PhotoPrivacy.DEVICE -> R.string.privacy_expert
        PhotoPrivacy.DEVICE_LOCATION -> R.string.privacy_location_title
    },
)

@Composable
internal fun PhotoPrivacy.summary(): String = stringResource(
    when (this) {
        PhotoPrivacy.ANONYMOUS -> R.string.privacy_strict_summary
        PhotoPrivacy.DEVICE -> R.string.privacy_expert_summary
        PhotoPrivacy.DEVICE_LOCATION -> R.string.privacy_location_summary
    },
)

@Composable
internal fun PhotoPrivacy.detail(): String = stringResource(
    when (this) {
        PhotoPrivacy.ANONYMOUS -> R.string.privacy_strict_detail
        PhotoPrivacy.DEVICE -> R.string.privacy_expert_detail
        PhotoPrivacy.DEVICE_LOCATION -> R.string.privacy_location_detail
    },
)

internal fun PhotoPrivacy.confirmationRes(): Int = when (this) {
    PhotoPrivacy.ANONYMOUS -> R.string.privacy_changed_strict
    PhotoPrivacy.DEVICE -> R.string.privacy_changed_expert
    PhotoPrivacy.DEVICE_LOCATION -> R.string.privacy_changed_location
}
