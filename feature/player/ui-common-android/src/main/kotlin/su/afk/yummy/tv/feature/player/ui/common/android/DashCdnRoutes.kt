package su.afk.yummy.tv.feature.player.ui.common.android

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.util.concurrent.TimeUnit

/** Зеркала только текущего MPD. Адреса разных Representation никогда не объединяются. */
internal class DashCdnRoutes private constructor(private val routes: List<Route>) {
    fun match(url: HttpUrl): Route? = routes.firstOrNull {
        url.port == it.port && url.host in it.hosts && url.encodedPath.startsWith(it.path)
    }

    internal class Route(
        val path: String,
        val port: Int,
        val hosts: List<String>,
    ) {
        private val failedAt = mutableMapOf<String, Long>()

        @Synchronized
        fun markFailed(host: String) {
            failedAt[host] = System.nanoTime()
        }

        @Synchronized
        fun orderedHosts(): List<String> {
            val now = System.nanoTime()
            return hosts.sortedBy { host ->
                failedAt[host]?.let { now - it < RETRY_DELAY_NS } == true
            }
        }
    }

    companion object {
        private val RETRY_DELAY_NS = TimeUnit.MINUTES.toNanos(2)

        fun fromRepresentations(
            groups: Sequence<List<String>>,
            previous: DashCdnRoutes? = null,
        ): DashCdnRoutes? {
            val routes = groups.distinct().mapNotNull { group ->
                val urls = group.mapNotNull { it.toHttpUrlOrNull() }
                val first = urls.firstOrNull() ?: return@mapNotNull null
                val allMirrorsValid = urls.size == group.size && urls.all { it.isValidMirrorFor(first) }
                if (!first.encodedPath.endsWith("/") || !allMirrorsValid) {
                    return@mapNotNull null
                }
                val hosts = urls.map { it.host }.distinct()
                if (hosts.size < 2) return@mapNotNull null
                previous?.routes?.firstOrNull {
                    it.path == first.encodedPath && it.port == first.port && it.hosts == hosts
                } ?: Route(first.encodedPath, first.port, hosts)
            }.sortedByDescending { it.path.length }.toList()
            if (routes.isEmpty()) return null
            return previous?.takeIf { it.routes == routes } ?: DashCdnRoutes(routes)
        }

        private fun HttpUrl.isValidMirrorFor(first: HttpUrl): Boolean {
            val matchesEndpoint = isHttps && port == first.port && encodedPath == first.encodedPath
            val hasNoCredentials = username.isEmpty() && password.isEmpty()
            return matchesEndpoint && hasNoCredentials && query == null && fragment == null
        }
    }
}
