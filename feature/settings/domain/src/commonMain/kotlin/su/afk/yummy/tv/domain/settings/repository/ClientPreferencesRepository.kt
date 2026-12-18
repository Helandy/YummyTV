package su.afk.yummy.tv.domain.settings.repository

import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.domain.settings.model.ClientPreferences

interface ClientPreferencesRepository {
    suspend fun read(): ClientPreferences
    suspend fun update(
        palette: AppTheme? = null,
        background: BackgroundStyle? = null,
        language: YaniContentLanguage? = null,
    )
}
