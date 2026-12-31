package su.afk.yummy.tv.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine

/** Использует штатный движок Desktop или переданный тестовый движок. */
fun desktopHttpClient(
    engine: HttpClientEngine?,
    configure: HttpClientConfig<*>.() -> Unit,
): HttpClient = if (engine != null) HttpClient(engine, configure) else HttpClient(configure)
