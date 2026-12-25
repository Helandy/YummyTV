package su.afk.yummy.tv.source.collaps.domain.model

/**
 * Адрес конкретной серии и озвучки в эмбеде Collaps.
 *
 * @property kind тип внешнего идентификатора (`imdb` или `kp`)
 * @property externalId значение идентификатора (`tt2560140` или `370`)
 * @property season номер сезона (`0` для полнометражного фильма)
 * @property episode номер серии в Collaps (`"1"`, `"12.5"`)
 * @property dubbing название озвучки из `audio.names`
 */
data class CollapsTarget(
    val kind: String,
    val externalId: String,
    val season: Int,
    val episode: String,
    val dubbing: String,
)
