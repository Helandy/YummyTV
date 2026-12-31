package su.afk.yummy.tv.core.network.guard

import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import java.io.File

/**
 * Сторож сети: клиенты создаются только в `core/network`, а User-Agent задаётся только в известных местах. Новый `OkHttpClient.Builder()`, Ktor `HttpClient(...)`
 * или `HttpURLConnection` в другом модуле получил бы свой пул, DNS и таймауты в обход приложения. Клиент берут через DI
 * (базовый `OkHttpClient`, `@StreamingOkHttp`, `@DownloadOkHttp`, `@AllohaOkHttp`, Ktor-квалификаторы) и собирают
 * через `okHttpKtorClient`.
 */
class HttpClientGuardTest : BaseUnitTest() {

    @Test
    fun `network clients are created only in core network`() {
        val networkModule = repositoryRoot().resolve("core/network")
        val violations = sourceFiles()
            .filterNot { it.startsWith(networkModule) }
            .flatMap { file -> violationsIn(file, RULES) }
            .toList()

        assertTrue(
            "Клиенты создаются вне core/network (используйте DI и okHttpKtorClient):\n" +
                violations.joinToString("\n") { "  ${it.path}: ${it.rule}" },
            violations.isEmpty(),
        )
    }

    @Test
    fun `user agents are defined only in the known places`() {
        val violations = sourceFiles()
            .flatMap { file -> violationsIn(file, USER_AGENT_RULES) }
            .filterNot { violation ->
                USER_AGENT_ALLOWED.any { violation.path.endsWith(it.pathSuffix) && violation.rule == it.rule }
            }
            .toList()

        assertTrue(
            "User-Agent задан вне известных мест (профиль настроек, Alloha, Moon, Zetflix iOS; " +
                "заголовок берите из HttpHeaderNames):\n" +
                violations.joinToString("\n") { "  ${it.path}: ${it.rule}" },
            violations.isEmpty(),
        )
    }

    @Test
    fun `the scan sees the project sources`() {
        val files = sourceFiles().toList()

        val sets = files.map { it.invariantPath().substringAfterLast("/src/").substringBefore('/') }.toSet()
        for (name in listOf("main", "commonMain", "androidMain", "jvmMain", "desktopMain", "iosMain")) {
            assertTrue("Не проверяется $name", name in sets)
        }
        assertTrue("Сторож не нашёл исходники (${files.size})", files.size > 200)
    }

    @Test
    fun `test fixtures do not trigger production rules`() {
        for (name in listOf("test", "commonTest", "jvmTest", "androidHostTest", "desktopTest", "testFixtures")) {
            assertTrue(name, !PRODUCTION_SOURCE.containsMatchIn("/src/$name/kotlin/Test.kt"))
        }
    }

    @Test
    fun `rules catch every way to create a client`() {
        val samples = mapOf(
            "OkHttpClient.Builder().build()" to "OkHttpClient.Builder()",
            "val c = OkHttpClient()" to "OkHttpClient()",
            "HttpClient(OkHttp) { }" to "Ktor HttpClient(...)",
            "HttpClient(CIO) { }" to "Ktor HttpClient(...)",
            "url.openConnection()" to "openConnection()",
            "val c: HttpURLConnection" to "HttpURLConnection",
            "DefaultHttpDataSource.Factory()" to "DefaultHttpDataSource",
            "URL(x).openStream()" to "URL.openStream()",
        )

        samples.forEach { (code, rule) ->
            assertTrue("Не поймано: $code", RULES.any { it.first == rule && it.second.containsMatchIn(code) })
        }
        assertTrue(
            "PlayerHttpClient — не клиент",
            RULES.none {
                it.second.containsMatchIn("class KtorPlayerHttpClient(")
            },
        )
    }

    private class Violation(
        val path: String,
        val rule: String,
    )

    private class Allowed(
        val pathSuffix: String,
        val rule: String,
        val reason: String,
    )

    private fun violationsIn(
        file: File,
        rules: List<Pair<String, Regex>>,
    ): List<Violation> {
        val code = file.readText().withoutComments()
        return rules.filter { (_, regex) -> regex.containsMatchIn(code) }
            .map { (rule, _) -> Violation(file.invariantPath(), rule) }
    }

