package su.afk.yummy.tv.feature.settings.navigator

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object SettingsDestination : NavKey

@Serializable
data object SettingsLibraryTabOrderDestination : NavKey

@Serializable
data object SettingsHomeBlocksDestination : NavKey

@Serializable
data object SettingsDetailsSectionsDestination : NavKey

@Serializable
data class SettingsCategoryDestination(val category: SettingsCategory) : NavKey
