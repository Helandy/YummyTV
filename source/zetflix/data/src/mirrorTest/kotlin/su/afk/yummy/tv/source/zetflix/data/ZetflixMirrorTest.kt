package su.afk.yummy.tv.source.zetflix.data

import androidx.test.platform.app.InstrumentationRegistry
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import su.afk.yummy.tv.external.s3mirror.BuildConfig
import su.afk.yummy.tv.external.s3mirror.OkHttpS3MirrorHttpClient
import su.afk.yummy.tv.external.s3mirror.S3AvailabilitySourceImpl
import su.afk.yummy.tv.external.s3mirror.S3MirrorEndpointSelector
import su.afk.yummy.tv.source.zetflix.data.network.ZetflixBrowser
import su.afk.yummy.tv.source.zetflix.data.repository.ZetflixRepositoryImpl
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixStreamsResult
import su.afk.yummy.tv.source.zetflix.domain.model.ZetflixTarget

class ZetflixMirrorTest {
    @Test
    fun publishedMovie() = runBlocking {
        val id = InstrumentationRegistry.getArguments().getString("zetflixMal")?.toIntOrNull()
        assumeTrue(id != null)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val local = InstrumentationRegistry.getArguments().getString("zetflixFixture") == "true"
        val endpoints = if (local) listOf("https://fixture.invalid") else BuildConfig.S3_MIRROR_BASE_URL.split(',').map { it.trim().trimEnd('/') }.filter { it.isNotBlank() }
        check(endpoints.isNotEmpty())
        val client = OkHttpClient.Builder().apply {
            if (local) addInterceptor { chain ->
                val request = chain.request()
                val path = request.url.encodedPath.removePrefix("/")
                val data = context.assets.open(path).use { it.readBytes() }
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                    .body(data.toResponseBody()).build()
            }
        }.build()
        for (endpoint in endpoints) {
            val http = OkHttpS3MirrorHttpClient(
                client, S3MirrorEndpointSelector { listOf(endpoint) },
                { if (local) null else BuildConfig.S3_MIRROR_HEADER_NAME },
                { if (local) null else BuildConfig.S3_MIRROR_TOKEN },
            )
            val mirror = S3AvailabilitySourceImpl(http, null)
            val sources = JSONObject(checkNotNull(mirror.fetchAvailabilityJson(checkNotNull(id)))).getJSONArray("sources")
            val source = (0 until sources.length()).map { sources.getJSONObject(it) }.single { it.getString("sourceId") == "zetflix" }
            val key = source.getString("key").split(':')
            check(key[0] == "kp" && key[2] == "0")
            val voice = source.getJSONArray("variants").getJSONObject(0).getString("title")
            val target = ZetflixTarget("kp", key[1], 0, "1", voice, source.getString("url"))
            HttpClient(OkHttp).use { ktor ->
                val repository = ZetflixRepositoryImpl(ktor, ZetflixBrowser(context, OkHttpClient()))
                val result = repository.resolveStreams(target)
                check(result is ZetflixStreamsResult.Success) { "Cannot resolve on mirror ${endpoints.indexOf(endpoint)}" }
                ZetflixDeviceTest().verifyPlayback(result.streams)
            }
        }
    }
}
