package su.afk.yummy.tv.ios

import su.afk.yummy.tv.core.analytics.ios.IosAppMetricaBridge
import su.afk.yummy.tv.core.featuretoggle.ios.IosVarioqubBridge
import kotlin.concurrent.Volatile

/**
 * Набор нативных iOS-мостов, передаваемых из Swift (`iosApp`) в KMP при старте приложения.
 * Значения по умолчанию (`NoOp`) используются в юнит-тестах и Xcode Previews.
 */
class IosPlatformBridges(
    val isDebug: Boolean = false,
    val appMetricaBridge: IosAppMetricaBridge? = null,
    val varioqubBridge: IosVarioqubBridge? = null,
) {
    companion object {
        val NoOp: IosPlatformBridges = IosPlatformBridges()
    }
}

/**
 * Мост событий жизненного цикла SwiftUI (`scenePhase == .active`) в KMP.
 * Аналог Android `FeatureToggleRefreshCoordinator` для обновления флагов при возврате из фона.
 */
object IosLifecycleBridge {

    @Volatile
    private var onForegroundRefresh: (() -> Unit)? = null

    internal fun setOnForegroundRefresh(listener: (() -> Unit)?) {
        onForegroundRefresh = listener
    }

    fun onAppBecameActive() {
        onForegroundRefresh?.invoke()
    }
}
