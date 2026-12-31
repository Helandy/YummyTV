// Part of YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0, see NOTICE)
package su.afk.yummy.tv.source.yummyplayer.data.extractor

internal object YummyPlayerMpdUtils {

    private val ADAPTATION_SET_REGEX = Regex(
        """<AdaptationSet\b[^>]*>.*?</AdaptationSet>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )

    private val REPRESENTATION_REGEX = Regex(
        """<Representation\b[^>]*>.*?</Representation>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )

    private val HEIGHT_ATTR_REGEX = Regex("""\bheight="(\d+)"""")
    private val MAIN_ROLE_REGEX = Regex(
        """<Role\b[^>]*schemeIdUri="urn:mpeg:dash:role:2011"[^>]*value="main"[^>]*/?>\s*""",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Извлекает отсортированный по возрастанию список высот видео-дорожек из MPD (например, 480, 720, 1080).
     */
    fun extractVideoHeights(mpdXml: String): List<Int> {
        val heights = LinkedHashSet<Int>()
        ADAPTATION_SET_REGEX.findAll(mpdXml).forEach { match ->
            val block = match.value
            if (!isVideoAdaptationSet(block)) return@forEach
            REPRESENTATION_REGEX.findAll(block).forEach { rep ->
                val height = HEIGHT_ATTR_REGEX.find(rep.value)?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (height != null && height > 0) {
                    heights += height
                }
            }
        }
        return heights.sorted()
    }

    /**
     * Если в MPD найдена аудио-дорожка с `value="alias:<targetAlias>"`, оставляет только её
     * и гарантирует наличие роли `main`, чтобы ExoPlayer/Media3 гарантированно выбрал нужную озвучку
     * независимо от системной локали устройства.
     * Если совпадения нет — возвращает MPD без изменений.
     */
    fun filterAudioByAlias(
        mpdXml: String,
        targetAlias: String?,
    ): String {
        val alias = targetAlias?.takeIf { it.isNotBlank() } ?: return mpdXml
        val aliasMarker = """value="alias:$alias""""

        val audioMatches = ADAPTATION_SET_REGEX.findAll(mpdXml)
            .filter { isAudioAdaptationSet(it.value) }
            .toList()
        if (audioMatches.size <= 1) return mpdXml

        val matched = audioMatches.firstOrNull { it.value.contains(aliasMarker, ignoreCase = true) }
            ?: return mpdXml

        val sb = StringBuilder(mpdXml.length)
        var cursor = 0
        for (match in audioMatches) {
            sb.append(mpdXml, cursor, match.range.first)
            if (match.range == matched.range) {
                sb.append(ensureMainRole(match.value))
            }
            cursor = match.range.last + 1
        }
        sb.append(mpdXml, cursor, mpdXml.length)
        return sb.toString()
    }

    /**
     * Оставляет в видео `<AdaptationSet>` только `<Representation>` с указанной высотой [targetHeight].
     * Если ни одна дорожка не совпала — возвращает MPD без изменений.
     */
    fun filterVideoByHeight(
        mpdXml: String,
        targetHeight: Int?,
    ): String {
        if (targetHeight == null || targetHeight <= 0) return mpdXml

        val sb = StringBuilder(mpdXml.length)
        var cursor = 0
        var changed = false

        for (match in ADAPTATION_SET_REGEX.findAll(mpdXml).filter { isVideoAdaptationSet(it.value) }) {
            val block = match.value
            val reps = REPRESENTATION_REGEX.findAll(block).toList()
            val matchingReps = reps.filter { rep ->
                HEIGHT_ATTR_REGEX.find(rep.value)?.groupValues?.getOrNull(1)?.toIntOrNull() == targetHeight
            }
            if (matchingReps.isEmpty() || matchingReps.size == reps.size) continue

            sb.append(mpdXml, cursor, match.range.first)
            val filteredBlock = StringBuilder(block.length)
            var repCursor = 0
            for (rep in reps) {
                filteredBlock.append(block, repCursor, rep.range.first)
                if (rep in matchingReps) {
                    filteredBlock.append(rep.value)
                }
                repCursor = rep.range.last + 1
            }
            filteredBlock.append(block, repCursor, block.length)
            sb.append(filteredBlock)
            cursor = match.range.last + 1
            changed = true
        }

        if (!changed) return mpdXml
        sb.append(mpdXml, cursor, mpdXml.length)
        return sb.toString()
    }

    private fun isAudioAdaptationSet(block: String): Boolean {
        val openTag = block.substringBefore('>')
        return openTag.contains("""contentType="audio"""", ignoreCase = true) ||
            openTag.contains("""mimeType="audio/""", ignoreCase = true)
    }

    private fun isVideoAdaptationSet(block: String): Boolean {
        val openTag = block.substringBefore('>')
        return openTag.contains("""contentType="video"""", ignoreCase = true) ||
            openTag.contains("""mimeType="video/""", ignoreCase = true)
    }

    private fun ensureMainRole(adaptationSetXml: String): String {
        if (MAIN_ROLE_REGEX.containsMatchIn(adaptationSetXml)) return adaptationSetXml
        val closeOfOpenTag = adaptationSetXml.indexOf('>')
        if (closeOfOpenTag < 0) return adaptationSetXml
        return buildString(adaptationSetXml.length + 64) {
            append(adaptationSetXml, 0, closeOfOpenTag + 1)
            append("\n<Role schemeIdUri=\"urn:mpeg:dash:role:2011\" value=\"main\"/>")
            append(adaptationSetXml, closeOfOpenTag + 1, adaptationSetXml.length)
        }
    }
}
