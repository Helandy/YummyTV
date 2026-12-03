package su.afk.yummy.tv.core.preferences.settings.datastore

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import su.afk.yummy.tv.core.model.settings.BrowserUserAgentProfile
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.utils.coroutines.di.IoApplicationScope
import su.afk.yummy.tv.core.utils.network.BrowserUserAgentProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Отдаёт User-Agent выбранного в настройках профиля синхронно: сетевой код читает его в момент
 * запроса и ждать DataStore не может.
 *
 * Вариант версии Chrome внутри профиля фиксируется один раз на запуск процесса ([variantSeed]),
 * чтобы все запросы в пределах сессии (API, поток, загрузки) шли с одной строкой UA, но у разных
 * пользователей версии различались.
 *
 * До первого чтения DataStore значение — профиль по умолчанию. Это безопасно: все профили из
 * [BrowserUserAgentProfile] принимаются CDN, а расхождение возможно лишь у самого первого запроса
 * после холодного старта.
 */
@Singleton
internal class DataStoreBrowserUserAgentProvider private constructor(
    settingsStore: PlayerSettingsStore,
    scope: CoroutineScope,
    private val variantSeed: Int,
) : BrowserUserAgentProvider {

    @Inject
    constructor(
        settingsStore: PlayerSettingsStore,
        @IoApplicationScope scope: CoroutineScope,
    ) : this(settingsStore, scope, Random.nextInt())

    private val profile: StateFlow<BrowserUserAgentProfile> = settingsStore.browserUserAgentProfile
        .stateIn(scope, SharingStarted.Eagerly, BrowserUserAgentProfile.DEFAULT)

    override val userAgent: String get() = profile.value.userAgent(variantSeed)
}
