package su.afk.yummy.tv.source.zetflix.data

import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.junit.Assume.assumeTrue
import org.junit.Test
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixBrowser
import su.afk.yummy.tv.source.zetflix.data.utils.parseZetflixPlaylist
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreams
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget

class ZetflixDeviceTest {
    @Test
    fun liveMovie() = runBlocking {
        val kp = InstrumentationRegistry.getArguments().getString("zetflixKp")?.toLongOrNull()
        assumeTrue(kp != null)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val browser = ZetflixBrowser(context, OkHttpClient())
        val host = checkNotNull(browser.resolveMirror("https://zet-flix.online/serials/"))
        val stream = checkNotNull(
            browser.load(
                "$host/iplayer/videodb.php?kp=$kp",
                true,
            ) { null },
        ) { "No HLS playlist" }
        verifyPlayback(stream)
    }

    internal suspend fun verifyPlayback(stream: ZetflixStreams) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        withContext(Dispatchers.Main) {
            val factory = DefaultHttpDataSource.Factory().setDefaultRequestProperties(stream.headers)
            // Повторяем выбор декодера из PlayerExoPlayerFactory для эмуляторов.
            val renderers = DefaultRenderersFactory(context)
            if (android.os.Build.HARDWARE in setOf("ranchu", "goldfish")) {
                renderers.setMediaCodecSelector { mime, secure, tunnel ->
                    MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunnel).sortedBy { it.hardwareAccelerated }
                }
            }
            val player = ExoPlayer.Builder(context, renderers).setMediaSourceFactory(DefaultMediaSourceFactory(factory)).build()
            try {
                player.volume = 0f
                player.setMediaItem(MediaItem.fromUri(stream.url))
                player.prepare()
                player.play()
                withTimeout(45000) {
                    while (player.currentPosition < 2500) {
                        check(player.playerError == null) { player.playerError!!.errorCodeName }
                        delay(250)
                    }
                }
                check(player.videoFormat != null && player.audioFormat != null)
                player.seekTo(60000)
                withTimeout(20000) {
                    while (player.currentPosition < 62000) delay(250)
                }
            } finally {
                player.release()
            }
        }
    }

    @Test
    fun liveSeasonMetadata() = runBlocking {
        val kp = InstrumentationRegistry.getArguments().getString("zetflixSeasonKp")?.toLongOrNull()
        assumeTrue(kp != null)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val target = ZetflixTarget("kp", kp.toString(), 1, "1", "Wakanim", "https://zet-flix.online/serials/")
        val browser = ZetflixBrowser(context, OkHttpClient())
        val host = checkNotNull(browser.resolveMirror(target.catalogUrl))
        val stream = browser.load(
            "$host/iplayer/videodb.php?kp=$kp&season=1",
            false,
        ) { script ->
            val qualities = parseZetflixPlaylist(script, target)
            qualities.values.lastOrNull()?.let { ZetflixStreams(it, emptyMap(), qualities) }
        }
        checkNotNull(stream)
        check(stream.qualities.keys.containsAll(listOf("360p", "720p", "1080p")))
    }
}
