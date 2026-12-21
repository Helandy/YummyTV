package su.afk.yummy.tv.feature.main.ui.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_amoled
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_dark
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_light
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_system

internal fun String.toThemeStringRes(): StringResource = when (this) {
    "themeDark" -> Res.string.desktop_theme_dark
    "themeAmoled" -> Res.string.desktop_theme_amoled
    "themeLight" -> Res.string.desktop_theme_light
    else -> Res.string.desktop_theme_system
}
