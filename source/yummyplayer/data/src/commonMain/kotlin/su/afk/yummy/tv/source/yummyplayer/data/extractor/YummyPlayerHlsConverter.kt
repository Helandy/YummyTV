// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Конвертер MPEG-DASH `.mpd` (fMP4 `.m4s`) в HLS v7 (`#EXT-X-VERSION:7` + `#EXT-X-MAP`)
 * для воспроизведения в нативном iOS `AVPlayer` через локальный loopback-прокси.
 */
internal object YummyPlayerHlsConverter {

    internal data class SegmentEntry(
        val durationSec: Double,
        val relPath: String,
    )

    internal data class HlsTrack(
        val id: String,
        val isVideo: Boolean,
        val bandwidth: Long,
        val width: Int?,
        val height: Int?,
        val codecs: String?,
        val lang: String?,
        val label: String?,
        val initPath: String,
        val segments: List<SegmentEntry>,
    )

    internal data class HlsBundle(
        val videoTracks: List<HlsTrack>,
        val audioTracks: List<HlsTrack>,
    ) {
        fun buildMasterPlaylist(targetHeight: Int? = null): String {
            val selectedVideos = if (targetHeight != null && targetHeight > 0) {
                videoTracks.filter { it.height == targetHeight }.ifEmpty { videoTracks }
            } else {
                videoTracks
            }
            val primaryAudio = audioTracks.firstOrNull()
            return buildString {
                appendLine("#EXTM3U")
                appendLine("#EXT-X-VERSION:7")
                appendLine("#EXT-X-INDEPENDENT-SEGMENTS")
                if (primaryAudio != null) {
                    val name = (primaryAudio.label ?: primaryAudio.lang ?: "Audio").replace("\"", "")
                    val langAttr = primaryAudio.lang?.takeIf(String::isNotBlank)?.let { ",LANGUAGE=\"$it\"" }.orEmpty()
                    appendLine(
                        "#EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID=\"audio\",NAME=\"$name\"$langAttr," +
                            "DEFAULT=YES,AUTOSELECT=YES,URI=\"audio/${primaryAudio.id}.m3u8\"",
                    )
                }
                for (video in selectedVideos) {
                    val codecsList = listOfNotNull(video.codecs, primaryAudio?.codecs)
                        .filter(String::isNotBlank)
                        .joinToString(",")
                    val attrs = buildList {
                        add("BANDWIDTH=${video.bandwidth.coerceAtLeast(500_000L)}")
                        if (video.width != null && video.height != null) {
                            add("RESOLUTION=${video.width}x${video.height}")
                        }
                        if (codecsList.isNotEmpty()) {
                            add("CODECS=\"$codecsList\"")
                        }
                        if (primaryAudio != null) {
                            add("AUDIO=\"audio\"")
                        }
                    }.joinToString(",")
                    appendLine("#EXT-X-STREAM-INF:$attrs")
                    appendLine("video/${video.id}.m3u8")
                }
            }
        }

        fun buildMediaPlaylist(
            trackId: String,
            isVideo: Boolean,
        ): String? {
            val list = if (isVideo) videoTracks else audioTracks
            val track = list.firstOrNull { it.id == trackId } ?: return null
            val targetDuration = max(1, ceil(track.segments.maxOfOrNull { it.durationSec } ?: 4.0).toInt())
            return buildString {
                appendLine("#EXTM3U")
                appendLine("#EXT-X-VERSION:7")
                appendLine("#EXT-X-TARGETDURATION:$targetDuration")
                appendLine("#EXT-X-PLAYLIST-TYPE:VOD")
                appendLine("#EXT-X-MEDIA-SEQUENCE:0")
                appendLine("#EXT-X-MAP:URI=\"../${track.initPath}\"")
                for (seg in track.segments) {
                    appendLine("#EXTINF:${formatDuration(seg.durationSec)},")
                    appendLine("../${seg.relPath}")
                }
                appendLine("#EXT-X-ENDLIST")
            }
        }
    }

