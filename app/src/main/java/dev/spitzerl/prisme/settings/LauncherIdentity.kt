package dev.spitzerl.prisme.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import dev.spitzerl.prisme.MainActivity

/**
 * Switches the launcher label and icon by enabling one of the four
 * activity-alias entries declared in the manifest (name × icon).
 */
object LauncherIdentity {
    private const val ALIAS_PRISM_CAMERA_PRISM = "PrismCameraPrismIcon"
    private const val ALIAS_PRISM_CAMERA_CAMERA = "PrismCameraCameraIcon"
    private const val ALIAS_CAMERA_PRISM = "CameraPrismIcon"
    private const val ALIAS_CAMERA_CAMERA = "CameraCameraIcon"

    private val allAliases = listOf(
        ALIAS_PRISM_CAMERA_PRISM,
        ALIAS_PRISM_CAMERA_CAMERA,
        ALIAS_CAMERA_PRISM,
        ALIAS_CAMERA_CAMERA,
    )

    fun aliasFor(name: AppNameOption, icon: AppIconOption): String = when (name) {
        AppNameOption.PRISM_CAMERA -> when (icon) {
            AppIconOption.PRISM -> ALIAS_PRISM_CAMERA_PRISM
            AppIconOption.CAMERA -> ALIAS_PRISM_CAMERA_CAMERA
        }

        AppNameOption.CAMERA -> when (icon) {
            AppIconOption.PRISM -> ALIAS_CAMERA_PRISM
            AppIconOption.CAMERA -> ALIAS_CAMERA_CAMERA
        }
    }

    fun apply(context: Context, name: AppNameOption, icon: AppIconOption) {
        val packageManager = context.packageManager
        val desiredAlias = aliasFor(name, icon)
        val classPrefix = MainActivity::class.java.packageName
        val components = allAliases.associateWith { alias ->
            ComponentName(context.packageName, "$classPrefix.$alias")
        }
        val desiredComponent = components.getValue(desiredAlias)
        val desiredState = packageManager.getComponentEnabledSetting(desiredComponent)
        val othersDisabled = components
            .filterKeys { it != desiredAlias }
            .values
            .all { component ->
                packageManager.getComponentEnabledSetting(component) ==
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
        if (desiredState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED && othersDisabled) return

        packageManager.setComponentEnabledSetting(
            desiredComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        components
            .filterKeys { it != desiredAlias }
            .values
            .forEach { component ->
                packageManager.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
    }
}
