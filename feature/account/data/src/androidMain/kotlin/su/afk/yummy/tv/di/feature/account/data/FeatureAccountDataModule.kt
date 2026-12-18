package su.afk.yummy.tv.di.feature.account.data

import io.ktor.client.HttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.di.AccountDataModule
import su.afk.yummy.tv.data.account.localauth.LocalAuthServer
import su.afk.yummy.tv.data.account.localauth.NsdAdvertiser
import su.afk.yummy.tv.data.account.localauth.NsdDeviceDiscovery
import su.afk.yummy.tv.data.account.localauth.SessionTransferClient
import su.afk.yummy.tv.data.account.repository.createAndroidLocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

val featureAccountDataModule = module {
    factory { LocalAuthServer(json = get(), accountRepository = get()) }
    factory { NsdAdvertiser(context = get()) }
    factory { NsdDeviceDiscovery(context = get()) }
    factory { SessionTransferClient(httpClient = get(named("LocalAuthHttpClient"))) }
    factory { createAndroidLocalAuthRepository(server = get(), advertiser = get(), discovery = get(), transferClient = get()) }
    includes(featureAccountCommonDataModule)
    single<AuthTokenBackup> { AccountDataModule.provideAuthTokenBackup(context = get(), analyticsTracker = get()) }
    single<PasskeyRepository> { AccountDataModule.providePasskeyRepository(api = get(), accountRepository = get()) }
    single<HttpClient>(named("LocalAuthHttpClient")) { AccountDataModule.provideLocalAuthHttpClient(json = get()) }
    single<LocalAuthRepository> { AccountDataModule.provideLocalAuthRepository(
            server = get(),
            advertiser = get(),
            discovery = get(),
            transferClient = get(),
        ) }
}
