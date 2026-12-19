package su.afk.yummy.tv.di.feature.account.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import su.afk.yummy.tv.data.account.backup.AuthTokenBackup
import su.afk.yummy.tv.data.account.localauth.DesktopLocalAuthRepository
import su.afk.yummy.tv.data.account.repository.YaniPasskeyRepository
import su.afk.yummy.tv.domain.account.repository.LocalAuthRepository
import su.afk.yummy.tv.domain.account.repository.PasskeyRepository

private object NoOpAuthTokenBackup : AuthTokenBackup {
    override suspend fun save(token: String) = Unit
    override suspend fun restore(): String? = null
    override suspend fun clear() = Unit
}

fun desktopAccountDataModule(): Module = module {
    single<AuthTokenBackup> { NoOpAuthTokenBackup }
    single<HttpClient>(named("DesktopLocalAuthHttpClient")) {
        HttpClient(CIO) {
            expectSuccess = false
            followRedirects = false
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    } onClose { it?.close() }
    single<LocalAuthRepository> {
        DesktopLocalAuthRepository(accountRepository = get(), httpClient = get(named("DesktopLocalAuthHttpClient")))
    }
    includes(featureAccountCommonDataModule)
    single<PasskeyRepository> {
        YaniPasskeyRepository(
            api = get(),
            accountRepository = get(),
            extractKey = { error("Passkey attestation is not supported on desktop") },
        )
    }
}
