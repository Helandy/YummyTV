package su.afk.yummy.tv.feature.settings.handler

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.model.settings.TorrServerChecker
import su.afk.yummy.tv.core.model.settings.TorrentSettings
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.feature.settings.SettingsAnalytics
import su.afk.yummy.tv.feature.settings.SettingsState
import su.afk.yummy.tv.feature.settings.model.TorrServerCheckStatus

/**
 * Управляет настройками TorrServer/индексаторов и параллельной проверкой их доступности.
 */
internal class SettingsTorrentHandler(
    private val scope: CoroutineScope,
    private val settingsStore: SettingsStore,
    private val analytics: SettingsAnalytics,
    private val torrServerChecker: TorrServerChecker?,
    private val currentState: () -> SettingsState.State,
    private val updateState: (SettingsState.State.() -> SettingsState.State) -> Unit,
) {
    fun onSettingsChanged(settings: TorrentSettings) {
        val previous = currentState().torrent
        if (previous.enabled != settings.enabled) {
            analytics.eventTorrentToggled(settings.enabled)
        }
        // Старый итог относился к прежним серверу и индексаторам: сбрасываем его при правке адресов, ключа или учётных данных.
        val serverChanged = previous.torrServerUrl != settings.torrServerUrl ||
            previous.torrServerUser != settings.torrServerUser ||
            previous.torrServerPassword != settings.torrServerPassword ||
            previous.jacRedEnabled != settings.jacRedEnabled ||
            previous.jacRedUrl != settings.jacRedUrl ||
            previous.jackettEnabled != settings.jackettEnabled ||
            previous.jackettUrl != settings.jackettUrl ||
            previous.jackettApiKey != settings.jackettApiKey
        updateState {
            copy(
                torrent = settings,
                torrServerCheck = if (serverChanged) TorrServerCheckStatus.Idle else torrServerCheck,
            )
        }
        scope.launch {
            settingsStore.setTorrentSettings(settings)
        }
    }

    fun checkTorrServer() {
        val checker = torrServerChecker ?: return
        if (currentState().torrServerCheck == TorrServerCheckStatus.Checking) return
        updateState { copy(torrServerCheck = TorrServerCheckStatus.Checking) }
        val settings = currentState().torrent
        scope.launch {
            // Сервер и индексаторы независимы: опрашиваем параллельно, а итог показываем одним разом.
            val (result, indexers) = coroutineScope {
                val server = async { checker.check(settings) }
                val indexers = settings.activeIndexers.map { indexer ->
                    async { indexer to checker.checkIndexer(settings, indexer) }
                }
                server.await() to indexers.awaitAll().toMap()
            }
            updateState { copy(torrServerCheck = TorrServerCheckStatus.Done(result, indexers)) }
        }
    }
}
