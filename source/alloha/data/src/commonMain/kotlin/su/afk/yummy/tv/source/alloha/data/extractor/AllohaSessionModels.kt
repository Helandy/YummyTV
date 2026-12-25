package su.afk.yummy.tv.source.alloha.data.extractor

internal data class AllohaOpenedSession(
    val sources: AllohaParsedSources,
    val headers: Map<String, String>,
    val socketTicket: AllohaSocketTicket? = null,
    val viewTicket: AllohaViewTicket? = null,
    val authKeyPresent: Boolean = false,
    val mirrorPicked: String? = null,
)

internal data class AllohaSocketTicket(
    val url: String,
    val key: String,
    val windowSeconds: Int = 0,
    val playlistTokens: List<String> = emptyList(),
)

internal data class AllohaViewTicket(
    val token: String,
    val domain: String,
    val fileId: String,
    val loadId: String? = null,
)

internal expect fun allohaSha256Hex(input: String): String

internal expect fun allohaDefaultTimeZoneId(): String

internal expect fun allohaAvailableProcessors(): Int
