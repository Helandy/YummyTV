package su.afk.yummy.tv.feature.settings.di

import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.settings.ClientSettingsViewModel
import su.afk.yummy.tv.feature.settings.ReleaseHistoryViewModel
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

fun clientSettingsPresentationModule() = module {
    factory { (destination: UpdateDestination) ->
        val nav = get<INavigationManager>()
        ReleaseHistoryViewModel(destination, nav::back, get(named("appVersionName")), get(), get(), get())
    }
    factory { ClientSettingsViewModel(get()) }
}
