package su.afk.yummy.tv.feature.player.ui.common.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import su.afk.yummy.tv.core.common.coroutines.currentEpochMillis
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerProgressSource
import su.afk.yummy.tv.feature.player.ui.common.android.utils.buildProgressSnapshot

/**
 * Отправка позиции воспроизведения и сохранение прогресса.
 * Порог интервала сохранения сравнивается на месте вызова через [lastSaveTimeMs].
 */
@Stable
class PlayerProgressReporter internal constructor(
    private val source: () -> PlayerProgressSource,
    private val onEvent: (PlayerState.Event) -> Unit,
) {
    var lastSaveTimeMs: Long = 0L
        private set

    val episodeUrl: String
        get() = source().episodeUrl

    /**
     * [isPlayed] — позиция получена во время реального воспроизведения (тик плеера), только такие
     * секунды идут в `times`; цель seek и позиция на паузе просмотренными не считаются.
     */
    fun notifyPositionChanged(
        positionMs: Long,
        durationMs: Long,
        isPlayed: Boolean = false,
    ) {
        onEvent(
            PlayerState.Event.PlaybackPositionChanged(
                positionMs = positionMs,
                durationMs = durationMs,
                episodeUrl = source().episodeUrl,
                isPlayed = isPlayed,
            ),
        )
    }

    /**
     * [forceRemoteSync] — отправить на сервер сразу, минуя интервал плановой синхронизации
     * (пауза, уход в фон): иначе накопленные секунды ждали бы следующего планового тика.
     * [leaving] — уход из приложения: отправка через очередь мутаций, переживает смерть процесса.
     */
    fun saveProgress(
        positionMs: Long,
        durationMs: Long,
        forceRemoteSync: Boolean = false,
        leaving: Boolean = false,
    ) {
        val snapshot = source().buildProgressSnapshot(
            positionMs = positionMs,
            durationMs = durationMs,
        ) ?: return
        onEvent(PlayerState.Event.SaveProgress(snapshot, forceRemoteSync = forceRemoteSync, leaving = leaving))
        lastSaveTimeMs = currentEpochMillis()
    }
}

@Composable
fun rememberPlayerProgressReporter(
    source: () -> PlayerProgressSource,
    onEvent: (PlayerState.Event) -> Unit,
): PlayerProgressReporter {
    val currentSource = rememberUpdatedState(source)
    val currentOnEvent = rememberUpdatedState(onEvent)
    return remember {
        PlayerProgressReporter(
            source = { currentSource.value.invoke() },
            onEvent = { currentOnEvent.value.invoke(it) },
        )
    }
}
