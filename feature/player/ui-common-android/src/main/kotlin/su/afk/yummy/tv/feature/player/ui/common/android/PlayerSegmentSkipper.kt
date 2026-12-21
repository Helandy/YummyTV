package su.afk.yummy.tv.feature.player.ui.common.android

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
import su.afk.yummy.tv.feature.player.PlayerSkips
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerActiveSkip
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerPlaybackProgressState
import su.afk.yummy.tv.feature.player.ui.common.android.utils.currentSkip
import su.afk.yummy.tv.feature.player.ui.common.android.utils.skipPlayerSegment

/** Активный сегмент пропуска (опенинг/эндинг) и действие «пропустить», общие для ТВ и мобилки. */
class PlayerSegmentSkipper internal constructor(
    private val activeSkipState: State<PlayerActiveSkip?>,
    private val context: Context,
    private val player: Player,
    private val skipUi: PlayerSkipUiState,
    private val seekController: PlayerSeekController,
    private val onEvent: (PlayerState.Event) -> Unit,
) {
    val activeSkip: PlayerActiveSkip? get() = activeSkipState.value

    /** @param reportSelection false для автопропуска: он не считается выбором пользователя. */
    fun skip(reportSelection: Boolean = true) {
        val skip = activeSkip ?: return
        skipPlayerSegment(
            skip = skip,
            context = context,
            player = player,
            skipUi = skipUi,
            seekController = seekController,
            reportSelection = reportSelection,
            onEvent = onEvent,
        )
    }
}

@Composable
fun rememberPlayerSegmentSkipper(
    player: Player,
    skipUi: PlayerSkipUiState,
    seekController: PlayerSeekController,
    progress: PlayerPlaybackProgressState,
    isMediaReady: Boolean,
    skips: PlayerSkips,
    onEvent: (PlayerState.Event) -> Unit,
): PlayerSegmentSkipper {
    val context = LocalContext.current
    // Позиция тикает постоянно; через derivedStateOf экран перекомпоновывается только когда
    // активная заставка реально меняется, а не на каждом тике.
    // Пока длительность неизвестна (duration == 0), позиция в состоянии - стартовая заглушка 0:00,
    // а не реальная: при возобновлении с середины серии она ложно попадала бы в опенинг с 0-й секунды.
    val activeSkip = remember(isMediaReady, skips, skipUi.dismissedSkipKeys) {
        derivedStateOf {
            if (isMediaReady && progress.duration > 0L) {
                currentSkip(skips, progress.currentPosition, skipUi.dismissedSkipKeys)
            } else {
                null
            }
        }
    }
    return PlayerSegmentSkipper(
        activeSkipState = activeSkip,
        context = context,
        player = player,
        skipUi = skipUi,
        seekController = seekController,
        onEvent = onEvent,
    )
}
