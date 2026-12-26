package su.afk.yummy.tv.core.analytics.backend

import kotlin.concurrent.Volatile

/**
 * Признак того, что аналитический SDK активирован в этом процессе.
 *
 * SDK не умеет сообщать об активации, а вызов `reportEvent`/`reportError` до `activate`
 * может бросить исключение. При пустом ключе активации нет, поэтому все обращения к SDK
 * проходят через этот флаг.
 */
internal class AnalyticsActivationState {

    @Volatile
    var isActivated: Boolean = false
        private set

    fun markActivated() {
        isActivated = true
    }
}
