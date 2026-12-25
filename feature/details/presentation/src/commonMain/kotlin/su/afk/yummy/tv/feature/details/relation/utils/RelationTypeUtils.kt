package su.afk.yummy.tv.feature.details.relation.utils

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.details.relation.model.RelationType
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_relation_director
import su.afk.yummy.tv.feature.details.resources.details_relation_genre
import su.afk.yummy.tv.feature.details.resources.details_relation_studio

/** Подпись типа связи: студия, режиссёр, жанр. */
fun RelationType.labelRes(): StringResource = when (this) {
    RelationType.STUDIO -> Res.string.details_relation_studio
    RelationType.DIRECTOR -> Res.string.details_relation_director
    RelationType.GENRE -> Res.string.details_relation_genre
}
