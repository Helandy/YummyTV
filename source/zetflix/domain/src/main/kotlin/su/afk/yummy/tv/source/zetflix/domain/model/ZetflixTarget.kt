package su.afk.yummy.tv.source.zetflix.domain.model

/**
 * Адрес конкретной серии и озвучки в эмбеде Zetflix.
 *
 * @property externalId значение идентификатора Кинопоиска
 * @property season номер сезона (`0` для полнометражного фильма)
 * @property episode номер серии в Zetflix (`"1"`, `"12.5"`)
 * @property dubbing название озвучки в плейлисте
 */
data class ZetflixTarget(
    val kind: String,
    val externalId: String,
    val season: Int,
    val episode: String,
    val dubbing: String,
    val catalogUrl: String = "https://zet-flix.online/serials/",
)
