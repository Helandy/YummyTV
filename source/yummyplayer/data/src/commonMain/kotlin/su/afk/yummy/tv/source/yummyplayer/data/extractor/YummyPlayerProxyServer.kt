// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import su.afk.yummy.tv.feature.player.extractor.network.PlayerHttpClient

internal data class YummyPlayerProxySession(
    val id: String,
    val manifestRelPath: String,
    val episodePrefix: String,
    val manifestXml: String,
    val bases: List<String>,
    val aesKey: ByteArray,
)

internal interface YummyPlayerProxyServer {
    fun registerSession(session: YummyPlayerProxySession): Int
    fun manifestUrl(
        port: Int,
        session: YummyPlayerProxySession,
        targetHeight: Int? = null,
    ): String
    fun release(): Boolean
}

internal expect fun createYummyPlayerProxy(
    httpClient: PlayerHttpClient,
    userAgentProvider: () -> String,
): YummyPlayerProxyServer
