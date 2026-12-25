package su.afk.yummy.tv.feature.player.ui.mobile.model

/** Страницы единого меню настроек мобильного плеера; [Root] — главный список. */
internal enum class MobilePlayerSettingsPage {
    Root,
    Quality,
    Speed,
    Subtitles,
    OpenSubtitles,
    AudioTrack,
    SleepTimer,
    Resize,
    Display,

    /** Выбор режима улучшения видео. */
    VideoEnhancement,
    CastAndPip,
}
