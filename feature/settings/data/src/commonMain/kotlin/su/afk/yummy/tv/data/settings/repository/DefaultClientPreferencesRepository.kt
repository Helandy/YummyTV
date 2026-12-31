package su.afk.yummy.tv.data.settings.repository

import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.model.settings.AppTheme
import su.afk.yummy.tv.core.model.settings.BackgroundStyle
import su.afk.yummy.tv.core.model.settings.YaniContentLanguage
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.domain.settings.model.ClientPreferences
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository

class DefaultClientPreferencesRepository(
    private val appearance: AppearanceSettingsStore,
    private val account: YaniAccountSettingsStore,
) : ClientPreferencesRepository {
    override val changes = combine(
        appearance.appTheme,
        appearance.backgroundStyle,
        account.yaniContentLanguage,
        ::ClientPreferences,
    ).distinctUntilChanged()

    override suspend fun read() = changes.first()

    override suspend fun update(
        palette: AppTheme?,
        background: BackgroundStyle?,
        language: YaniContentLanguage?,
    ) {
        palette?.let { appearance.setAppTheme(it) }
        background?.let { appearance.setBackgroundStyle(it) }
        language?.let { account.setYaniContentLanguage(it) }
    }
}
