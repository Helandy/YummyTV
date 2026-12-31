package su.afk.yummy.tv.ios.episodepush

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import su.afk.yummy.tv.ios.IosDeepLinkBridge
import kotlin.concurrent.Volatile

/**
 * Мост между Swift (`BGAppRefreshTask`, `UNUserNotificationCenterDelegate`) и KMP-раннером
 * уведомлений о новых сериях [IosEpisodePushRunner].
 */
object IosEpisodePushBridge {

    @Volatile
    private var runner: IosEpisodePushRunner? = null

    @Volatile
    private var scope: CoroutineScope? = null

    internal fun attach(
        runner: IosEpisodePushRunner,
        scope: CoroutineScope,
    ) {
        this.runner = runner
        this.scope = scope
    }

    internal fun detach() {
        runner = null
        scope = null
    }

    /** Вызывается из `BGAppRefreshTask` в `iOSApp.swift`. */
    fun runBackgroundRefresh(completion: (Boolean) -> Unit) {
        val activeRunner = runner
        val activeScope = scope
        if (activeRunner == null || activeScope == null) {
            dispatch_async(dispatch_get_main_queue()) { completion(false) }
            return
        }
        activeScope.launch(Dispatchers.IO) {
            val success = runCatching { activeRunner.runNow() }.getOrDefault(false)
            dispatch_async(dispatch_get_main_queue()) {
                completion(success)
            }
        }
    }

    /** Вызывается при тапе пользователя по локальному уведомлению. */
    fun onNotificationTapped(deeplink: String) {
        IosDeepLinkBridge.onOpenUrl(deeplink)
    }
}
