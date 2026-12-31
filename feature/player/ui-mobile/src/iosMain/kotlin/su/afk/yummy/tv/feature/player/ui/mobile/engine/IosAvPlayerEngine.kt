package su.afk.yummy.tv.feature.player.ui.mobile.engine

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.AVAssetResourceLoader
import platform.AVFoundation.AVAssetResourceLoaderDelegateProtocol
import platform.AVFoundation.AVAssetResourceLoadingRequest
import platform.AVFoundation.AVMediaCharacteristicAudible
import platform.AVFoundation.AVMediaCharacteristicLegible
import platform.AVFoundation.AVMediaSelectionOption
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemFailedToPlayToEndTimeErrorKey
import platform.AVFoundation.AVPlayerItemFailedToPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerTimeControlStatusPlaying
import platform.AVFoundation.AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.CMTimeRangeValue
import platform.AVFoundation.addPeriodicTimeObserverForInterval
import platform.AVFoundation.asset
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.loadedTimeRanges
import platform.AVFoundation.mediaSelectionGroupForMediaCharacteristic
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.removeTimeObserver
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.resourceLoader
import platform.AVFoundation.seekToTime
import platform.AVFoundation.selectMediaOption
import platform.AVFoundation.selectedMediaOptionInMediaSelectionGroup
import platform.AVFoundation.timeControlStatus
import platform.AVFoundation.volume
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSValue
import platform.Foundation.create
import platform.UIKit.UIApplication
import platform.darwin.NSObject
import platform.darwin.NSObjectProtocol
import platform.darwin.dispatch_get_main_queue
import su.afk.yummy.tv.core.common.player.AllohaEdgeHash
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerTrackOption
import kotlin.io.encoding.Base64

/**
 * Обёртка над нативным `AVPlayer` для iOS: загрузка HLS/MP4 с кастомными HTTP-заголовками,
 * настройка `AVAudioSessionCategoryPlayback`, наблюдение позиции/буфера/ошибок/завершения
 * и выбор аудио/субтитров через `AVMediaSelectionGroup`.
 */
