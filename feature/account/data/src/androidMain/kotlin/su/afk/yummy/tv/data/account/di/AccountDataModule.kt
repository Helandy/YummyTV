package su.afk.yummy.tv.data.account.di

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.network.NetworkTimeouts
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.backup.BlockStoreAuthTokenBackup
import su.afk.yummy.tv.data.account.localauth.LocalAuthServer
import su.afk.yummy.tv.data.account.localauth.NsdAdvertiser
import su.afk.yummy.tv.data.account.localauth.NsdDeviceDiscovery
import su.afk.yummy.tv.data.account.localauth.SessionTransferClient
import su.afk.yummy.tv.data.account.network.YaniAccountApi
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.data.account.repository.createAndroidLocalAuthRepository
import su.afk.yummy.tv.data.account.utils.extractPasskeyAttestationKeyData
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

object AccountDataModule {

    fun provideAuthTokenBackup(
        context: Context,
        analyticsTracker: AnalyticsTracker,
    ): AuthTokenBackup = BlockStoreAuthTokenBackup(context, analyticsTracker)

    internal fun providePasskeyRepository(
        api: YaniAccountApi,
        accountRepository: AccountRepository,
    ): PasskeyRepository =
        YaniPasskeyRepository(api, accountRepository, ::extractPasskeyAttestationKeyData)

    /** Таймауты короткие: ТВ стоит в той же сети, долгого ожидания тут быть не должно. */

    internal fun provideLocalAuthHttpClient(json: Json): HttpClient = HttpClient(CIO) {
        install(HttpTimeout) {
            connectTimeoutMillis = NetworkTimeouts.Lan.connectMs
            requestTimeoutMillis = NetworkTimeouts.Lan.requestMs
        }
        install(ContentNegotiation) { json(json) }
    }

    internal fun provideLocalAuthRepository(
        server: LocalAuthServer,
        advertiser: NsdAdvertiser,
        discovery: NsdDeviceDiscovery,
        transferClient: SessionTransferClient,
    ): LocalAuthRepository = createAndroidLocalAuthRepository(
        server,
        advertiser,
        discovery,
        transferClient,
    )
}