    private fun sourceFiles(): Sequence<File> = repositoryRoot().walkTopDown()
        .onEnter { it.name !in SKIPPED_DIRS }
        .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
        .filter { PRODUCTION_SOURCE.containsMatchIn(it.invariantPath()) }

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) dir = dir.parentFile
        return requireNotNull(dir) { "Не найден корень репозитория (settings.gradle.kts)" }
    }

    private fun File.invariantPath(): String = path.replace(File.separatorChar, '/')

    private fun String.withoutComments(): String = replace(BLOCK_COMMENT, "").replace(LINE_COMMENT, "")

    private companion object {
        val PRODUCTION_SOURCE = Regex("/src/(main|[^/]+Main)/")
        val SKIPPED_DIRS = setOf("build", ".git", ".gradle", ".idea", "node_modules")
        val BLOCK_COMMENT = Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL)
        val LINE_COMMENT = Regex("(?m)(?<!:)//.*$")

        val RULES: List<Pair<String, Regex>> = listOf(
            "OkHttpClient.Builder()" to Regex("""OkHttpClient\.Builder\(\)"""),
            "OkHttpClient()" to Regex("""(?<![A-Za-z.])OkHttpClient\(\)"""),
            "Ktor HttpClient(...)" to Regex("""(?<![A-Za-z])HttpClient\("""),
            "HttpURLConnection" to Regex("""HttpURLConnection"""),
            "openConnection()" to Regex("""\.openConnection\("""),
            "DefaultHttpDataSource" to Regex("""DefaultHttpDataSource"""),
            "URL.openStream()" to Regex("""\.openStream\(\)"""),
        )

        val USER_AGENT_RULES: List<Pair<String, Regex>> = listOf(
            "браузерный UA (Mozilla/5.0)" to Regex("""Mozilla/5\.0"""),
            "литерал заголовка \"User-Agent\"" to Regex(""""User-Agent""""),
        )

        val USER_AGENT_ALLOWED: List<Allowed> = listOf(
            Allowed(
                pathSuffix = "core/model/src/commonMain/kotlin/su/afk/yummy/tv/" +
                    "core/model/settings/BrowserUserAgentProfile.kt",
                rule = "браузерный UA (Mozilla/5.0)",
                reason = "Закрытый список проверенных профилей: okcdn принимает не любой UA",
            ),
            Allowed(
                pathSuffix = "source/moon/data/src/commonMain/kotlin/su/afk/yummy/tv/" +
                    "source/moon/data/network/MoonApi.kt",
                rule = "браузерный UA (Mozilla/5.0)",
                reason = "Moon: CDN принимает только набор UA + client hints страницы плеера Mikai",
            ),
            Allowed(
                pathSuffix = "source/zetflix/data/src/iosMain/kotlin/su/afk/yummy/tv/" +
                    "source/zetflix/data/network/IosZetflixBrowser.kt",
                rule = "браузерный UA (Mozilla/5.0)",
                reason = "Zetflix iOS: desktop Safari UA для WKWebView и проверки m3u8-манифеста",
            ),
            Allowed(
                pathSuffix = "source/alloha/data/src/androidMain/kotlin/su/afk/yummy/tv/" +
                    "source/alloha/data/extractor/AndroidAllohaPlatformEnvironment.kt",
                rule = "браузерный UA (Mozilla/5.0)",
                reason = "Alloha: системный Android WebView UA без запуска Chromium (и запасной UA)",
            ),
            Allowed(
                pathSuffix = "source/alloha/data/src/desktopMain/kotlin/su/afk/yummy/tv/" +
                    "source/alloha/data/extractor/DesktopAllohaPlatformEnvironment.kt",
                rule = "браузерный UA (Mozilla/5.0)",
                reason = "Alloha: отпечаток браузера Desktop с версией Chrome и платформой ОС",
            ),
            Allowed(
                pathSuffix = "source/alloha/data/src/iosMain/kotlin/su/afk/yummy/tv/" +
                    "source/alloha/data/extractor/IosAllohaPlatformEnvironment.kt",
                rule = "браузерный UA (Mozilla/5.0)",
                reason = "Alloha: отпечаток браузера iOS с версией Chrome",
            ),
            Allowed(
                pathSuffix = "core/common/src/commonMain/kotlin/su/afk/yummy/tv/core/utils/network/HttpHeaderUtils.kt",
                rule = "литерал заголовка \"User-Agent\"",
                reason = "Единственное определение имени заголовка (HttpHeaderNames.USER_AGENT)",
            ),
        )
    }
}
