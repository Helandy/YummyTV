package su.afk.yummy.tv.di.feature.settings.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.settings.desktop.createDesktopSettings
import su.afk.yummy.tv.domain.settings.repository.ClientSettingsRepository

fun desktopSettingsDataModule(env: (String) -> String?) = module {
    single<ClientSettingsRepository> {
        createDesktopSettings(
            dataStore = get(),
            appearanceStore = get(),
            yaniAccountStore = get(),
            secretStore = get(),
            env = env,
        )
    }
}
