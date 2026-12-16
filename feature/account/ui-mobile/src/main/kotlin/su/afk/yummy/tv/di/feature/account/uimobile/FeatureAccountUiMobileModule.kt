package su.afk.yummy.tv.di.feature.account.uimobile

import org.koin.dsl.module
import su.afk.yummy.tv.feature.account.IMobileAccountEntry
import su.afk.yummy.tv.feature.account.mobile.navigator.AccountNavRegistrar

val featureAccountUiMobileModule = module {
    factory { AccountNavRegistrar() }
    factory<IMobileAccountEntry> { get<AccountNavRegistrar>() }
}
