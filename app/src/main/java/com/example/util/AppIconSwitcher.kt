package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.AppIconStyle

/**
 * Switches the active home-screen launcher icon using manifest activity aliases
 * without restarting the running app process.
 */
object AppIconSwitcher {

    private val aliasMap = mapOf(
        AppIconStyle.OBSIDIAN_GOLD to "com.example.LauncherObsidian",
        AppIconStyle.IVORY_GOLD to "com.example.LauncherIvory",
        AppIconStyle.ELECTRIC_VIOLET to "com.example.LauncherViolet"
    )

    fun apply(context: Context, style: AppIconStyle) {
        val pm = context.packageManager
        aliasMap.forEach { (candidateStyle, className) ->
            val targetState = if (candidateStyle == style) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(context, className),
                    targetState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
