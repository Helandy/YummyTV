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
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.repository.createAndroidLocalAuthRepository
import su.afk.yummy.tv.data.account.repository.delegate.AccountProfileCacheDelegate
import su.afk.yummy.tv.data.account.repository.delegate.AccountSessionsDelegate
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository
import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository
import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository
import su.afk.yummy.tv.domain.account.repository.UserDirectoryRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileRepository
import su.afk.yummy.tv.domain.account.repository.UserStatsRepository
import su.afk.yummy.tv.domain.account.repository.VideoSubscriptionRepository
import su.afk.yummy.tv.domain.account.repository.VideoWatchesRepository

val featureAccountDataModule = module {
    factory { LocalAuthServer(json = get(), accountRepository = get()) }
    factory { NsdAdvertiser(context = get()) }
    factory { NsdDeviceDiscovery(context = get()) }
    factory { SessionTransferClient(httpClient = get(named("LocalAuthHttpClient"))) }
    factory { createAndroidLocalAuthRepository(server = get(), advertiser = get(), discovery = get(), transferClient = get()) }
    single { AccountProfileCacheDelegate(
            api = get(),
            settingsStore = get(),
            accountStorage = get(),
            analyticsTracker = get(),
        ) }
    single { AccountSessionsDelegate(
            api = get(),
            settingsStore = get(),
            yaniAuthPreferences = get(),
            accountStorage = get(),
            documentCache = get(),
            animeStorage = get(),
            authTokenBackup = get(),
            pendingMutationFlusher = get(),
            profileCache = get(),
        ) }
    single<YaniAccountApi> { AccountDataModule.provideYaniAccountApi(
            clientProvider = get(),
            analyticsTracker = get(),
            appClock = get(),
        ) }
    single<AccountMutationErrorRepository> { AccountDataModule.provideAccountMutationErrorNotifier() }
    single<AuthTokenBackup> { AccountDataModule.provideAuthTokenBackup(context = get(), analyticsTracker = get()) }
    single<AccountRepository> { AccountDataModule.provideAccountRepository(
            api = get(),
            settingsStore = get(),
            yaniAuthPreferences = get(),
            accountStorage = get(),
            analyticsTracker = get(),
            authTokenBackup = get(),
            profileCache = get(),
            sessionsDelegate = get(),
        ) }
    single<UserListsRepository> { AccountDataModule.provideUserListsRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<VideoWatchesRepository> { AccountDataModule.provideVideoWatchesRepository(api = get()) }
    single<AnimeExtrasRepository> { AccountDataModule.provideAnimeExtrasRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<VideoSubscriptionRepository> { AccountDataModule.provideVideoSubscriptionRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<UserStatsRepository> { AccountDataModule.provideUserStatsRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<UserProfileRepository> { AccountDataModule.provideUserProfileRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<UserProfileContentRepository> { AccountDataModule.provideUserProfileContentRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<ProfileNotificationsRepository> { AccountDataModule.provideProfileNotificationsRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<UserDirectoryRepository> { AccountDataModule.provideUserDirectoryRepository(
            api = get(),
            accountStorage = get(),
            settingsStore = get(),
        ) }
    single<ProfileSettingsRepository> { AccountDataModule.provideProfileSettingsRepository(
            api = get(),
            accountRepository = get(),
            yaniAuthPreferences = get(),
            authTokenBackup = get(),
        ) }
    single<PasskeyRepository> { AccountDataModule.providePasskeyRepository(api = get(), accountRepository = get()) }
    single<HttpClient>(named("LocalAuthHttpClient")) { AccountDataModule.provideLocalAuthHttpClient(json = get()) }
    single<LocalAuthRepository> { AccountDataModule.provideLocalAuthRepository(
            server = get(),
            advertiser = get(),
            discovery = get(),
            transferClient = get(),
        ) }
}
