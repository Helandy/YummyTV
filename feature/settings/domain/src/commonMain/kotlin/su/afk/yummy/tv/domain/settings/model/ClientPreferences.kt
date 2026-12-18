package su.afk.yummy.tv.domain.settings.model

import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage

/** Настройки, доступные в обоих клиентах. */
data class ClientPreferences(
    val palette: AppTheme,
    val background: BackgroundStyle,
    val language: YaniContentLanguage,
)
