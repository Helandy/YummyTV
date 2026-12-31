package su.afk.yummy.tv.feature.library.ui.desktop.transfer.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_tab_completed
import su.afk.yummy.tv.feature.library.resources.library_tab_dropped
import su.afk.yummy.tv.feature.library.resources.library_tab_planned
import su.afk.yummy.tv.feature.library.resources.library_tab_postponed
import su.afk.yummy.tv.feature.library.resources.library_tab_watching
import su.afk.yummy.tv.feature.library.resources.library_transfer_error_import_failed
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_mal_xml
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_shikimori_json

@Composable
internal fun transferStatusLabel(status: UserAnimeList): String = stringResource(
    when (status) {
        UserAnimeList.WATCHING -> Res.string.library_tab_watching
        UserAnimeList.PLANNED -> Res.string.library_tab_planned
        UserAnimeList.COMPLETED -> Res.string.library_tab_completed
        UserAnimeList.POSTPONED -> Res.string.library_tab_postponed
        UserAnimeList.DROPPED -> Res.string.library_tab_dropped
    },
)

@Composable
internal fun resolveUiText(text: UiText): String = when (text) {
    is UiText.Plain -> text.value
    is UiText.ComposeRes -> stringResource(text.resource, *text.args.toTypedArray())
    is UiText.Failure -> text.fallback?.let { resolveUiText(it) }
        ?: stringResource(Res.string.library_transfer_error_import_failed)
    is UiText.Res -> stringResource(Res.string.library_transfer_error_import_failed)
}

internal fun externalFormatName(format: ExternalListFormat): String = when (format) {
    ExternalListFormat.MAL_XML -> "XML"
    ExternalListFormat.SHIKIMORI_JSON -> "JSON"
}

internal fun externalFormatLabel(format: ExternalListFormat): StringResource = when (format) {
    ExternalListFormat.MAL_XML -> Res.string.library_transfer_format_mal_xml
    ExternalListFormat.SHIKIMORI_JSON -> Res.string.library_transfer_format_shikimori_json
}
