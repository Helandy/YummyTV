package su.afk.yummy.tv.feature.account.ui.tv.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.account.ITvAccountEntry
import su.afk.yummy.tv.feature.account.ui.tv.navigator.AccountNavRegistrar

val featureAccountUiTvModule = module {
    factory { AccountNavRegistrar() }
    factory<ITvAccountEntry> { get<AccountNavRegistrar>() }
}
