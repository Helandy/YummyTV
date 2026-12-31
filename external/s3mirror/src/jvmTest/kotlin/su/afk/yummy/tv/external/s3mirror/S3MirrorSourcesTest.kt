package su.afk.yummy.tv.external.s3mirror

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleProvider
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorConfig
import su.afk.yummy.tv.core.model.anime.utils.StaticAssetMirrorConfig
import su.afk.yummy.tv.core.model.anime.utils.StillMirrorConfig
import su.afk.yummy.tv.core.network.yummy.StaticMirrorCatalogSearchQuery
import su.afk.yummy.tv.core.testing.BaseUnitTest
import java.io.IOException
import java.nio.file.Files

class S3MirrorSourcesTest : BaseUnitTest() {

    @Test
    fun `only public home feed is mapped to the catalog`() {
        val source = S3YaniMirrorSourceImpl(mockk())
        assertEquals("catalog/feed.json", source.resolveRelativePath("/yani/feed"))
        assertNull(source.resolveRelativePath("/yani/video/last-watches"))
    }

    @Test
    fun `runtime config prefers remote varioqub base url over built-in`() {
        val remoteProvider = fakeToggleProvider("https://cdn.example.org/yummytv/, https://s3.twcstorage.ru/bucket")
        val cfg = S3MirrorRuntimeConfig("https://fallback.example.org", remoteProvider)
        assertEquals(
            listOf("https://cdn.example.org/yummytv", "https://s3.twcstorage.ru/bucket"),
            cfg.effectiveBaseUrls(),
        )

        val emptyRemote = fakeToggleProvider("   ")
        val cfgBuiltIn = S3MirrorRuntimeConfig("https://fallback.example.org/", emptyRemote)
        assertEquals(listOf("https://fallback.example.org"), cfgBuiltIn.effectiveBaseUrls())
    }

    @Test
    fun `endpoint selector demotes unavailable mirror for current session only`() {
        val urls = listOf("https://cf.example.org", "https://vps.example.org")
        val session1 = S3MirrorEndpointSelector { urls }

        assertEquals(listOf("https://cf.example.org", "https://vps.example.org"), session1.orderedBaseUrls())
        session1.markUnavailable("https://cf.example.org")
        assertEquals(listOf("https://vps.example.org", "https://cf.example.org"), session1.orderedBaseUrls())

        // Новый экземпляр (новый запуск приложения) снова начинает с Cloudflare.
        val session2 = S3MirrorEndpointSelector { urls }
        assertEquals(listOf("https://cf.example.org", "https://vps.example.org"), session2.orderedBaseUrls())
    }

    @Test
    fun `http client switches from cf to vps on failure and remembers for subsequent calls, but 404 does not demote`() =
        runTest {
            val urls = listOf("https://cf.example.org", "https://vps.example.org")
            val selector = S3MirrorEndpointSelector { urls }
            val requested = mutableListOf<String>()
            val callFactory = Call.Factory { request ->
                val url = request.url.toString()
                requested += url
                fakeCall(request) {
                    when {
                        url == "https://cf.example.org/missing.json" -> response(request, 404, "")
                        url == "https://vps.example.org/missing.json" -> response(request, 200, "from-vps-404")
                        url.startsWith("https://cf.example.org/") -> throw IOException("CF blocked")
                        else -> response(request, 200, "from-vps")
                    }
                }
            }
            val client = OkHttpS3MirrorHttpClient(callFactory, selector)

            // 404 на CF не понижает CF.
            assertEquals("from-vps-404", client.fetchText("missing.json").getOrThrow())
            assertEquals(
                listOf("https://cf.example.org/a.json", "https://vps.example.org/a.json"),
                client.candidateUrls("a.json"),
            )

            // Транспортный сбой на CF переключает на VPS и запоминает порядок.
            assertEquals("from-vps", client.fetchText("first.json").getOrThrow())
            assertEquals(
                listOf("https://vps.example.org/b.json", "https://cf.example.org/b.json"),
                client.candidateUrls("b.json"),
            )

            // Следующий запрос сразу идёт на VPS, не дёргая CF.
            requested.clear()
            assertEquals("from-vps", client.fetchText("second.json").getOrThrow())
            assertEquals(listOf("https://vps.example.org/second.json"), requested)
        }

