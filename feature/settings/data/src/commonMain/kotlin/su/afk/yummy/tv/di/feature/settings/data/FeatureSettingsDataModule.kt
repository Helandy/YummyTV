package su.afk.yummy.tv.di.feature.settings.data

import org.koin.dsl.module
import su.afk.yummy.tv.data.settings.repository.DefaultClientPreferencesRepository
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository

val featureSettingsDataModule = module {
    single<ClientPreferencesRepository> { DefaultClientPreferencesRepository(get(), get()) }
}
