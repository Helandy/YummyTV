package su.afk.yummy.tv.external.opensubtitles.mapper

import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesCandidateTitle
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.external.opensubtitles.dto.CinemetaMetaDto
import su.afk.yummy.tv.external.opensubtitles.dto.StremioSubtitleDto
import su.afk.yummy.tv.external.opensubtitles.utils.OpenSubtitlesLanguageUtils

internal fun CinemetaMetaDto.toCandidate(defaultType: OpenSubtitlesMediaType): OpenSubtitlesCandidateTitle? {
    val resolvedImdbId = (imdbId?.takeIf { it.startsWith("tt") } ?: id.takeIf { it.startsWith("tt") })
        ?.trim()
        ?: return null
    val resolvedName = name.trim().takeIf { it.isNotEmpty() } ?: return null
    val resolvedType = when (type?.lowercase()) {
        "movie" -> OpenSubtitlesMediaType.MOVIE
        "series" -> OpenSubtitlesMediaType.SERIES
        else -> defaultType
    }
    return OpenSubtitlesCandidateTitle(
        imdbId = resolvedImdbId,
        title = resolvedName,
        year = releaseInfo?.trim()?.takeIf { it.isNotEmpty() },
        mediaType = resolvedType,
    )
}

internal fun StremioSubtitleDto.toDomain(): OpenSubtitlesItem? {
    val cleanUrl = url.trim().takeIf { it.startsWith("http://") || it.startsWith("https://") }
        ?: return null
    val cleanId = id.trim().ifBlank { cleanUrl.hashCode().toString() }
    val cleanLang = lang.trim().lowercase()
    val cleanFile = subtitleFileName?.trim()?.takeIf { it.isNotEmpty() }
        ?: movieReleaseName?.trim()?.takeIf { it.isNotEmpty() }
    val cleanGroup = releaseGroup?.trim()?.takeIf { it.isNotEmpty() }
    val label = buildSubtitleLabel(
        langCode = cleanLang,
        fileName = cleanFile,
        releaseGroup = cleanGroup,
    )
    return OpenSubtitlesItem(
        id = cleanId,
        url = cleanUrl,
        languageCode = cleanLang,
        label = label,
        fileName = cleanFile,
        releaseGroup = cleanGroup,
        fpsMilli = fpsMilli?.takeIf { it > 0 },
    )
}

private fun buildSubtitleLabel(
    langCode: String,
    fileName: String?,
    releaseGroup: String?,
): String {
    val code = OpenSubtitlesLanguageUtils.displayCode(langCode)
    val base = fileName
        ?.removeSuffix(".srt")
        ?.removeSuffix(".SRT")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: releaseGroup
    return when {
        code.isNotEmpty() && !base.isNullOrBlank() -> "[$code] $base"
        !base.isNullOrBlank() -> base
        code.isNotEmpty() -> "OpenSubtitles ($code)"
        else -> "OpenSubtitles"
    }
}