    @Test
    fun `poster fallback registrar registers posters, stills and static asset urls`() {
        val client = FakeS3MirrorHttpClient(baseUrls = listOf("https://s3.twcstorage.ru/yummytv"))
        val registrar = S3PosterFallbackRegistrar(
            httpClient = client,
            baseUrlsProvider = { listOf("https://s3.twcstorage.ru/yummytv") },
            preferFirst = true,
            preferStillsFirst = false,
        )
        try {
            registrar.register()
            assertEquals(true, PosterMirrorConfig.preferExtraFirst)
            assertEquals(false, StillMirrorConfig.preferExtraFirst)
            assertEquals(
                listOf("https://s3.twcstorage.ru/yummytv/posters/mega/42.avif"),
                PosterMirrorConfig.extraFallbackProvider?.invoke("42"),
            )
            assertEquals(
                listOf("https://s3.twcstorage.ru/yummytv/still/a3/a3d2884b938c7aba8249.avif"),
                StillMirrorConfig.extraFallbackProvider?.invoke("a3d2884b938c7aba8249"),
            )
            assertEquals(
                listOf("https://s3.twcstorage.ru/yummytv/static/halloween-avatar-decor.webp"),
                StaticAssetMirrorConfig.candidateUrls("halloween-avatar-decor.webp"),
            )
        } finally {
            PosterMirrorConfig.extraFallbackProvider = null
            PosterMirrorConfig.extraMirrorBaseUrls = emptyList()
            PosterMirrorConfig.preferExtraFirst = false
            StillMirrorConfig.extraFallbackProvider = null
            StillMirrorConfig.preferExtraFirst = false
            StaticAssetMirrorConfig.urlProvider = null
        }
    }

    @Test
    fun `tmdb and yani mirror sources resolve sharded s3 paths`() = runTest {
        val client = FakeS3MirrorHttpClient(
            texts = mapOf(
                "tmdb/91/52991.json" to """{"malId":52991}""",
                "catalog/anime/details/05/105.json" to """{"response":{"anime_id":105}}""",
                "tenrai/91/52991.json" to """{"malId":52991,"episodes":[]}""",
            ),
        )
        val tmdb = S3TmdbMetadataSourceImpl(client)
        assertEquals("""{"malId":52991}""", tmdb.fetchEpisodesJson(52991))
        assertNull(tmdb.fetchEpisodesJson(0))

        val yani = S3YaniMirrorSourceImpl(client)
        assertEquals("""{"response":{"anime_id":105}}""", yani.fetchMirrorJson("/yani/anime/105"))
        assertEquals("""{"malId":52991,"episodes":[]}""", yani.fetchMirrorJson("/episode-flags/52991"))
        assertNull(yani.fetchMirrorJson("/unknown/path"))
    }

    @Test
    fun `catalog search source parses json index and filters locally`() = runTest {
        val rawIndex = """{"items":[{"id":1,"t":"Фрирен","tr":{"en":"Frieren"},"y":2023,"r":9.1}]}"""
        val client = FakeS3MirrorHttpClient(
            bytes = mapOf("catalog/search-index.json" to rawIndex.toByteArray(Charsets.UTF_8)),
        )
        val search = S3CatalogSearchSourceImpl(client, cacheDirPath = null)
        val hits = search.search(StaticMirrorCatalogSearchQuery(q = "frieren", language = "en"))
        assertEquals(1, hits?.size)
        assertEquals("Frieren", hits?.first()?.title)
    }

    @Test
    fun `availability source reads ongoing json, completed shard and mirrors json`() = runTest {
        val ongoingJson = """{"10":{"malId":10,"sources":[]}}"""
        val mirrorsJson = """{"anistar":["https://anistar.example/"]}"""
        val client = FakeS3MirrorHttpClient(
            bytes = mapOf(
                "availability/ongoing.json" to ongoingJson.toByteArray(Charsets.UTF_8),
                "availability/mirrors.json" to mirrorsJson.toByteArray(Charsets.UTF_8),
            ),
            texts = mapOf(
                "availability/05/105.json" to """{"malId":105,"sources":[]}""",
            ),
        )
        val source = S3AvailabilitySourceImpl(client, cacheDirPath = null)
        val ongoingEntry = Json.parseToJsonElement(source.fetchAvailabilityJson(10)!!).jsonObject
        assertEquals(10, ongoingEntry["malId"]?.jsonPrimitive?.int)
        assertEquals("""{"malId":105,"sources":[]}""", source.fetchAvailabilityJson(105))
        assertEquals(mapOf("anistar" to listOf("https://anistar.example")), source.fetchMirrors())
    }

