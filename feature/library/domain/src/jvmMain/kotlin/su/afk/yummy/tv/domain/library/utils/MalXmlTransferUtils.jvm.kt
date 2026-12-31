package su.afk.yummy.tv.domain.library.utils

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException
import su.afk.yummy.tv.domain.library.model.ParsedExternalList
import java.io.StringReader
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory

private const val TAG_MYANIMELIST = "myanimelist"
private const val TAG_ANIME = "anime"
private const val TAG_MANGA = "manga"
private const val TAG_SERIES_ID = "series_animedb_id"
private const val TAG_SERIES_TITLE = "series_title"
private const val TAG_SERIES_TYPE = "series_type"
private const val TAG_SERIES_EPISODES = "series_episodes"
private const val TAG_WATCHED_EPISODES = "my_watched_episodes"
private const val TAG_TIMES_WATCHED = "my_times_watched"
private const val TAG_MY_SCORE = "my_score"
private const val TAG_MY_STATUS = "my_status"
private const val TAG_SHIKI_STATUS = "shiki_status"

actual fun parseMalXmlAnimeList(xml: String): ParsedExternalList {
    val handler = MalAnimeListSaxHandler()
    try {
        val factory = createSafeSaxParserFactory()
        val reader = factory.newSAXParser().xmlReader
        reader.contentHandler = handler
        reader.parse(InputSource(StringReader(xml)))
    } catch (error: ExternalListParseException) {
        throw error
    } catch (error: Exception) {
        throw ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT, error)
    }

    return finalizeParsedMalXml(handler)
}

private fun finalizeParsedMalXml(handler: MalAnimeListSaxHandler): ParsedExternalList {
    if (!handler.sawRootElement) {
        throw ExternalListParseException(ExternalListParseError.UNSUPPORTED_FORMAT)
    }

    val deduplicated = handler.entries.deduplicateExternalEntries()
    if (deduplicated.isEmpty()) {
        throw ExternalListParseException(ExternalListParseError.NO_VALID_ENTRIES)
    }

    return ParsedExternalList(
        format = ExternalListFormat.MAL_XML,
        entries = deduplicated,
        skippedNonAnimeCount = handler.skippedMangaCount,
        skippedInvalidCount = handler.skippedInvalidCount,
    )
}

private fun createSafeSaxParserFactory(): SAXParserFactory = SAXParserFactory.newInstance().apply {
    isNamespaceAware = false
    isValidating = false
    setFeatureSafely(XMLConstants.FEATURE_SECURE_PROCESSING, true)
    setFeatureSafely("http://apache.org/xml/features/disallow-doctype-decl", true)
    setFeatureSafely("http://xml.org/sax/features/external-general-entities", false)
    setFeatureSafely("http://xml.org/sax/features/external-parameter-entities", false)
    setFeatureSafely("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
}

private fun SAXParserFactory.setFeatureSafely(
    name: String,
    value: Boolean,
) {
    runCatching { setFeature(name, value) }
}

private class MalAnimeListSaxHandler : DefaultHandler() {
    val entries = mutableListOf<ExternalListEntry>()
    var sawRootElement: Boolean = false
    var skippedMangaCount: Int = 0
    var skippedInvalidCount: Int = 0

    private var depth: Int = 0
    private var insideAnime: Boolean = false
    private val textBuffer = StringBuilder()

    private var seriesId: String = ""
    private var seriesTitle: String = ""
    private var seriesType: String = ""
    private var seriesEpisodes: String = ""
    private var watchedEpisodes: String = ""
    private var timesWatched: String = ""
    private var myScore: String = ""
    private var myStatus: String = ""
    private var shikiStatus: String = ""

    override fun startElement(
        uri: String?,
        localName: String?,
        qName: String?,
        attributes: Attributes?,
    ) {
        val tag = elementTag(localName, qName)
        depth++
        if (depth == 1) {
            if (tag == TAG_MYANIMELIST) {
                sawRootElement = true
            } else {
                throw ExternalListParseException(ExternalListParseError.UNSUPPORTED_FORMAT)
            }
        } else if (depth == 2 && tag == TAG_ANIME) {
            insideAnime = true
            resetCurrentAnime()
        } else if (depth == 2 && tag == TAG_MANGA) {
            skippedMangaCount++
        }
        if (insideAnime && depth == 3) {
            textBuffer.setLength(0)
        }
    }

    override fun characters(
        ch: CharArray,
        start: Int,
        length: Int,
    ) {
        if (insideAnime && depth == 3) {
            textBuffer.append(ch, start, length)
        }
    }

    override fun endElement(
        uri: String?,
        localName: String?,
        qName: String?,
    ) {
        val tag = elementTag(localName, qName)
        if (insideAnime && depth == 3) {
            val value = textBuffer.toString().trim()
            when (tag) {
                TAG_SERIES_ID -> seriesId = value
                TAG_SERIES_TITLE -> seriesTitle = value
                TAG_SERIES_TYPE -> seriesType = value
                TAG_SERIES_EPISODES -> seriesEpisodes = value
                TAG_WATCHED_EPISODES -> watchedEpisodes = value
                TAG_TIMES_WATCHED -> timesWatched = value
                TAG_MY_SCORE -> myScore = value
                TAG_MY_STATUS -> myStatus = value
                TAG_SHIKI_STATUS -> shikiStatus = value
            }
            textBuffer.setLength(0)
        } else if (insideAnime && depth == 2 && tag == TAG_ANIME) {
            insideAnime = false
            flushCurrentAnime()
        }
        depth--
    }

    private fun flushCurrentAnime() {
        val id = seriesId.toIntOrNull()?.takeIf { it > 0 }
        val status = myStatus.toUserAnimeListFromMal() ?: shikiStatus.toUserAnimeListFromShikimori()
        if (id == null || status == null) {
            skippedInvalidCount++
            return
        }
        entries += ExternalListEntry(
            externalId = id,
            title = seriesTitle,
            list = status,
            score = myScore.toIntOrNull().normalizedExternalScore(),
            watchedEpisodes = (watchedEpisodes.toIntOrNull() ?: 0).coerceAtLeast(0),
            rewatches = (timesWatched.toIntOrNull() ?: 0).coerceAtLeast(0),
            seriesType = seriesType.takeIf { it.isNotBlank() },
            totalEpisodes = (seriesEpisodes.toIntOrNull() ?: 0).coerceAtLeast(0),
        )
    }

    private fun resetCurrentAnime() {
        seriesId = ""
        seriesTitle = ""
        seriesType = ""
        seriesEpisodes = ""
        watchedEpisodes = ""
        timesWatched = ""
        myScore = ""
        myStatus = ""
        shikiStatus = ""
    }

    private fun elementTag(
        localName: String?,
        qName: String?,
    ): String = (qName?.takeIf { it.isNotBlank() } ?: localName.orEmpty()).lowercase(Locale.ROOT)
}
