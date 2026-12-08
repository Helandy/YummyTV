package su.afk.yummy.tv.data.account.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.network.NetworkTimeouts
import su.afk.yummy.tv.core.network.yani.YaniHttpClientProvider
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.api.YaniAuthPreferences
import su.afk.yummy.tv.core.storage.account.AccountStorage
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.backup.BlockStoreAuthTokenBackup
import su.afk.yummy.tv.data.account.localauth.LocalAuthServer
import su.afk.yummy.tv.data.account.localauth.NsdAdvertiser
import su.afk.yummy.tv.data.account.localauth.NsdDeviceDiscovery
import su.afk.yummy.tv.data.account.localauth.SessionTransferClient
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.repository.DefaultAccountMutationErrorNotifier
import su.afk.yummy.tv.data.account.repository.NsdLocalAuthRepository
import su.afk.yummy.tv.data.account.repository.YaniAccountRepository
import su.afk.yummy.tv.data.account.repository.YaniAnimeExtrasRepository
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.data.account.repository.YaniProfileNotificationsRepository
import su.afk.yummy.tv.data.account.repository.YaniProfileSettingsRepository
import su.afk.yummy.tv.data.account.repository.YaniUserDirectoryRepository
import su.afk.yummy.tv.data.account.repository.YaniUserListsRepository
import su.afk.yummy.tv.data.account.repository.YaniUserProfileContentRepository
import su.afk.yummy.tv.data.account.repository.YaniUserProfileRepository
import su.afk.yummy.tv.data.account.repository.YaniUserStatsRepository
import su.afk.yummy.tv.data.account.repository.YaniVideoSubscriptionRepository
import su.afk.yummy.tv.data.account.repository.YaniVideoWatchesRepository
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
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AccountDataModule {

    @Provides
    @Singleton
    fun provideYaniAccountApi(
        clientProvider: YaniHttpClientProvider,
        analyticsTracker: AnalyticsTracker,
        appClock: AppClock,
    ): YaniAccountApi =
        YaniAccountApi(clientProvider, analyticsTracker, appClock)

    @Provides
    @Singleton
    fun provideAccountMutationErrorNotifier(): AccountMutationErrorRepository =
        DefaultAccountMutationErrorNotifier()

    @Provides
    @Singleton
    fun provideAuthTokenBackup(
        @ApplicationContext context: Context,
        analyticsTracker: AnalyticsTracker,
    ): AuthTokenBackup = BlockStoreAuthTokenBackup(context, analyticsTracker)

    @Provides
    @Singleton
    internal fun provideAccountRepository(
        api: YaniAccountApi,
        settingsStore: YaniAccountSettingsStore,
        yaniAuthPreferences: YaniAuthPreferences,
        accountStorage: AccountStorage,
        analyticsTracker: AnalyticsTracker,
        authTokenBackup: AuthTokenBackup,
        profileCache: AccountProfileCacheDelegate,
        sessionsDelegate: AccountSessionsDelegate,
    ): AccountRepository = YaniAccountRepository(
        api,
        settingsStore,
        yaniAuthPreferences,
        accountStorage,
        analyticsTracker,
        authTokenBackup,
        profileCache,
        sessionsDelegate,
    )

    @Provides
    @Singleton
    fun provideUserListsRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): UserListsRepository = YaniUserListsRepository(
        api,
        accountStorage,
        settingsStore,
    )

    @Provides
    @Singleton
    fun provideVideoWatchesRepository(
        api: YaniAccountApi,
    ): VideoWatchesRepository = YaniVideoWatchesRepository(
        api,
    )

    @Provides
    @Singleton
    fun provideAnimeExtrasRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): AnimeExtrasRepository = YaniAnimeExtrasRepository(
        api,
        accountStorage,
        settingsStore,
    )

    @Provides
    @Singleton
    fun provideVideoSubscriptionRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): VideoSubscriptionRepository =
        YaniVideoSubscriptionRepository(
            api,
            accountStorage,
            settingsStore,
        )

    @Provides
    @Singleton
    fun provideUserStatsRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): UserStatsRepository =
        YaniUserStatsRepository(api, accountStorage, settingsStore)

    @Provides
    @Singleton
    fun provideUserProfileRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): UserProfileRepository =
        YaniUserProfileRepository(api, accountStorage, settingsStore)

    @Provides
    @Singleton
    fun provideUserProfileContentRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): UserProfileContentRepository =
        YaniUserProfileContentRepository(api, accountStorage, settingsStore)

    @Provides
    @Singleton
    fun provideProfileNotificationsRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): ProfileNotificationsRepository =
        YaniProfileNotificationsRepository(
            api,
            accountStorage,
            settingsStore,
        )

    @Provides
    @Singleton
    fun provideUserDirectoryRepository(
        api: YaniAccountApi,
        accountStorage: AccountStorage,
        settingsStore: YaniAccountSettingsStore,
    ): UserDirectoryRepository =
        YaniUserDirectoryRepository(api, accountStorage, settingsStore)

    @Provides
    @Singleton
    fun provideProfileSettingsRepository(
        api: YaniAccountApi,
        accountRepository: AccountRepository,
        yaniAuthPreferences: YaniAuthPreferences,
        authTokenBackup: AuthTokenBackup,
    ): ProfileSettingsRepository =
        YaniProfileSettingsRepository(api, accountRepository, yaniAuthPreferences, authTokenBackup)

    @Provides
    @Singleton
    internal fun providePasskeyRepository(
        api: YaniAccountApi,
        accountRepository: AccountRepository,
    ): PasskeyRepository =
        YaniPasskeyRepository(api, accountRepository)

    /** Таймауты короткие: ТВ стоит в той же сети, долгого ожидания тут быть не должно. */
    @Provides
    @Singleton
    @LocalAuthHttpClient
    internal fun provideLocalAuthHttpClient(json: Json): HttpClient = HttpClient(CIO) {
        install(HttpTimeout) {
            connectTimeoutMillis = NetworkTimeouts.Lan.connectMs
            requestTimeoutMillis = NetworkTimeouts.Lan.requestMs
        }
        install(ContentNegotiation) { json(json) }
    }

    @Provides
    @Singleton
    internal fun provideLocalAuthRepository(
        server: LocalAuthServer,
        advertiser: NsdAdvertiser,
        discovery: NsdDeviceDiscovery,
        transferClient: SessionTransferClient,
    ): LocalAuthRepository = NsdLocalAuthRepository(
        server,
        advertiser,
        discovery,
        transferClient,
    )
}