    private val ADAPTATION_SET_REGEX = Regex(
        """<AdaptationSet\b[^>]*>.*?</AdaptationSet>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val REPRESENTATION_REGEX = Regex(
        """<Representation\b[^>]*>.*?</Representation>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val SEGMENT_TEMPLATE_REGEX = Regex(
        """<SegmentTemplate\b[^>]*>(?:.*?</SegmentTemplate>)?|<SegmentTemplate\b[^>]*/>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val TIMELINE_S_REGEX = Regex("""<S\b([^>]*)/?>""", RegexOption.IGNORE_CASE)
    private val LABEL_REGEX = Regex("""<Label[^>]*>([^<]+)</Label>""", RegexOption.IGNORE_CASE)
    private val ISO_DURATION_REGEX = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+(?:\.\d+)?)S)?""", RegexOption.IGNORE_CASE)
    private val NUMBER_FMT_REGEX = Regex("\\\$Number(?:%0?(\\d+)d)?\\\$")

    fun parseMpd(mpdXml: String): HlsBundle {
        val totalDurationSec = attr(mpdXml.substringBefore('>'), "mediaPresentationDuration")
            ?.let(::parseIsoDurationSeconds)
            ?: 0.0

        val videos = mutableListOf<HlsTrack>()
        val audios = mutableListOf<HlsTrack>()

        for (asMatch in ADAPTATION_SET_REGEX.findAll(mpdXml)) {
            val block = asMatch.value
            val openTag = block.substringBefore('>')
            val isVideo = openTag.contains("""contentType="video"""", ignoreCase = true) ||
                openTag.contains("""mimeType="video/""", ignoreCase = true)
            val isAudio = openTag.contains("""contentType="audio"""", ignoreCase = true) ||
                openTag.contains("""mimeType="audio/""", ignoreCase = true)
            if (!isVideo && !isAudio) continue

            val asLang = attr(openTag, "lang")
            val asLabel = LABEL_REGEX.find(block)?.groupValues?.getOrNull(1)?.trim()
            val asCodecs = attr(openTag, "codecs")
            // Общий SegmentTemplate на уровне AdaptationSet (если он не внутри Representation)
            val headerBeforeFirstRep = block.substringBefore("<Representation", missingDelimiterValue = block)
            val sharedTemplate = SEGMENT_TEMPLATE_REGEX.find(headerBeforeFirstRep)?.value

            val target = if (isVideo) videos else audios
            val setContext = AdaptationSetContext(
                sharedTemplate = sharedTemplate,
                isVideo = isVideo,
                codecs = asCodecs,
                lang = asLang,
                label = asLabel,
                totalDurationSec = totalDurationSec,
            )
            for (repMatch in REPRESENTATION_REGEX.findAll(block)) {
                parseRepresentationTrack(repMatch.value, setContext)?.let { target += it }
            }
        }

        return HlsBundle(
            videoTracks = videos.sortedBy { it.height ?: 0 },
            audioTracks = audios,
        )
    }

    private data class AdaptationSetContext(
        val sharedTemplate: String?,
        val isVideo: Boolean,
        val codecs: String?,
        val lang: String?,
        val label: String?,
        val totalDurationSec: Double,
    )

    private fun parseRepresentationTrack(
        repXml: String,
        context: AdaptationSetContext,
    ): HlsTrack? {
        val repOpen = repXml.substringBefore('>')
        val repId = attr(repOpen, "id") ?: return null
        val repTemplate = SEGMENT_TEMPLATE_REGEX.find(repXml)?.value ?: context.sharedTemplate ?: return null
        val templateOpen = repTemplate.substringBefore('>')

        val initTemplate = attr(templateOpen, "initialization") ?: return null
        val mediaTemplate = attr(templateOpen, "media") ?: return null
        val timescale = attr(templateOpen, "timescale")?.toLongOrNull()?.takeIf { it > 0L } ?: 1L
        val startNumber = attr(templateOpen, "startNumber")?.toLongOrNull() ?: 1L
        val fixedDuration = attr(templateOpen, "duration")?.toLongOrNull()

        val initPath = substituteTemplate(initTemplate, repId, number = 0L, time = 0L).trimStart('/')
        val segments = buildSegments(
            templateXml = repTemplate,
            mediaTemplate = mediaTemplate,
            repId = repId,
            timescale = timescale,
            startNumber = startNumber,
            fixedDuration = fixedDuration,
            totalDurationSec = context.totalDurationSec,
        )
        if (segments.isEmpty()) return null

        return HlsTrack(
            id = repId,
            isVideo = context.isVideo,
            bandwidth = attr(repOpen, "bandwidth")?.toLongOrNull() ?: if (context.isVideo) 2_000_000L else 128_000L,
            width = attr(repOpen, "width")?.toIntOrNull(),
            height = attr(repOpen, "height")?.toIntOrNull(),
            codecs = attr(repOpen, "codecs") ?: context.codecs,
            lang = context.lang,
            label = context.label,
            initPath = initPath,
            segments = segments,
        )
    }

    private fun buildSegments(
        templateXml: String,
        mediaTemplate: String,
        repId: String,
        timescale: Long,
        startNumber: Long,
        fixedDuration: Long?,
        totalDurationSec: Double,
    ): List<SegmentEntry> {
        val timelineMatches = TIMELINE_S_REGEX.findAll(templateXml).toList()
        if (timelineMatches.isNotEmpty()) {
            val out = ArrayList<SegmentEntry>()
            var currentTime = 0L
            var segNumber = startNumber
            for (sMatch in timelineMatches) {
                val attrs = sMatch.groupValues[1]
                attr(attrs, "t")?.toLongOrNull()?.let { currentTime = it }
                val d = attr(attrs, "d")?.toLongOrNull() ?: continue
                val r = attr(attrs, "r")?.toIntOrNull() ?: 0
                val count = (r + 1).coerceAtLeast(1)
                repeat(count) {
                    val path = substituteTemplate(mediaTemplate, repId, segNumber, currentTime).trimStart('/')
                    out += SegmentEntry(durationSec = d.toDouble() / timescale.toDouble(), relPath = path)
                    currentTime += d
                    segNumber += 1L
                }
            }
            return out
        }

        if (fixedDuration != null && fixedDuration > 0L && totalDurationSec > 0.0) {
            val segSec = fixedDuration.toDouble() / timescale.toDouble()
            val totalCount = ceil(totalDurationSec / segSec).toInt().coerceIn(1, 50_000)
            return List(totalCount) { idx ->
                val num = startNumber + idx
                val time = idx.toLong() * fixedDuration
                val remaining = totalDurationSec - idx * segSec
                val dur = if (idx == totalCount - 1 && remaining > 0.0) minOf(segSec, remaining) else segSec
                SegmentEntry(
                    durationSec = dur,
                    relPath = substituteTemplate(mediaTemplate, repId, num, time).trimStart('/'),
                )
            }
        }

        return emptyList()
    }

    private fun substituteTemplate(
        template: String,
        repId: String,
        number: Long,
        time: Long,
    ): String {
        var result = template
            .replace("\$RepresentationID\$", repId)
            .replace("\$Time\$", time.toString())
        result = NUMBER_FMT_REGEX.replace(result) { match ->
            val width = match.groupValues.getOrNull(1)?.toIntOrNull()
            val raw = number.toString()
            if (width != null && raw.length < width) raw.padStart(width, '0') else raw
        }
        return result
    }

    private fun parseIsoDurationSeconds(raw: String): Double {
        val m = ISO_DURATION_REGEX.find(raw.trim()) ?: return 0.0
        val h = m.groupValues[1].toDoubleOrNull() ?: 0.0
        val min = m.groupValues[2].toDoubleOrNull() ?: 0.0
        val sec = m.groupValues[3].toDoubleOrNull() ?: 0.0
        return h * 3600.0 + min * 60.0 + sec
    }

    private fun attr(
        tag: String,
        name: String,
    ): String? {
        val regex = Regex("""\b$name="([^"]*)"""", RegexOption.IGNORE_CASE)
        return regex.find(tag)?.groupValues?.getOrNull(1)
    }

    private fun formatDuration(seconds: Double): String {
        val millis = (seconds * 1_000.0).roundToLong().coerceAtLeast(1L)
        val whole = millis / 1_000L
        val frac = (millis % 1_000L).toString().padStart(3, '0')
        return "$whole.$frac"
    }
}
