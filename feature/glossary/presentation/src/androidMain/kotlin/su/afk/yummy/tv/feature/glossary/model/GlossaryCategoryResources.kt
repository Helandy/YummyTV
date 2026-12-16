package su.afk.yummy.tv.feature.glossary.model

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.glossary.resources.Res
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_genres
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_production
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_slang
import su.afk.yummy.tv.feature.glossary.resources.glossary_category_voice

val GlossaryCategory.title: StringResource
    get() = when (this) {
        GlossaryCategory.SLANG -> Res.string.glossary_category_slang
        GlossaryCategory.GENRES -> Res.string.glossary_category_genres
        GlossaryCategory.PRODUCTION -> Res.string.glossary_category_production
        GlossaryCategory.VOICE -> Res.string.glossary_category_voice
    }
