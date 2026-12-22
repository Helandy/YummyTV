package su.afk.yummy.tv.feature.settings.navigator

import kotlinx.serialization.Serializable

/** Категории мобильных настроек: у каждой свой экран, чтобы не листать один длинный список. */
@Serializable
enum class SettingsCategory {
    GENERAL,
    APPEARANCE,
    PLAYER,
    PLAYBACK,
    WATCH_PROGRESS,
    NOTIFICATIONS,
    SUBTITLES,
    STORAGE,
    TORRENT,
    API,
    ABOUT,
}
