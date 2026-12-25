package su.afk.yummy.tv.source.availability.domain.model

/** Прямой видеофайл серии (высота кадра в пикселях и URL): используется для `anime4k`. */
data class SourceFile(
    val quality: Int,
    val url: String,
)