    @Test
    fun `cold start reuses fresh disk cache without hitting network and refreshes after clock rollback`() = runTest {
        val cacheDir = Files.createTempDirectory("s3-cache-test").toFile()
        try {
            val rawIndex = """{"items":[{"id":1,"t":"Фрирен","y":2023,"r":9.1}]}"""
            var networkCalls = 0
            var now = 10_000L
            val client = object : S3MirrorHttpClient {
                override fun candidateUrls(relativePath: String) = emptyList<String>()
                override suspend fun fetchText(relativePath: String) = Result.failure<String>(NoSuchElementException())
                override suspend fun fetchBytes(relativePath: String) =
                    Result.failure<ByteArray>(NoSuchElementException())
                override suspend fun fetchBytesConditional(
                    relativePath: String,
                    ifNoneMatch: String?,
                ): Result<ConditionalBytesResult> {
                    networkCalls++
                    return Result.success(
                        ConditionalBytesResult.Content(rawIndex.toByteArray(Charsets.UTF_8), etag = "\"v1\""),
                    )
                }
            }

            // Первый запуск: скачивает с сети и сохраняет на диск.
            val firstInstance =
                S3CatalogSearchSourceImpl(
                    client,
                    cacheDirPath = cacheDir.absolutePath,
                    refreshTtlMs = 60_000L,
                    nowMs = {
                        now
                    },
                )
            assertEquals(1, firstInstance.search(StaticMirrorCatalogSearchQuery())?.size)
            assertEquals(1, networkCalls)

            // Холодный старт нового экземпляра в пределах TTL: читает с диска без сетевого запроса.
            now += 30_000L
            val secondInstance =
                S3CatalogSearchSourceImpl(
                    client,
                    cacheDirPath = cacheDir.absolutePath,
                    refreshTtlMs = 60_000L,
                    nowMs = {
                        now
                    },
                )
            assertEquals(1, secondInstance.search(StaticMirrorCatalogSearchQuery())?.size)
            assertEquals(1, networkCalls)

            // Откат системных часов назад: запись с checkedAt из будущего считается протухшей -> идёт в сеть.
            now = 5_000L
            val thirdInstance =
                S3CatalogSearchSourceImpl(
                    client,
                    cacheDirPath = cacheDir.absolutePath,
                    refreshTtlMs = 60_000L,
                    nowMs = {
                        now
                    },
                )
            assertEquals(1, thirdInstance.search(StaticMirrorCatalogSearchQuery())?.size)
            assertEquals(2, networkCalls)
        } finally {
            cacheDir.deleteRecursively()
        }
    }

    private fun fakeToggleProvider(value: String): FeatureToggleProvider = object : FeatureToggleProvider {
        override fun isEnabled(flag: FeatureFlag.BooleanFlag): Boolean = flag.defaultValue
        override fun getString(flag: FeatureFlag.StringFlag): String = value
    }

    private fun response(
        request: Request,
        code: Int,
        body: String,
    ): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("HTTP $code")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()

    private fun fakeCall(
        request: Request,
        block: () -> Response,
    ): Call = mockk(relaxed = true) {
        every { request() } returns request
        every { execute() } answers { block() }
    }

    private class FakeS3MirrorHttpClient(
        private val baseUrls: List<String> = listOf("https://s3.example.org/bucket"),
        private val texts: Map<String, String> = emptyMap(),
        private val bytes: Map<String, ByteArray> = emptyMap(),
    ) : S3MirrorHttpClient {
        override fun candidateUrls(relativePath: String): List<String> =
            baseUrls.map { "$it/${relativePath.trimStart('/')}" }

        override suspend fun fetchText(relativePath: String): Result<String> =
            texts[relativePath]?.let { Result.success(it) } ?: Result.failure(NoSuchElementException(relativePath))

        override suspend fun fetchBytes(relativePath: String): Result<ByteArray> =
            bytes[relativePath]?.let { Result.success(it) } ?: Result.failure(NoSuchElementException(relativePath))

        override suspend fun fetchBytesConditional(
            relativePath: String,
            ifNoneMatch: String?,
        ): Result<ConditionalBytesResult> =
            bytes[relativePath]?.let { Result.success(ConditionalBytesResult.Content(it, etag = "\"v1\"")) }
                ?: Result.failure(NoSuchElementException(relativePath))
    }
}
