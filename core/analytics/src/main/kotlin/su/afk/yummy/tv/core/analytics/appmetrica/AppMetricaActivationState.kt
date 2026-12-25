package su.afk.yummy.tv.core.analytics.appmetrica

/**
 * Признак того, что AppMetrica активирована в этом процессе.
 *
 * SDK не умеет сообщать об активации, а вызов `reportEvent`/`reportError` до `activate`
 * бросает `ValidationException`. При пустом ключе активации нет, поэтому все обращения
 * к SDK проходят через этот флаг.
 */

internal class AppMetricaActivationState() {

    @Volatile
    var isActivated: Boolean = false
        private set

    fun markActivated() {
        isActivated = true
    }
}
