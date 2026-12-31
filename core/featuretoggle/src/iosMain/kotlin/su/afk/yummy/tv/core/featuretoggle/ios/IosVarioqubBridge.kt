package su.afk.yummy.tv.core.featuretoggle.ios

/**
 * Нативный Swift-мост к Varioqub iOS SDK (`Varioqub` + `VarioqubAppMetricaAdapter`).
 * Реализуется в `iosApp` и передаётся в KMP через DI при запуске приложения.
 */
interface IosVarioqubBridge {
    fun initialize(
        clientId: String,
        useAppMetricaAdapter: Boolean,
        throttleIntervalSeconds: Long,
        enableLogs: Boolean,
    )

    fun activateConfig(onComplete: () -> Unit)

    fun fetchConfig(
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    )

    fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean

    fun getString(
        key: String,
        defaultValue: String,
    ): String
}
