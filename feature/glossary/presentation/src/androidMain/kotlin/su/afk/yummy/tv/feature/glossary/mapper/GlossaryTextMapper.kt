// Синхронный маппер строк Compose Resources.
@file:Suppress("ForbiddenImport")

package su.afk.yummy.tv.feature.glossary.mapper

import android.content.res.Resources
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import su.afk.yummy.tv.feature.glossary.model.GlossaryEntry
import su.afk.yummy.tv.feature.glossary.model.GlossaryEntryText

fun GlossaryEntry.toText(@Suppress("UNUSED_PARAMETER") resources: Resources): GlossaryEntryText = runBlocking {
    GlossaryEntryText(
        key = key,
        category = category,
        term = getString(term),
        aliases = getString(aliases),
        definition = getString(definition),
    )
}
