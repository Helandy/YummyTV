package su.afk.yummy.tv.source.collaps.data.utils

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

internal const val COLLAPS_DASH_DATA_URI_PREFIX = "data:application/dash+xml;base64,"
internal const val COLLAPS_HLS_DATA_URI_PREFIX = "data:application/x-mpegURL;base64,"

/**
 * Фильтрация DASH (`.mpd`) и HLS (`master.m3u8`) манифестов Collaps под выбранную озвучку ([audioIndex])
 * и построение лестницы качеств (по возрастанию высоты, лучшее — последнее).
 *
 * Возвращаемые `data:`-URI читаются Media3 `DataSchemeDataSource`, а сегменты загружаются по абсолютным
 * `<BaseURL>` / URI из манифеста через `OkHttpDataSource` с заголовком `Origin`.
 */
@OptIn(ExperimentalEncodingApi::class)
internal object CollapsManifestUtils {
    private val adaptationSetRegex = Regex("""<AdaptationSet\b[^>]*>[\s\S]*?</AdaptationSet>""")
    private val representationRegex = Regex("""<Representation\b[^>]*?(?:/>|>[\s\S]*?</Representation>)""")
    private val heightAttrRegex = Regex("""\bheight="(\d+)"""")
    private val idAttrRegex = Regex("""\bid="([^"]+)"""")
    private val resolutionRegex = Regex("""RESOLUTION=\d+x(\d+)""")
    private val groupIdRegex = Regex("""GROUP-ID="([^"]+)"""")
    private val audioGroupRefRegex = Regex("""AUDIO="([^"]+)"""")

    /**
     * Из DASH-манифеста Collaps собирает карту `"486p" -> data:application/dash+xml;base64,...`, `"720p" -> ...`, `"1080p" -> ...`,
     * оставляя в каждом варианте только выбранную аудиодорожку ([audioIndex]) и выбранное видеоразрешение.
     */
    fun buildDashQualities(mpdXml: String, audioIndex: Int): LinkedHashMap<String, String> {
        val matches = adaptationSetRegex.findAll(mpdXml).toList()
        if (matches.isEmpty()) return LinkedHashMap()

        val audioSets = matches.filter { isAudioAdaptationSet(it.value) }
        val videoSets = matches.filter { isVideoAdaptationSet(it.value) }
        if (videoSets.isEmpty()) return LinkedHashMap()

        val selectedAudio = audioSets.firstOrNull { idAttrRegex.find(it.value)?.groupValues?.get(1) == audioIndex.toString() }
            ?: audioSets.getOrNull(audioIndex)
            ?: audioSets.firstOrNull()

        val videoSet = videoSets.first()
        val videoReps = representationRegex.findAll(videoSet.value).toList()
        val heights = videoReps
            .mapNotNull { rep -> heightAttrRegex.find(rep.value)?.groupValues?.get(1)?.toIntOrNull()?.let { it to rep } }
            .distinctBy { it.first }
            .sortedBy { it.first }

        if (heights.isEmpty()) return LinkedHashMap()

        val result = LinkedHashMap<String, String>()
        for ((height, chosenRep) in heights) {
            val filteredVideoSet = filterRepresentations(videoSet.value, chosenRep.value)
            val filteredMpd = rebuildMpd(mpdXml, matches, selectedAudio?.value, videoSet.value, filteredVideoSet)
            result["${height}p"] = COLLAPS_DASH_DATA_URI_PREFIX + Base64.Default.encode(filteredMpd.toByteArray(Charsets.UTF_8))
        }
        return result
    }

    /**
     * Из HLS `master.m3u8` Collaps собирает карту `"360p" -> data:application/x-mpegURL;base64,...`, `"720p" -> ...`,
     * оставляя в каждом варианте только выбранную аудиодорожку ([audioIndex]) с `DEFAULT=YES,AUTOSELECT=YES`.
     */
    fun buildHlsQualities(masterM3u8: String, audioIndex: Int): LinkedHashMap<String, String> {
        val lines = masterM3u8.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val audioLinesByGroup = linkedMapOf<String, MutableList<String>>()
        val videoStreams = mutableListOf<HlsVideoVariant>()

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            when {
                line.startsWith("#EXT-X-MEDIA:") && line.contains("TYPE=AUDIO") -> {
                    val groupId = groupIdRegex.find(line)?.groupValues?.get(1) ?: "audio0"
                    audioLinesByGroup.getOrPut(groupId) { mutableListOf() }.add(line)
                }

                line.startsWith("#EXT-X-STREAM-INF:") && i + 1 < lines.size -> {
                    val uri = lines[i + 1]
                    if (!uri.startsWith("#")) {
                        val height = resolutionRegex.find(line)?.groupValues?.get(1)?.toIntOrNull()
                        val audioGroup = audioGroupRefRegex.find(line)?.groupValues?.get(1)
                        if (height != null) {
                            videoStreams += HlsVideoVariant(height, audioGroup, line, uri)
                        }
                        i++
                    }
                }
            }
            i++
        }

        if (videoStreams.isEmpty()) return LinkedHashMap()

        // Группируем по высоте, предпочитая основной audio-group (не failover), но сохраняя failover при наличии.
        val byHeight = videoStreams.groupBy { it.height }.toSortedMap()
        val result = LinkedHashMap<String, String>()
        for ((height, variants) in byHeight) {
            val ordered = variants.sortedBy { it.audioGroup?.contains("failover", ignoreCase = true) == true }
            val usedGroups = ordered.mapNotNull { it.audioGroup }.distinct()
            val playlist = buildString {
                append("#EXTM3U\n")
                append("#EXT-X-VERSION:3\n")
                for (group in usedGroups) {
                    val groupTracks = audioLinesByGroup[group].orEmpty()
                    val picked = groupTracks.getOrNull(audioIndex) ?: groupTracks.firstOrNull()
                    if (picked != null) {
                        append(forceDefaultAudio(picked)).append('\n')
                    }
                }
                for (variant in ordered) {
                    append(variant.infLine).append('\n')
                    append(variant.uri).append('\n')
                }
            }
            result["${height}p"] = COLLAPS_HLS_DATA_URI_PREFIX + Base64.Default.encode(playlist.toByteArray(Charsets.UTF_8))
        }
        return result
    }

    private fun isAudioAdaptationSet(block: String): Boolean {
        val header = block.substringBefore('>')
        return header.contains("""contentType="audio"""", ignoreCase = true) ||
            block.contains("""mimeType="audio/""", ignoreCase = true)
    }

    private fun isVideoAdaptationSet(block: String): Boolean {
        val header = block.substringBefore('>')
        return header.contains("""contentType="video"""", ignoreCase = true) ||
            block.contains("""mimeType="video/""", ignoreCase = true)
    }

    private fun filterRepresentations(videoSetBlock: String, keepRep: String): String {
        val reps = representationRegex.findAll(videoSetBlock).toList()
        if (reps.size <= 1) return videoSetBlock
        val sb = StringBuilder(videoSetBlock.length)
        var cursor = 0
        for (rep in reps) {
            sb.append(videoSetBlock, cursor, rep.range.first)
            if (rep.value == keepRep) {
                sb.append(rep.value)
            }
            cursor = rep.range.last + 1
        }
        sb.append(videoSetBlock, cursor, videoSetBlock.length)
        return sb.toString()
    }

    private fun rebuildMpd(
        mpdXml: String,
        allSets: List<MatchResult>,
        keepAudioSet: String?,
        originalVideoSet: String,
        filteredVideoSet: String,
    ): String {
        val sb = StringBuilder(mpdXml.length)
        var cursor = 0
        for (match in allSets) {
            sb.append(mpdXml, cursor, match.range.first)
            when {
                match.value == originalVideoSet -> sb.append(filteredVideoSet)
                isAudioAdaptationSet(match.value) -> {
                    if (match.value == keepAudioSet) sb.append(match.value)
                }

                else -> sb.append(match.value)
            }
            cursor = match.range.last + 1
        }
        sb.append(mpdXml, cursor, mpdXml.length)
        return sb.toString()
    }

    private fun forceDefaultAudio(mediaLine: String): String =
        mediaLine
            .replace("DEFAULT=NO", "DEFAULT=YES")
            .replace("AUTOSELECT=NO", "AUTOSELECT=YES")

    private data class HlsVideoVariant(
        val height: Int,
        val audioGroup: String?,
        val infLine: String,
        val uri: String,
    )
}
