@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package su.afk.yummy.tv.domain.library.utils

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSXMLParser
import platform.Foundation.NSXMLParserDelegateProtocol
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.darwin.NSObject
import su.afk.yummy.tv.domain.library.model.ExternalListEntry
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ExternalListParseError
import su.afk.yummy.tv.domain.library.model.ExternalListParseException
import su.afk.yummy.tv.domain.library.model.ParsedExternalList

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
    if (xml.contains("<!DOCTYPE", ignoreCase = true) || xml.contains("<!ENTITY", ignoreCase = true)) {
        throw ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT)
    }
    val bytes = xml.encodeToByteArray()
    val data = bytes.usePinned { pinned ->
        NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
    }

    val delegate = MalXmlIosParserDelegate()
    val parser = NSXMLParser(data = data).apply {
        shouldProcessNamespaces = false
        shouldReportNamespacePrefixes = false
        shouldResolveExternalEntities = false
        this.delegate = delegate
    }
    val parsed = parser.parse()
    val parseFailure = delegate.parseException
        ?: if (!parsed) ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT) else null
    if (parseFailure != null) throw parseFailure

    return finalizeParsedMalXml(delegate)
}

private fun finalizeParsedMalXml(delegate: MalXmlIosParserDelegate): ParsedExternalList {
    if (!delegate.sawRootElement) {
        throw ExternalListParseException(ExternalListParseError.UNSUPPORTED_FORMAT)
    }

    val deduplicated = delegate.entries.deduplicateExternalEntries()
    if (deduplicated.isEmpty()) {
        throw ExternalListParseException(ExternalListParseError.NO_VALID_ENTRIES)
    }

    return ParsedExternalList(
        format = ExternalListFormat.MAL_XML,
        entries = deduplicated,
        skippedNonAnimeCount = delegate.skippedMangaCount,
        skippedInvalidCount = delegate.skippedInvalidCount,
    )
}

private class MalXmlIosParserDelegate :
    NSObject(),
    NSXMLParserDelegateProtocol {
    val entries = mutableListOf<ExternalListEntry>()
    var sawRootElement: Boolean = false
    var skippedMangaCount: Int = 0
    var skippedInvalidCount: Int = 0
    var parseException: ExternalListParseException? = null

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

    override fun parser(
        parser: NSXMLParser,
        didStartElement: String,
        namespaceURI: String?,
        qualifiedName: String?,
        attributes: Map<Any?, *>,
    ) {
        val tag = didStartElement.lowercase()
        depth++
        if (depth == 1) {
            if (tag == TAG_MYANIMELIST) {
                sawRootElement = true
            } else {
                parseException = ExternalListParseException(ExternalListParseError.UNSUPPORTED_FORMAT)
                parser.abortParsing()
                return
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

    override fun parser(
        parser: NSXMLParser,
        foundCharacters: String,
    ) {
        if (insideAnime && depth == 3) {
            textBuffer.append(foundCharacters)
        }
    }

    override fun parser(
        parser: NSXMLParser,
        foundCDATA: NSData,
    ) {
        if (insideAnime && depth == 3 && foundCDATA.length > 0u) {
            val text = NSString.create(data = foundCDATA, encoding = NSUTF8StringEncoding)?.toString()
            if (text != null) textBuffer.append(text)
        }
    }

    override fun parser(
        parser: NSXMLParser,
        didEndElement: String,
        namespaceURI: String?,
        qualifiedName: String?,
    ) {
        val tag = didEndElement.lowercase()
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

    override fun parser(
        parser: NSXMLParser,
        parseErrorOccurred: NSError,
    ) {
        if (parseException == null) {
            parseException = ExternalListParseException(ExternalListParseError.MALFORMED_CONTENT)
        }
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
}
