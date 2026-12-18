package su.afk.yummy.tv.feature.glossary.model

import org.jetbrains.compose.resources.StringResource

/** Термин глоссария: тексты лежат в ресурсах и подставляются на экране. */
data class GlossaryEntry(
    val key: String,
    val category: GlossaryCategory,
    val term: StringResource,
    val aliases: StringResource,
    val definition: StringResource,
)
