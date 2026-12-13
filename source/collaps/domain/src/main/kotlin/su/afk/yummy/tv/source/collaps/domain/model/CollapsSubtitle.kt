package su.afk.yummy.tv.source.collaps.domain.model

/** Внешняя дорожка WebVTT-субтитров Collaps (`cc`). */
data class CollapsSubtitle(
    val name: String,
    val url: String,
    val language: String?,
)
