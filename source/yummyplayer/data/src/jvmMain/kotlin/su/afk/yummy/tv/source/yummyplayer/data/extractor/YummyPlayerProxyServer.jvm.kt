// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

internal actual fun createYummyPlayerProxy(
    httpClient: PlayerHttpClient,
    userAgentProvider: () -> String,
): YummyPlayerProxyServer = JvmYummyPlayerProxyServer(
    delegate = YummyPlayerLoopbackProxy(
        httpClient = httpClient,
        userAgentProvider = userAgentProvider,
    ),
)

private class JvmYummyPlayerProxyServer(
    private val delegate: YummyPlayerLoopbackProxy,
) : YummyPlayerProxyServer {

    override fun registerSession(session: YummyPlayerProxySession): Int =
        delegate.registerSession(
            YummyPlayerLoopbackProxy.Session(
                id = session.id,
                manifestRelPath = session.manifestRelPath,
                episodePrefix = session.episodePrefix,
                manifestXml = session.manifestXml,
                bases = session.bases,
                aesKey = session.aesKey,
            ),
        )

    override fun manifestUrl(port: Int, session: YummyPlayerProxySession, targetHeight: Int?): String {
        val base = "http://127.0.0.1:$port/s/${session.id}/${session.manifestRelPath}"
        return if (targetHeight != null && targetHeight > 0) "$base?h=$targetHeight" else base
    }

    override fun release(): Boolean = delegate.release()
}
