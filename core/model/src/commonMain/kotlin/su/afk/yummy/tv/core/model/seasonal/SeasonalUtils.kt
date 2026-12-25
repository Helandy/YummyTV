package su.afk.yummy.tv.core.model.seasonal

/** Праздничная тема для момента [nowMillis]: Хэллоуин 20.10–02.11, Новый год 15.12–20.01. */
expect fun seasonalThemeAt(nowMillis: Long): SeasonalTheme

/**
 * Ключ праздничного периода для момента [nowMillis]: тема и год начала периода (январь относится
 * к декабрьскому периоду прошлого года). Пустая строка вне праздников.
 */
expect fun seasonalAnnouncementKey(nowMillis: Long): String
