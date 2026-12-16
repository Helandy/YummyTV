package su.afk.yummy.tv.core.model.settings

import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme

data class MainSettingsSnapshot(
    val appTheme: AppTheme,
    val backgroundStyle: BackgroundStyle,
    val navTransitionStyle: NavTransitionStyle = NavTransitionStyle.FADE_SCALE,
    val mobileNavigationBarStyle: MobileNavigationBarStyle = MobileNavigationBarStyle.STANDARD,
    val posterCardSize: PosterCardSize,
    val yaniNickname: String,
    val yaniAvatarUrl: String,
    val yaniUnreadNotificationsCount: Int,
    val seasonalDecorationsEnabled: Boolean = true,
    val seasonalThemeOverride: SeasonalTheme? = null,
    /** Ключ праздничного периода, о котором пользователю уже сообщили (см. `seasonalAnnouncementKey`). */
    val seasonalAnnouncedKey: String = "",
)
