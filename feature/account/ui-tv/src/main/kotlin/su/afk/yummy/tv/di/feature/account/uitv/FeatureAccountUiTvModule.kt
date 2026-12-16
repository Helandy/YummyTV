package su.afk.yummy.tv.di.feature.account.uitv

import org.koin.dsl.module
import su.afk.yummy.tv.feature.account.ITvAccountEntry
import su.afk.yummy.tv.feature.account.tv.navigator.AccountNavRegistrar

val featureAccountUiTvModule = module {
    factory { AccountNavRegistrar() }
    factory<ITvAccountEntry> { get<AccountNavRegistrar>() }
}
