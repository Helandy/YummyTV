package su.afk.yummy.tv.core.analytics.ios

/**
 * Нативный Swift-мост к AppMetrica iOS SDK (`AppMetricaCore` + `AppMetricaCrashes`).
 * Реализуется в `iosApp` и передаётся в KMP через DI при запуске приложения.
 */
interface IosAppMetricaBridge {
    fun activate(apiKey: String)

    fun reportEvent(
        name: String,
        params: Map<String, String>,
    )

    fun reportError(
        identifier: String,
        message: String,
        stackTrace: String,
    )

    fun sendEventsBuffer()

    fun requestDeviceIdHash(onResult: (String?) -> Unit)
}
