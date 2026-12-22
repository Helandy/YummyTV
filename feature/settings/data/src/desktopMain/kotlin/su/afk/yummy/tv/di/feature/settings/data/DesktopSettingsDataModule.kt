package su.afk.yummy.tv.di.feature.settings.data

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.data.settings.desktop.DesktopTorrServerProbe
import su.afk.yummy.tv.data.settings.desktop.createDesktopSettings
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository
import su.afk.yummy.tv.domain.settings.repository.TorrServerProbeRepository

fun desktopSettingsDataModule(env: (String) -> String?) = module {
    includes(featureSettingsDataModule)
    single<TorrServerProbeRepository> { DesktopTorrServerProbe() }
    single<ClientSettingsRepository> {
        createDesktopSettings(
            dataStore = get(),
            scope = get(named("IoApplicationScope")),
            preferences = get(),
            secretStore = get(),
            env = env,
        )
    }
}
