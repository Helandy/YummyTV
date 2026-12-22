package su.afk.yummy.tv.feature.account.ui.mobile.di

import org.koin.dsl.module
import su.afk.yummy.tv.feature.account.IMobileAccountEntry
import su.afk.yummy.tv.feature.account.ui.mobile.navigator.AccountNavRegistrar

val featureAccountUiMobileModule = module {
    factory { AccountNavRegistrar() }
    factory<IMobileAccountEntry> { get<AccountNavRegistrar>() }
}
