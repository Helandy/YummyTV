package su.afk.yummy.tv.feature.player.desktop.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import su.afk.yummy.tv.source.dreamerscast.DreamerscastResolver
import java.net.URI

class PlaybackViewModel(
    private val engine: PlaybackEngine,
    private val resolver: DreamerscastResolver,
    private val scope: CoroutineScope,
    initialUrl: String = "",
    private val onUrlChange: (String) -> Unit = {},
    private val openMedia: (String) -> Unit = { engine.open(it) },
) {
    private data class UiInput(
        val url: String = "",
        val episode: String = "1",
        val volume: Float = 80f,
        val speed: Float = 1f,
        val loading: Boolean = false,
        val invalidUrl: Boolean = false,
        val streamFailed: Boolean = false,
    )

    private val input = MutableStateFlow(UiInput(url = initialUrl))
    private val _state = MutableStateFlow(PlaybackUiState(url = initialUrl))
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<PlaybackEffect>(extraBufferCapacity = 4)
    val effect = _effect.asSharedFlow()

    init {
        combine(input, engine.state) { ui, playback ->
            PlaybackUiState(
                url = ui.url,
                episode = ui.episode,
                isDreamerscastRelease = ui.url.trim().startsWith("https://dreamerscast.com/home/release/"),
                volume = ui.volume,
                speed = ui.speed,
                loading = ui.loading,
                invalidUrl = ui.invalidUrl,
                streamFailed = ui.streamFailed,
                playback = playback,
            )
        }.onEach { _state.value = it }.launchIn(scope)
    }

    fun syncExternalUrl(url: String) {
        if (input.value.url != url) {
            input.update { it.copy(url = url, invalidUrl = false, streamFailed = false) }
        }
    }

    fun onEvent(event: PlaybackEvent) {
        when (event) {
            is PlaybackEvent.UrlChanged -> {
                input.update { it.copy(url = event.value, invalidUrl = false) }
                onUrlChange(event.value)
            }

            is PlaybackEvent.EpisodeChanged -> {
                input.update { it.copy(episode = event.value.filter(Char::isDigit).take(4)) }
            }

            PlaybackEvent.OpenClicked -> openStream()
            PlaybackEvent.TogglePauseClicked -> engine.togglePause()
            PlaybackEvent.ToggleFullscreenClicked -> engine.toggleFullscreen()
            is PlaybackEvent.SeekChanged -> {
                val duration = engine.state.value.durationSeconds
                if (duration > 0) engine.seek(event.fraction * duration)
            }

            is PlaybackEvent.SpeedChanged -> {
                input.update { it.copy(speed = event.value) }
                engine.setSpeed(event.value.toDouble())
            }

            is PlaybackEvent.VolumeChanged -> {
                input.update { it.copy(volume = event.value) }
                engine.setVolume(event.value.toInt())
            }

            PlaybackEvent.PickLocalFileClicked -> _effect.tryEmit(PlaybackEffect.PickLocalFile)
            PlaybackEvent.PickSubtitleClicked -> _effect.tryEmit(PlaybackEffect.PickSubtitle)
            is PlaybackEvent.LocalFilePicked -> {
                input.update { it.copy(url = "", invalidUrl = false, streamFailed = false) }
                onUrlChange("")
                openMedia(event.uri)
            }

            is PlaybackEvent.SubtitlePicked -> engine.addSubtitle(event.uri)
        }
    }

    private fun openStream() {
        val current = input.value
        val trimmed = current.url.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull()
        val invalid = uri?.host == null || uri.scheme !in setOf("https", "http")
        input.update { it.copy(invalidUrl = invalid, streamFailed = false) }
        if (invalid) return

        val isRelease = trimmed.startsWith("https://dreamerscast.com/home/release/")
        scope.launch {
            input.update { it.copy(loading = true) }
            try {
                val stream = if (isRelease) resolver.resolve(trimmed, current.episode.toIntOrNull() ?: 0) else trimmed
                if (stream == null) {
                    input.update { it.copy(streamFailed = true) }
                } else {
                    openMedia(stream)
                    engine.setVolume(input.value.volume.toInt())
                    engine.setSpeed(input.value.speed.toDouble())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                input.update { it.copy(streamFailed = true) }
            } finally {
                input.update { it.copy(loading = false) }
            }
        }
    }
}