@OptIn(ExperimentalForeignApi::class)
@Stable
internal class IosAvPlayerEngine(
    private val onReady: () -> Unit,
    private val onEnded: () -> Unit,
    private val onError: (message: String) -> Unit,
) {
    val avPlayer: AVPlayer = AVPlayer()

    var isBuffering by mutableStateOf(true)
        private set
    var isReady by mutableStateOf(false)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var bufferedPositionMs by mutableLongStateOf(0L)
        private set
    var volume by mutableFloatStateOf(1f)
        private set
    var audioTracks by mutableStateOf<List<PlayerTrackOption>>(emptyList())
        private set
    var selectedAudioIndex by mutableStateOf<Int?>(null)
        private set
    var subtitleTracks by mutableStateOf<List<PlayerTrackOption>>(emptyList())
        private set
    var selectedSubtitleIndex by mutableStateOf<Int?>(null)
        private set

    private var desiredPlayWhenReady: Boolean = true
    private var desiredSpeed: Float = 1f
    private var readyReportedForCurrentItem: Boolean = false
    private var errorReportedForCurrentItem: Boolean = false
    private var pendingSeekMs: Long = 0L
    private var currentPlaybackKey: String? = null

    private var timeObserverToken: Any? = null
    private var endObserver: NSObjectProtocol? = null
    private var failedToEndObserver: NSObjectProtocol? = null
    private var resourceLoaderDelegate: AVAssetResourceLoaderDelegateProtocol? = null
    private var localHlsServer: IosLocalHlsHttpServer? = null
    private var hlsProxyServer: IosHlsProxyHttpServer? = null

    init {
        configureAudioSession()
        installTimeObserver()
    }

    private fun configureAudioSession() {
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, error = null)
        session.setActive(true, error = null)
    }

    private fun installTimeObserver() {
        val interval = CMTimeMakeWithSeconds(TIME_OBSERVER_INTERVAL_SEC, preferredTimescale = 600)
        timeObserverToken = avPlayer.addPeriodicTimeObserverForInterval(
            interval = interval,
            queue = null,
        ) { _ ->
            syncFromPlayer()
        }
    }

    fun loadStream(
        playbackKey: String,
        url: String,
        headers: Map<String, String>,
        startPositionMs: Long,
        playWhenReady: Boolean,
        speed: Float,
    ) {
        if (currentPlaybackKey == playbackKey) return
        currentPlaybackKey = playbackKey
        desiredPlayWhenReady = playWhenReady
        desiredSpeed = speed
        readyReportedForCurrentItem = false
        errorReportedForCurrentItem = false
        pendingSeekMs = startPositionMs.coerceAtLeast(0L)
        isReady = false
        isBuffering = true
        audioTracks = emptyList()
        selectedAudioIndex = null
        subtitleTracks = emptyList()
        selectedSubtitleIndex = null

        clearItemObservers()
        resourceLoaderDelegate = null
        localHlsServer?.stop()
        localHlsServer = null
        hlsProxyServer?.stop()
        hlsProxyServer = null

        val isAlloha = headers.keys.any {
            it.equals(AllohaEdgeHash.REQUEST_MARKER, ignoreCase = true) ||
                it.equals(AllohaEdgeHash.HEADER, ignoreCase = true)
        }
        val useHlsProxy = shouldUseHlsProxy(url, headers, isAlloha)
        val options: Map<Any?, Any?>? = if (headers.isNotEmpty() && !useHlsProxy) {
            mapOf("AVURLAssetHTTPHeaderFieldsKey" to headers)
        } else {
            null
        }
        val asset = createAsset(url, headers, options, isAlloha, useHlsProxy)
        if (asset == null) {
            isBuffering = false
            onError("Invalid stream URL")
            return
        }
        val item = AVPlayerItem(asset = asset)
        installItemObservers(item)
        avPlayer.replaceCurrentItemWithPlayerItem(item)
        avPlayer.volume = volume
        if (desiredPlayWhenReady) {
            avPlayer.play()
            if (desiredSpeed != 1f) avPlayer.rate = desiredSpeed
        }
    }

    private fun installItemObservers(item: AVPlayerItem) {
        val center = NSNotificationCenter.defaultCenter
        endObserver = center.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue,
        ) { _ ->
            isPlaying = false
            isBuffering = false
            UIApplication.sharedApplication.idleTimerDisabled = false
            onEnded()
        }
        failedToEndObserver = center.addObserverForName(
            name = AVPlayerItemFailedToPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue,
        ) { notification ->
            val err = notification?.userInfo?.get(AVPlayerItemFailedToPlayToEndTimeErrorKey) as? NSError
            val message = err?.localizedDescription ?: "Playback failed"
            if (!errorReportedForCurrentItem) {
                errorReportedForCurrentItem = true
                isBuffering = false
                isPlaying = false
                UIApplication.sharedApplication.idleTimerDisabled = false
                onError(message)
            }
        }
    }

    private fun clearItemObservers() {
        val center = NSNotificationCenter.defaultCenter
        endObserver?.let { center.removeObserver(it) }
        endObserver = null
        failedToEndObserver?.let { center.removeObserver(it) }
        failedToEndObserver = null
    }

    /** Периодическая синхронизация состояния из `AVPlayer` и `AVPlayerItem`. */
    fun syncFromPlayer() {
        val item = avPlayer.currentItem ?: return
        when (item.status) {
            AVPlayerItemStatusFailed -> {
                if (!errorReportedForCurrentItem) {
                    errorReportedForCurrentItem = true
                    isBuffering = false
                    isPlaying = false
                    UIApplication.sharedApplication.idleTimerDisabled = false
                    onError(item.error?.localizedDescription ?: "AVPlayerItem failed")
                }
                return
            }

            AVPlayerItemStatusReadyToPlay -> {
                if (!readyReportedForCurrentItem) {
                    readyReportedForCurrentItem = true
                    isReady = true
                    if (pendingSeekMs > 0L) {
                        seekTo(pendingSeekMs)
                        pendingSeekMs = 0L
                    }
                    refreshMediaTracks(item)
                    if (desiredPlayWhenReady) {
                        avPlayer.play()
                        if (desiredSpeed != 1f) avPlayer.rate = desiredSpeed
                    }
                    onReady()
                }
            }
        }

        val currentSec = CMTimeGetSeconds(avPlayer.currentTime())
        if (!currentSec.isNaN() && !currentSec.isInfinite() && currentSec >= 0.0) {
            positionMs = (currentSec * 1_000.0).toLong()
        }
        val durationSec = CMTimeGetSeconds(item.duration)
        if (!durationSec.isNaN() && !durationSec.isInfinite() && durationSec > 0.0) {
            durationMs = (durationSec * 1_000.0).toLong()
        }
        bufferedPositionMs = computeBufferedMs(item)

        val status = avPlayer.timeControlStatus
        isPlaying = status == AVPlayerTimeControlStatusPlaying
        isBuffering = !isReady || status == AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
        UIApplication.sharedApplication.idleTimerDisabled = isPlaying
    }

    private fun computeBufferedMs(item: AVPlayerItem): Long {
        val ranges = item.loadedTimeRanges
        var maxEndMs = 0L
        for (entry in ranges) {
            val value = entry as? NSValue ?: continue
            val endSec = value.CMTimeRangeValue.useContents {
                val startS = if (start.timescale != 0) start.value.toDouble() / start.timescale.toDouble() else 0.0
                val durS = if (duration.timescale !=
                    0
                ) {
                    duration.value.toDouble() / duration.timescale.toDouble()
                } else {
                    0.0
                }
                startS + durS
            }
            if (!endSec.isNaN() && !endSec.isInfinite()) {
                val endMs = (endSec * 1_000.0).toLong()
                if (endMs > maxEndMs) maxEndMs = endMs
            }
        }
        return maxEndMs
    }

    private fun refreshMediaTracks(item: AVPlayerItem) {
        val asset = item.asset
        val audioGroup = asset.mediaSelectionGroupForMediaCharacteristic(AVMediaCharacteristicAudible)
        if (audioGroup != null) {
            val options = audioGroup.options.filterIsInstance<AVMediaSelectionOption>()
            audioTracks = options.mapIndexed { index, opt ->
                PlayerTrackOption(index = index, label = opt.displayName)
            }
            val selected = item.selectedMediaOptionInMediaSelectionGroup(audioGroup)
            selectedAudioIndex = options.indexOfFirst { it == selected }.takeIf { it >= 0 }
        }
        val subtitleGroup = asset.mediaSelectionGroupForMediaCharacteristic(AVMediaCharacteristicLegible)
        if (subtitleGroup != null) {
            val options = subtitleGroup.options.filterIsInstance<AVMediaSelectionOption>()
            subtitleTracks = options.mapIndexed { index, opt ->
                PlayerTrackOption(index = index, label = opt.displayName)
            }
            val selected = item.selectedMediaOptionInMediaSelectionGroup(subtitleGroup)
            selectedSubtitleIndex = options.indexOfFirst { it == selected }.takeIf { it >= 0 }
        }
    }

    fun setPlayWhenReady(play: Boolean) {
        desiredPlayWhenReady = play
        if (play) {
            avPlayer.play()
            if (desiredSpeed != 1f) avPlayer.rate = desiredSpeed
        } else {
            avPlayer.pause()
            UIApplication.sharedApplication.idleTimerDisabled = false
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        desiredSpeed = speed
        if (desiredPlayWhenReady && isReady) {
            avPlayer.rate = speed
        }
    }

    fun setPlayerVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        volume = clamped
        avPlayer.volume = clamped
    }

    fun seekTo(targetMs: Long) {
        val clamped = targetMs.coerceAtLeast(0L)
        positionMs = clamped
        val time = CMTimeMakeWithSeconds(clamped / 1_000.0, preferredTimescale = 600)
        avPlayer.seekToTime(time)
    }

    fun selectAudioTrack(index: Int) {
        val item = avPlayer.currentItem ?: return
        val group = item.asset.mediaSelectionGroupForMediaCharacteristic(AVMediaCharacteristicAudible) ?: return
        val option = group.options.filterIsInstance<AVMediaSelectionOption>().getOrNull(index) ?: return
        item.selectMediaOption(option, inMediaSelectionGroup = group)
        selectedAudioIndex = index
    }

    fun selectSubtitleTrack(index: Int?) {
        val item = avPlayer.currentItem ?: return
        val group = item.asset.mediaSelectionGroupForMediaCharacteristic(AVMediaCharacteristicLegible) ?: return
        val option = index?.let { group.options.filterIsInstance<AVMediaSelectionOption>().getOrNull(it) }
        item.selectMediaOption(option, inMediaSelectionGroup = group)
        selectedSubtitleIndex = index
    }

    private fun createAsset(
        url: String,
        headers: Map<String, String>,
        options: Map<Any?, Any?>?,
        isAlloha: Boolean,
        useHlsProxy: Boolean,
    ): AVURLAsset? {
        if (url.startsWith(INLINE_HLS_DATA_PREFIX, ignoreCase = true)) {
            return createInlineHlsAsset(url, options)
        }
        val localPath = when {
            url.startsWith("file://", ignoreCase = true) ->
                NSURL.URLWithString(url)?.path ?: url.removePrefix("file://")
            url.startsWith("/") -> url
            else -> null
        }
        return when {
            localPath != null -> createLocalAsset(localPath)
            useHlsProxy -> createProxyAsset(url, headers, isAlloha)
            else -> NSURL.URLWithString(url)?.let { AVURLAsset(uRL = it, options = options) }
        }
    }

    private fun createInlineHlsAsset(
        url: String,
        options: Map<Any?, Any?>?,
    ): AVURLAsset? {
        val encoded = url.substring(INLINE_HLS_DATA_PREFIX.length)
        val bytes = runCatching { Base64.Default.decode(encoded) }.getOrNull() ?: return null
        val inlineUrl = NSURL.URLWithString(INLINE_HLS_CUSTOM_URL) ?: return null
        val delegate = InlineHlsResourceLoaderDelegate(bytes)
        resourceLoaderDelegate = delegate
        return AVURLAsset(uRL = inlineUrl, options = options).apply {
            resourceLoader.setDelegate(delegate, queue = dispatch_get_main_queue())
        }
    }

    private fun createLocalAsset(localPath: String): AVURLAsset? {
        val resolvedPath = resolveExistingLocalPath(localPath) ?: return null
        if (!resolvedPath.substringBefore('?').endsWith(".m3u8", ignoreCase = true)) {
            return AVURLAsset(uRL = NSURL.fileURLWithPath(resolvedPath), options = null)
        }
        val baseDir = resolvedPath.substringBeforeLast('/')
        val fileName = resolvedPath.substringAfterLast('/')
        val server = IosLocalHlsHttpServer(baseDir)
        val httpUrl = runCatching { server.start() }
            .getOrNull()
            ?.let { NSURL.URLWithString(server.urlFor(fileName)) }
        if (httpUrl == null) {
            server.stop()
            return null
        }
        localHlsServer = server
        return AVURLAsset(uRL = httpUrl, options = null)
    }

    private fun createProxyAsset(
        url: String,
        headers: Map<String, String>,
        isAlloha: Boolean,
    ): AVURLAsset? {
        val proxy = IosHlsProxyHttpServer(baseHeaders = headers, isAlloha = isAlloha)
        val proxyUrl = runCatching { proxy.start() }
            .getOrNull()
            ?.let { NSURL.URLWithString(proxy.proxyUrlFor(url)) }
        if (proxyUrl == null) {
            proxy.stop()
            return null
        }
        hlsProxyServer = proxy
        return AVURLAsset(uRL = proxyUrl, options = null)
    }

    private fun shouldUseHlsProxy(
        url: String,
        headers: Map<String, String>,
        isAlloha: Boolean,
    ): Boolean {
        val isRemoteHttp =
            (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) &&
                !url.startsWith("http://127.0.0.1", ignoreCase = true) &&
                !url.startsWith("http://localhost", ignoreCase = true)
        if (!isRemoteHttp) return false
        if (isAlloha) return true
        if (headers.isEmpty()) return false
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        return clean.endsWith(".m3u8") || clean.endsWith(".m3u") || clean.contains(".m3u8/")
    }

    /**
     * Проверяет существование локального файла; при смене UUID контейнера iOS после переустановки
     * переякоривает путь внутри `Documents/video_downloads/` на текущий каталог Documents.
     */
    private fun resolveExistingLocalPath(rawPath: String): String? {
        val fm = NSFileManager.defaultManager
        if (fm.fileExistsAtPath(rawPath)) return rawPath
        val markerIdx = rawPath.indexOf(VIDEO_DOWNLOADS_MARKER)
        if (markerIdx < 0) return null
        val relativeSuffix = rawPath.substring(markerIdx + VIDEO_DOWNLOADS_MARKER.length)
        val docsUrl = fm.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL
            ?: return null
        val docsPath = docsUrl.path ?: return null
        val reanchored = "$docsPath/video_downloads/$relativeSuffix"
        return reanchored.takeIf { fm.fileExistsAtPath(it) }
    }

    fun release() {
        UIApplication.sharedApplication.idleTimerDisabled = false
        clearItemObservers()
        resourceLoaderDelegate = null
        localHlsServer?.stop()
        localHlsServer = null
        hlsProxyServer?.stop()
        hlsProxyServer = null
        timeObserverToken?.let { avPlayer.removeTimeObserver(it) }
        timeObserverToken = null
        avPlayer.pause()
        avPlayer.replaceCurrentItemWithPlayerItem(null)
    }

    private companion object {
        const val TIME_OBSERVER_INTERVAL_SEC = 0.25
        const val INLINE_HLS_DATA_PREFIX = "data:application/x-mpegURL;base64,"
        const val INLINE_HLS_CUSTOM_URL = "yummy-inline://master.m3u8"
        const val VIDEO_DOWNLOADS_MARKER = "/Documents/video_downloads/"
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class InlineHlsResourceLoaderDelegate(private val playlistBytes: ByteArray) :
    NSObject(),
    AVAssetResourceLoaderDelegateProtocol {
    override fun resourceLoader(
        resourceLoader: AVAssetResourceLoader,
        shouldWaitForLoadingOfRequestedResource: AVAssetResourceLoadingRequest,
    ): Boolean {
        val data = playlistBytes.usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = playlistBytes.size.toULong())
        }
        shouldWaitForLoadingOfRequestedResource.contentInformationRequest?.apply {
            contentType = "application/vnd.apple.mpegurl"
            contentLength = playlistBytes.size.toLong()
            byteRangeAccessSupported = true
        }
        shouldWaitForLoadingOfRequestedResource.dataRequest?.respondWithData(data)
        shouldWaitForLoadingOfRequestedResource.finishLoading()
        return true
    }
}
