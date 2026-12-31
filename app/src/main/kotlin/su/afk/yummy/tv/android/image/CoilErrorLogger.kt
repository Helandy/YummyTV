package su.afk.yummy.tv.android.image

import coil3.util.Logger
import su.afk.yummy.tv.BuildConfig
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings

/**
 * Пишет ошибки и предупреждения Coil (сеть, декодирование, отсутствие декодера) через [AnalyticsTracker].
 * В release — только пока включена «Запись логов» в настройках ([AppLogRecordingSettings]),
 * в debug — всегда. Отладочные сообщения Coil не выводим.
 */
class CoilErrorLogger(
    private val logRecordingSettings: AppLogRecordingSettings,
    private val analyticsTracker: AnalyticsTracker,
) : Logger {

    override var minLevel: Logger.Level = Logger.Level.Warn

    override fun log(
        tag: String,
        level: Logger.Level,
        message: String?,
        throwable: Throwable?,
    ) {
        if (level < minLevel) return
        if (!BuildConfig.DEBUG && !logRecordingSettings.isEnabled) return
        val text = message.orEmpty()
        analyticsTracker.log(LOG_TAG, throwable) { "[${level.name}/$tag] $text" }
    }

    private companion object {
        const val LOG_TAG = "Coil"
    }
}
