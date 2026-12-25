package su.afk.yummy.tv.feature.details.model

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_mobile_titles_alternative
import su.afk.yummy.tv.feature.details.resources.details_mobile_titles_english
import su.afk.yummy.tv.feature.details.resources.details_mobile_titles_japanese

/** API не возвращает язык названия: группа определяется по письменности. */
enum class TitleScript(val labelRes: StringResource) {
    Alternative(Res.string.details_mobile_titles_alternative),
    English(Res.string.details_mobile_titles_english),
    Japanese(Res.string.details_mobile_titles_japanese),
}
