package su.afk.yummy.tv.feature.settings.ui.desktop.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_amoled
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_dark
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_light
import su.afk.yummy.tv.core.designsystem.desktop.desktop_theme_system
import su.afk.yummy.tv.core.designsystem.desktop.settings_lang_en
import su.afk.yummy.tv.core.designsystem.desktop.settings_lang_ru
import su.afk.yummy.tv.core.designsystem.desktop.settings_lang_uk
import su.afk.yummy.tv.core.designsystem.desktop.settings_quality_big
import su.afk.yummy.tv.core.designsystem.desktop.settings_quality_medium
import su.afk.yummy.tv.core.designsystem.desktop.settings_quality_small

internal fun themeLabelRes(option: String): StringResource = when (option) {
    "themeLight" -> DesktopRes.string.desktop_theme_light
    "themeDark" -> DesktopRes.string.desktop_theme_dark
    "themeAmoled" -> DesktopRes.string.desktop_theme_amoled
    else -> DesktopRes.string.desktop_theme_system
}

internal fun qualityLabelRes(option: String): StringResource = when (option) {
    "small" -> DesktopRes.string.settings_quality_small
    "medium" -> DesktopRes.string.settings_quality_medium
    else -> DesktopRes.string.settings_quality_big
}

internal fun languageLabelRes(option: String): StringResource = when (option) {
    "en" -> DesktopRes.string.settings_lang_en
    "uk" -> DesktopRes.string.settings_lang_uk
    else -> DesktopRes.string.settings_lang_ru
}
