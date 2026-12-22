package org.fossify.messages.helpers

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.getAppIconColors
import org.fossify.commons.helpers.appIconColorStrings
import org.fossify.messages.R
import org.fossify.messages.activities.SplashActivity
import org.fossify.commons.R as CommonsR

/**
 * The icon's color as the app shows it. An install that never picked one still holds the old
 * default green, whose launcher alias (".Green") now draws Kibaru's ochre: show the ochre.
 */
fun Context.shownAppIconColor(): Int {
    val color = baseConfig.appIconColor
    return if (color == getColor(CommonsR.color.md_green_900)) getColor(R.color.kibaru_ochre) else color
}

/**
 * Shows the launcher icon of [color], one of [getAppIconColors]. Commons names the launcher aliases
 * after the application id, but in this fork they keep the code's own package: done here with the
 * real class names. The new alias is enabled before the others are disabled, so the app always has
 * an icon.
 */
fun Context.applyAppIconColor(color: Int) {
    val index = getAppIconColors().indexOf(color)
    if (index < 0) {
        return
    }

    val aliases = appIconColorStrings.map { ComponentName(packageName, SplashActivity::class.java.name + it) }
    val chosen = aliases[index]
    packageManager.setComponentEnabledSetting(
        chosen, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP
    )
    aliases.filter { it != chosen }.forEach { alias ->
        packageManager.setComponentEnabledSetting(
            alias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP
        )
    }
    baseConfig.lastIconColor = color
}
