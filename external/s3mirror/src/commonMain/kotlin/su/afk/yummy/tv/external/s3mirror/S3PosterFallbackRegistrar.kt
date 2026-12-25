package su.afk.yummy.tv.external.s3mirror

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorConfig
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer
import su.afk.yummy.tv.core.model.anime.utils.StaticAssetMirrorConfig
import su.afk.yummy.tv.core.model.anime.utils.StillMirrorConfig
import su.afk.yummy.tv.core.network.yummy.StaticMirrorAuthConfig

/**
 * Регистрирует S3/CDN-зеркало как источник постеров (`posters/mega/<id>.avif`), кадров серий (`still/<shard>/<hash>.avif`),
 * сезонного декора (`static/<file>`) и синхронизирует [StaticMirrorAuthConfig] (защитный заголовок и session-failover).
 */
class S3PosterFallbackRegistrar(
    private val httpClient: S3MirrorHttpClient,
    private val baseUrlsProvider: () -> List<String>,
    private val preferFirst: Boolean,
    private val preferStillsFirst: Boolean = false,
    private val headerNameProvider: () -> String? = { null },
    private val tokenProvider: () -> String? = { null },
    private val onMirrorFailure: ((String) -> Unit)? = null,
    private val featureToggleUpdateObserver: FeatureToggleUpdateObserver? = null,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : PosterMirrorFallbackInitializer {

    private val stateLock = S3Lock()
    private var observingUpdates: Boolean = false
    private var lastAppliedUrls: List<String>? = null

    override fun register() {
        applyCurrentConfig(forceRefresh = true)
        observeConfigUpdatesIfNeeded()
        probeInBackground()
    }

    /** Заранее выясняет, какое зеркало живо, чтобы первый JSON в деталке тайтла не ждал таймаута упавшего. */
    private fun probeInBackground() {
        if (baseUrlsProvider().size < 2) return
        scope.launch { runCatching { httpClient.probeEndpoints() } }
    }

    private fun observeConfigUpdatesIfNeeded() {
        val observer = featureToggleUpdateObserver ?: return
        val started = stateLock.withLock {
            if (observingUpdates) {
                false
            } else {
                observingUpdates = true
                true
            }
        }
        if (!started) return
        scope.launch {
            observer.updates.collectLatest {
                applyCurrentConfig(forceRefresh = false)
            }
        }
    }

    private fun applyCurrentConfig(forceRefresh: Boolean) {
        val baseUrls = baseUrlsProvider()
        val headerName = headerNameProvider()?.trim()?.takeIf { it.isNotEmpty() }
        val token = tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }
        StaticMirrorAuthConfig.baseUrls = baseUrls
        StaticMirrorAuthConfig.headerName = headerName
        StaticMirrorAuthConfig.token = token
        StaticMirrorAuthConfig.onMirrorFailure = if (baseUrls.size > 1) onMirrorFailure else null

        val previous = stateLock.withLock {
            val prev = lastAppliedUrls
            lastAppliedUrls = baseUrls
            prev
        }
        if (baseUrls.isEmpty()) {
            PosterMirrorConfig.extraFallbackProvider = null
            PosterMirrorConfig.extraMirrorBaseUrls = emptyList()
            PosterMirrorConfig.preferExtraFirst = false
            StillMirrorConfig.extraFallbackProvider = null
            StillMirrorConfig.preferExtraFirst = false
            StaticAssetMirrorConfig.urlProvider = null
            return
        }
        if (!forceRefresh && previous == baseUrls) return

        PosterMirrorConfig.extraMirrorBaseUrls = baseUrls
        PosterMirrorConfig.preferExtraFirst = preferFirst
        PosterMirrorConfig.extraFallbackProvider = { posterId ->
            httpClient.candidateUrls("posters/mega/$posterId.avif")
        }

        StillMirrorConfig.preferExtraFirst = preferStillsFirst
        StillMirrorConfig.extraFallbackProvider = { stillHash ->
            val normalized = stillHash.lowercase()
            httpClient.candidateUrls("still/${normalized.take(2)}/$normalized.avif")
        }

        StaticAssetMirrorConfig.urlProvider = { fileName ->
            httpClient.candidateUrls("static/$fileName")
        }
    }
}
