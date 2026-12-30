package dev.spitzerl.prisme.settings

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Best-effort default camera integration. Stock Android 11+ reserves capture
 * intents to pre-installed camera apps and exposes no public camera role, but
 * some distributions expose a camera role; in that case it can be requested.
 * Otherwise we send the user to the system Default apps screen.
 */
object DefaultCameraApp {
    private const val CAMERA_ROLE = "android.app.role.CAMERA"

    private fun roleManager(context: Context): RoleManager? =
        context.getSystemService(RoleManager::class.java)

    fun isRoleAvailable(context: Context): Boolean =
        roleManager(context)?.isRoleAvailable(CAMERA_ROLE) == true

    fun isDefault(context: Context): Boolean =
        roleManager(context)?.isRoleHeld(CAMERA_ROLE) == true

    fun requestRole(context: Context): Intent? {
        val manager = roleManager(context) ?: return null
        if (!manager.isRoleAvailable(CAMERA_ROLE)) return null
        return manager.createRequestRoleIntent(CAMERA_ROLE)
    }

    fun openSystemSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null),
            ),
        )
        val intent = candidates.firstOrNull {
            it.resolveActivity(context.packageManager) != null
        } ?: return false
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
