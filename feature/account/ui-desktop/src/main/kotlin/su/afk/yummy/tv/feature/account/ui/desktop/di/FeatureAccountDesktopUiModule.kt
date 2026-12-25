package su.afk.yummy.tv.feature.account.ui.desktop.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.account.IDesktopAccountEntry
import su.afk.yummy.tv.feature.account.ui.desktop.navigator.AccountDesktopNavRegistrar

val featureAccountDesktopUiModule = module {
    factory { AccountDesktopNavRegistrar() }
    factory<IDesktopAccountEntry> { get<AccountDesktopNavRegistrar>() }
}
