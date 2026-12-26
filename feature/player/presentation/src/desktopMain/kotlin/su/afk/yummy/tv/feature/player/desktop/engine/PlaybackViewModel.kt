package su.afk.yummy.tv.feature.player.desktop.engine

import java.net.URI
import java.util.prefs.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import su.afk.yummy.tv.domain.player.model.PlayerSourceVideo
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import su.afk.yummy.tv.domain.player.repository.OpenSubtitlesRepository
import su.afk.yummy.tv.domain.player.repository.PlayerSourceRepository
import su.afk.yummy.tv.domain.player.usecase.ReleasePlayerStreamSessionsUseCase
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.feature.player.handler.StreamResolutionHandler
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.source.dreamerscast.DreamerscastResolver

/**
 * ViewModel Desktop-плеера: разрешение потоков, переключение серий/озвучек/качества,
 * сохранение громкости/скорости, автопереход на следующую серию и поиск субтитров OpenSubtitles.
 */
class PlaybackViewModel internal constructor(
    private val engine: PlaybackEngine,
    private val resolver: () -> DreamerscastResolver,
    resolve: ResolvePlayerStreamUseCase,
    private val sources: PlayerSourceRepository,
    private val bridge: DesktopPlaybackBridge,
    release: ReleasePlayerStreamSessionsUseCase,
    private val scope: CoroutineScope,
    initialUrl: String = "",
    private val onUrlChange: (String) -> Unit = {},
    private val openMedia: (String) -> Unit = { engine.open(it) },
    private val openSubtitles: OpenSubtitlesRepository? = null,
    private val prefs: Preferences? = runCatching {
        Preferences.userRoot().node("su/afk/yummy/desktop/player")
    }.getOrNull(),
) {
    private data class UiInput(
        val url: String = "",
        val episode: String = "1",
        val destination: PlayerDestination? = null,
        val videos: List<PlayerSourceVideo> = emptyList(),
        val stream: PlayerStreamResolveResult.Stream? = null,
        val selectedQuality: String = "",
        val volume: Float = 80f,
        val speed: Float = 1f,
        val autoNextEpisode: Boolean = true,
        val openSubtitlesLoading: Boolean = false,
        val openSubtitlesError: Boolean = false,
        val openSubtitlesItems: List<OpenSubtitlesItem> = emptyList(),
        val loading: Boolean = false,
        val invalidUrl: Boolean = false,
        val streamFailed: Boolean = false,
    )

    private val resolution = StreamResolutionHandler(resolve)
    private var opening: Job? = null
    private var loadingSources: Job? = null
    private var openSubtitlesJob: Job? = null
    private var appliedSettingsSessionId: Long = -1L
    private var autoNextHandledSessionId: Long = -1L

    private val initialVolume = prefs?.getFloat(PREF_VOLUME, 80f)?.coerceIn(0f, 100f) ?: 80f
    private val initialSpeed = prefs?.getFloat(PREF_SPEED, 1f)?.coerceIn(0.25f, 3f) ?: 1f
    private val initialAutoNext = prefs?.getBoolean(PREF_AUTO_NEXT, true) ?: true

    private val input = MutableStateFlow(
        UiInput(
            url = initialUrl,
            volume = initialVolume,
            speed = initialSpeed,
            autoNextEpisode = initialAutoNext,
        ),
    )
    private val _state = MutableStateFlow(
        PlaybackUiState(
            url = initialUrl,
            volume = initialVolume,
            speed = initialSpeed,
            autoNextEpisode = initialAutoNext,
            openSubtitlesAvailable = openSubtitles != null,
        ),
    )
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<PlaybackEffect>(extraBufferCapacity = 4)
    val effect = _effect.asSharedFlow()

    init {
        scope.coroutineContext[Job]?.invokeOnCompletion { release() }
        combine(input, engine.state) { ui, playback ->
            if (playback.ready && playback.sessionId != appliedSettingsSessionId) {
                appliedSettingsSessionId = playback.sessionId
                engine.setVolume(ui.volume.toInt())
                engine.setSpeed(ui.speed.toDouble())
            }
            val episodes = ui.videos.map { it.episode }.distinct()
            val currentEp = ui.destination?.episode.orEmpty()
            val currentIndex = episodes.indexOf(currentEp)
            val hasPrev = currentIndex > 0
            val hasNext = currentIndex in 0 until (episodes.size - 1)

            if (playback.completed && playback.sessionId != autoNextHandledSessionId) {
                autoNextHandledSessionId = playback.sessionId
                if (ui.autoNextEpisode && hasNext) {
                    selectEpisodeAt(currentIndex + 1)
                }
            }

            val skips = ui.videos.find { it.iframeUrl == ui.destination?.iframeUrl }?.skips
            val position = (playback.positionSeconds * 1000).toLong()
            PlaybackUiState(
                url = ui.url,
                episode = ui.episode,
                title = ui.destination?.animeTitle.orEmpty(),
                currentEpisode = currentEp,
                currentDubbing = ui.destination?.dubbing.orEmpty(),
                currentQuality = ui.selectedQuality,
                isDreamerscastRelease = ui.url.trim().startsWith("https://dreamerscast.com/home/release/"),
                volume = ui.volume,
                speed = ui.speed,
                autoNextEpisode = ui.autoNextEpisode,
                hasPreviousEpisode = hasPrev,
                hasNextEpisode = hasNext,
                loading = ui.loading,
                invalidUrl = ui.invalidUrl,
                streamFailed = ui.streamFailed,
                playback = playback,
                skipToMs = listOfNotNull(skips?.opening, skips?.ending)
                    .find { position in it.startMs until it.endMs }?.endMs,
                episodes = episodes,
                audioTracks = ui.stream?.allohaAudioTracks.orEmpty().map { it.label },
                dubbings = ui.dubbings().map { "${it.player} · ${it.dubbing}" },
                subtitles = ui.stream?.allohaSubtitles.orEmpty().map { it.label },
                openSubtitlesAvailable = openSubtitles != null,
                openSubtitlesLoading = ui.openSubtitlesLoading,
                openSubtitlesError = ui.openSubtitlesError,
                openSubtitles = ui.openSubtitlesItems.map { item ->
                    buildString {
                        append(item.label)
                        item.releaseGroup?.takeIf { it.isNotBlank() }?.let { append(" · ").append(it) }
                    }
                },
                qualities = ui.stream?.qualities?.keys.orEmpty().toList(),
            )
        }.onEach { _state.value = it }.launchIn(scope)
    }

    fun syncExternalUrl(url: String) {
        if (input.value.url != url) {
            input.update { it.copy(url = url, invalidUrl = false, streamFailed = false) }
        }
    }

    fun onEvent(event: PlaybackEvent) {
        val current = input.value
        when (event) {
            PlaybackEvent.Skip -> state.value.skipToMs?.let { engine.seek(it / 1000.0) }
            is PlaybackEvent.AudioSelected -> {
                val stream = current.stream ?: return
                val track = stream.allohaAudioTracks.getOrNull(event.index) ?: return
                val media = track.qualities.values.lastOrNull() ?: return
                val dest = current.destination?.copy(resumeFromMs = positionMs()) ?: return
                input.update {
                    it.copy(
                        stream = stream.copy(url = media, selectedAllohaAudioId = track.id, qualities = track.qualities),
                        selectedQuality = track.qualities.keys.lastOrNull().orEmpty(),
                    )
                }
                bridge.open(dest, media, stream.headers)
            }

            is PlaybackEvent.QualitySelected -> {
                val stream = current.stream ?: return
                val choice = stream.qualities?.entries?.elementAtOrNull(event.index) ?: return
                input.update { it.copy(selectedQuality = choice.key) }
                bridge.open(
                    current.destination?.copy(resumeFromMs = positionMs()) ?: return,
                    choice.value,
                    stream.qualityHeaders[choice.key] ?: stream.headers,
                )
            }

            is PlaybackEvent.SubtitleSelected ->
                current.stream?.allohaSubtitles?.getOrNull(event.index)?.let { engine.addSubtitle(it.url) }

            PlaybackEvent.SearchOpenSubtitlesClicked -> searchOpenSubtitles()
            is PlaybackEvent.OpenSubtitleSelected -> applyOpenSubtitle(event.index)

            is PlaybackEvent.DubbingSelected -> current.dubbings().getOrNull(event.index)?.let { switch(it) }
            is PlaybackEvent.EpisodeSelected -> selectEpisodeAt(event.index)
            PlaybackEvent.PreviousEpisodeClicked -> {
                val idx = state.value.episodes.indexOf(current.destination?.episode)
                if (idx > 0) selectEpisodeAt(idx - 1)
            }

            PlaybackEvent.NextEpisodeClicked -> {
                val episodes = state.value.episodes
                val idx = episodes.indexOf(current.destination?.episode)
                if (idx in 0 until (episodes.size - 1)) selectEpisodeAt(idx + 1)
            }

            PlaybackEvent.ToggleAutoNextClicked -> {
                val next = !current.autoNextEpisode
                input.update { it.copy(autoNextEpisode = next) }
                prefs?.putBoolean(PREF_AUTO_NEXT, next)
            }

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
                val clamped = event.value.coerceIn(0.25f, 3f)
                input.update { it.copy(speed = clamped) }
                prefs?.putFloat(PREF_SPEED, clamped)
                engine.setSpeed(clamped.toDouble())
            }

            is PlaybackEvent.VolumeChanged -> {
                val clamped = event.value.coerceIn(0f, 100f)
                input.update { it.copy(volume = clamped) }
                prefs?.putFloat(PREF_VOLUME, clamped)
                engine.setVolume(clamped.toInt())
            }

            PlaybackEvent.PickLocalFileClicked -> _effect.tryEmit(PlaybackEffect.PickLocalFile)
            PlaybackEvent.PickSubtitleClicked -> _effect.tryEmit(PlaybackEffect.PickSubtitle)
            is PlaybackEvent.LocalFilePicked -> {
                input.update { it.copy(url = "", invalidUrl = false, streamFailed = false) }
                opening?.cancel()
                loadingSources?.cancel()
                input.update {
                    it.copy(
                        stream = null,
                        destination = null,
                        videos = emptyList(),
                        openSubtitlesItems = emptyList(),
                        loading = false,
                    )
                }
                onUrlChange("")
                openMedia(event.uri)
            }

            is PlaybackEvent.SubtitlePicked -> engine.addSubtitle(event.uri)
        }
    }

    private fun selectEpisodeAt(index: Int) {
        val current = input.value
        val episodes = current.videos.map { it.episode }.distinct()
        val episode = episodes.getOrNull(index) ?: return
        current.videos.filter { it.episode == episode }
            .maxByOrNull {
                (if (it.dubbing == current.destination?.dubbing) 2 else 0) +
                    (if (it.player == current.destination?.playerName) 1 else 0)
            }
            ?.let { switch(it) }
    }

    private fun searchOpenSubtitles() {
        val repo = openSubtitles ?: return
        val dest = input.value.destination ?: return
        if (dest.animeTitle.isBlank()) return
        openSubtitlesJob?.cancel()
        openSubtitlesJob = scope.launch {
            input.update { it.copy(openSubtitlesLoading = true, openSubtitlesError = false) }
            try {
                val epNumber = dest.episode.filter(Char::isDigit).toIntOrNull()?.coerceAtLeast(1) ?: 1
                val result = withContext(Dispatchers.IO) {
                    repo.search(
                        OpenSubtitlesSearchQuery(
                            titleQuery = dest.animeTitle,
                            episode = epNumber,
                            language = "ru",
                        ),
                    )
                }
                input.update { it.copy(openSubtitlesItems = result.items) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                input.update { it.copy(openSubtitlesError = true) }
            } finally {
                input.update { it.copy(openSubtitlesLoading = false) }
            }
        }
    }

    private fun applyOpenSubtitle(index: Int) {
        val repo = openSubtitles ?: return
        val item = input.value.openSubtitlesItems.getOrNull(index) ?: return
        openSubtitlesJob?.cancel()
        openSubtitlesJob = scope.launch {
            input.update { it.copy(openSubtitlesLoading = true, openSubtitlesError = false) }
            try {
                val track = withContext(Dispatchers.IO) { repo.downloadToCache(item) }
                engine.addSubtitle(track.localFileUri)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                input.update { it.copy(openSubtitlesError = true) }
            } finally {
                input.update { it.copy(openSubtitlesLoading = false) }
            }
        }
    }

    private fun UiInput.dubbings() = videos.filter { it.episode == destination?.episode }

    private fun positionMs() = (engine.state.value.positionSeconds * 1000).toLong()

    private fun switch(video: PlayerSourceVideo) {
        val dest = input.value.destination ?: return
        play(
            dest.copy(
                iframeUrl = video.iframeUrl,
                localFileUri = "",
                downloadId = 0,
                episode = video.episode,
                playerName = video.player,
                dubbing = video.dubbing,
                selectedVideoId = video.id,
                selectedPlayerId = video.playerId,
                selectedScreenshotUrl = "",
                resumeFromMs = if (video.episode == dest.episode) positionMs() else 0L,
            ),
        )
    }

    fun open(dest: PlayerDestination) {
        if (dest.localFileUri.isBlank() && dest.iframeUrl.isBlank()) return
        loadingSources?.cancel()
        input.update { it.copy(videos = emptyList(), openSubtitlesItems = emptyList(), openSubtitlesError = false) }
        play(dest)
        if (dest.animeId > 0) loadingSources = scope.launch {
            try {
                val videos = withContext(Dispatchers.IO) { sources.getSources(dest.animeId).videos }
                input.update { it.copy(videos = videos.filter { video -> video.iframeUrl.isNotBlank() }) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Metadata is optional for an already selected stream.
            }
        }
    }

    private fun play(dest: PlayerDestination) {
        opening?.cancel()
        input.update {
            it.copy(
                destination = dest,
                stream = null,
                selectedQuality = "",
                openSubtitlesItems = emptyList(),
                openSubtitlesError = false,
                streamFailed = false,
                loading = false,
            )
        }
        if (dest.localFileUri.isNotBlank()) {
            bridge.open(dest)
            return
        }
        opening = scope.launch {
            input.update { it.copy(loading = true) }
            try {
                val result = withContext(Dispatchers.IO) {
                    resolution.resolve(
                        dest.iframeUrl,
                        "Auto",
                        positionMs = ::positionMs,
                        durationMs = { (engine.state.value.durationSeconds * 1000).toLong() },
                    )
                }
                when {
                    result is PlayerStreamResolveResult.Stream -> {
                        val defaultQuality = result.qualities?.entries?.firstOrNull { it.value == result.url }?.key
                            ?: result.qualities?.keys?.lastOrNull().orEmpty()
                        input.update { it.copy(stream = result, selectedQuality = defaultQuality) }
                        bridge.open(dest, result.url, result.headers)
                        result.defaultSubtitleIndex?.let { index ->
                            result.allohaSubtitles.getOrNull(index)?.let { engine.addSubtitle(it.url) }
                        }
                    }

                    result == PlayerStreamResolveResult.Unsupported && dest.iframeUrl.startsWith("http") ->
                        bridge.open(dest)

                    else -> input.update { it.copy(streamFailed = true) }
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

    private fun openStream() {
        val current = input.value
        val trimmed = current.url.trim()
        val uri = runCatching { URI(trimmed) }.getOrNull()
        val invalid = uri?.host == null || uri.scheme !in setOf("https", "http")
        input.update { it.copy(invalidUrl = invalid, streamFailed = false) }
        if (invalid) return

        val isRelease = trimmed.startsWith("https://dreamerscast.com/home/release/")
        if (!isRelease) {
            val existing = current.destination?.takeIf { it.iframeUrl == trimmed }
            open(existing ?: PlayerDestination(trimmed, "", "", ""))
            return
        }
        opening?.cancel()
        loadingSources?.cancel()
        input.update { it.copy(stream = null, destination = null, videos = emptyList()) }
        opening = scope.launch {
            input.update { it.copy(loading = true) }
            try {
                val stream = resolver().resolve(trimmed, current.episode.toIntOrNull() ?: 0)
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

    private companion object {
        const val PREF_VOLUME = "volume"
        const val PREF_SPEED = "speed"
        const val PREF_AUTO_NEXT = "auto_next_episode"
    }
}
