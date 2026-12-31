package su.afk.yummy.tv.data.update.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import su.afk.yummy.tv.data.update.UpdateConfig
import su.afk.yummy.tv.data.update.dto.GitHubReleaseDto
import su.afk.yummy.tv.data.update.dto.GitHubReleasePage

internal class GitHubReleaseSource(
    private val client: HttpClient,
    private val parser: ReleaseHtmlParser,
    private val json: Json,
) {
    private val path = "/${UpdateConfig.GITHUB_OWNER}/${UpdateConfig.GITHUB_REPO}/releases"

    @kotlin.concurrent.Volatile
    private var apiRetryAtMillis = 0L

    suspend fun latest(): GitHubReleaseDto = withContext(Dispatchers.Default) {
        val response = api("/latest")
        if (response == null) {
            parser.latest(html("/latest"))
        } else {
            json.decodeFromString<GitHubReleaseDto>(response.bodyAsText())
        }
    }

    suspend fun apk(tag: String) = withContext(Dispatchers.Default) {
        parser.apk(html("/expanded_assets/$tag"), tag)
    }

    suspend fun page(number: Int): GitHubReleasePage = withContext(Dispatchers.Default) {
        require(number > 0)
        val response = api("?per_page=10&page=$number")
        if (response == null) {
            parser.page(html(if (number == 1) "" else "?page=$number"))
        } else {
            GitHubReleasePage(
                releases = json.decodeFromString(response.bodyAsText()),
                hasNext = response.headers.getAll("Link").orEmpty().any { "rel=\"next\"" in it },
            )
        }
    }

    // null разрешает HTML только при исчерпанном лимите GitHub API.
    private suspend fun api(suffix: String): HttpResponse? {
        check(UpdateConfig.GITHUB_OWNER.isNotBlank() && UpdateConfig.GITHUB_REPO.isNotBlank())
        if (kotlin.time.Clock.System.now().toEpochMilliseconds() < apiRetryAtMillis) return null
        val response = client.get("https://api.github.com/repos$path$suffix") {
            expectSuccess = false
            header("Accept", "application/vnd.github+json")
        }
        if (response.status.isSuccess()) return response
        val exhausted = response.headers["X-RateLimit-Remaining"] == "0"
        val retrySeconds = response.headers["Retry-After"]?.toLongOrNull()
        val limited = response.status == HttpStatusCode.TooManyRequests ||
            (
                response.status == HttpStatusCode.Forbidden &&
                    (
                        exhausted || retrySeconds != null ||
                            response.bodyAsText().contains("rate limit", ignoreCase = true)
                        )
                )
        check(limited) { "GitHub API HTTP ${response.status.value}" }

        // Не повторяем запросы API на следующих страницах до сброса лимита.
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val reset = response.headers["X-RateLimit-Reset"]?.toLongOrNull()?.times(1000)
        val retry = retrySeconds?.let { now + it * 1000 }
        apiRetryAtMillis = listOfNotNull(reset?.takeIf { exhausted }, retry)
            .filter { it > now }.maxOrNull() ?: (now + 60_000L)
        return null
    }

    private suspend fun html(suffix: String): String {
        val response = client.get(UpdateConfig.ORIGIN + path + suffix) { header("Accept", "text/html") }
        check(response.status.isSuccess())
        return response.bodyAsText()
    }
}
