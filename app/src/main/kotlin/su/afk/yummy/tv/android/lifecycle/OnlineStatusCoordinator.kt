package su.afk.yummy.tv.android.lifecycle

import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.utils.system.DeviceHashProvider
import su.afk.yummy.tv.core.utils.system.ProcessLifecycleCoordinator
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.UpdateOnlineStatusUseCase

/**
 * Шлёт heartbeat "пользователь онлайн" на бэкенд, пока приложение видимо И пользователь
 * авторизован — обе части объединены в [combine], чтобы не пинговать бэкенд впустую для
 * анонимных сессий или пока приложение свёрнуто.
 *
 * [collectLatest] отменяет цикл при уходе в фон или выходе из аккаунта; при возврате на передний
 * план или холодном перезапуске процесса учитывается per-user кулдаун [HEARTBEAT_INTERVAL_MS]
 * по [appClock] и [accountSettingsStore], чтобы быстрое переключение приложений, аккаунтов или
 * перезаход в приложение не слали дублирующие запросы чаще раза в полчаса.
 *
 * Идентификатор — хеш устройства ([DeviceHashProvider]), а не id аккаунта: бэкенду для этого
 * пинга достаточно знать, что конкретное устройство активно, привязка к личности не нужна.
 */

class OnlineStatusCoordinator(
    private val deviceHashProvider: DeviceHashProvider,
    private val observeAccountSession: ObserveAccountSessionUseCase,
    private val updateOnlineStatus: UpdateOnlineStatusUseCase,
    private val accountSettingsStore: YaniAccountSettingsStore,
    private val analyticsTracker: AnalyticsTracker,
    private val appClock: AppClock,
    // Живёт весь процесс, как и observer ниже — отдельного cancel() нет, это осознанно.
    private val scope: CoroutineScope,
) : ProcessLifecycleCoordinator() {
    private val isForeground = MutableStateFlow(false)
    private val lastPingAtByUserId = mutableMapOf<Int, Long>()

    // start() при двойном вызове заново запустил бы второй параллельный heartbeat-цикл.
    private var started = false

    override fun start() {
        startObserving()
        super.start()
    }

    internal fun startObserving() {
        if (started) return
        started = true

        scope.launch {
            combine(
                isForeground,
                observeAccountSession(),
            ) { foreground, session ->
                session.userId.takeIf { foreground && session.isAuthorized && it > 0 }
            }
                .distinctUntilChanged()
                .collectLatest { userId ->
                    if (userId == null) return@collectLatest
                    val lastPingAtMs = loadLastPingAtMs(userId)
                    if (lastPingAtMs != null) {
                        val elapsedMs = (appClock.nowMillis() - lastPingAtMs).coerceAtLeast(0L)
                        val remainingMs = HEARTBEAT_INTERVAL_MS - elapsedMs
                        if (remainingMs > 0L) {
                            delay(remainingMs)
                        }
                    }
                    while (isActive) {
                        sendOnlineStatus(userId)
                        delay(HEARTBEAT_INTERVAL_MS)
                    }
                }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        isForeground.value = true
    }

    override fun onStop(owner: LifecycleOwner) {
        isForeground.value = false
    }

    private suspend fun loadLastPingAtMs(userId: Int): Long? {
        lastPingAtByUserId[userId]?.let { return it }
        val persisted = runSuspendCatching { accountSettingsStore.getYaniOnlinePingAtMs(userId) }
            .getOrNull()
            ?.takeIf { it > 0L }
            ?: return null
        lastPingAtByUserId[userId] = persisted
        return persisted
    }

    private suspend fun sendOnlineStatus(userId: Int) {
        val deviceHash = deviceHashProvider.get()
        if (deviceHash == null) {
            analyticsTracker.log(TAG) { "Skipping online status update: ANDROID_ID is unavailable" }
            return
        }

        val nowMs = appClock.nowMillis()
        lastPingAtByUserId[userId] = nowMs
        runSuspendCatching { accountSettingsStore.setYaniOnlinePingAtMs(userId, nowMs) }
        runSuspendCatching { updateOnlineStatus(deviceHash) }
            .onFailure { error -> analyticsTracker.log(TAG, error) { "Failed to update online status" } }
    }

    internal companion object {
        const val TAG = "OnlineStatus"
        const val HEARTBEAT_INTERVAL_MS = 30 * 60 * 1000L
    }
}
