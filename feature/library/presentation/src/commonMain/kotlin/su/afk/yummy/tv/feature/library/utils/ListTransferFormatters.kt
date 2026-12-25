package su.afk.yummy.tv.feature.library.utils

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.library.model.AnimeListImportPhase
import su.afk.yummy.tv.domain.library.model.AnimeListImportProgress
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.ImportConflictPolicy
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_tab_completed
import su.afk.yummy.tv.feature.library.resources.library_tab_dropped
import su.afk.yummy.tv.feature.library.resources.library_tab_planned
import su.afk.yummy.tv.feature.library.resources.library_tab_postponed
import su.afk.yummy.tv.feature.library.resources.library_tab_watching
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_overwrite
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_overwrite_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_skip
import su.afk.yummy.tv.feature.library.resources.library_transfer_conflict_skip_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_mal_xml
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_mal_xml_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_shikimori_json
import su.afk.yummy.tv.feature.library.resources.library_transfer_format_shikimori_json_hint
import su.afk.yummy.tv.feature.library.resources.library_transfer_phase_applying
import su.afk.yummy.tv.feature.library.resources.library_transfer_phase_loading_current
import su.afk.yummy.tv.feature.library.resources.library_transfer_phase_resolving
@Composable
fun ExternalListFormat.label(): String = stringResource(
    when (this) {
        ExternalListFormat.MAL_XML -> Res.string.library_transfer_format_mal_xml
        ExternalListFormat.SHIKIMORI_JSON -> Res.string.library_transfer_format_shikimori_json
    },
)

@Composable
fun ExternalListFormat.hint(): String = stringResource(
    when (this) {
        ExternalListFormat.MAL_XML -> Res.string.library_transfer_format_mal_xml_hint
        ExternalListFormat.SHIKIMORI_JSON -> Res.string.library_transfer_format_shikimori_json_hint
    },
)

@Composable
fun ImportConflictPolicy.label(): String = stringResource(
    when (this) {
        ImportConflictPolicy.SKIP_EXISTING -> Res.string.library_transfer_conflict_skip
        ImportConflictPolicy.OVERWRITE -> Res.string.library_transfer_conflict_overwrite
    },
)

@Composable
fun ImportConflictPolicy.hint(): String = stringResource(
    when (this) {
        ImportConflictPolicy.SKIP_EXISTING -> Res.string.library_transfer_conflict_skip_hint
        ImportConflictPolicy.OVERWRITE -> Res.string.library_transfer_conflict_overwrite_hint
    },
)

@Composable
fun UserAnimeList.transferLabel(): String = stringResource(
    when (this) {
        UserAnimeList.WATCHING -> Res.string.library_tab_watching
        UserAnimeList.PLANNED -> Res.string.library_tab_planned
        UserAnimeList.COMPLETED -> Res.string.library_tab_completed
        UserAnimeList.POSTPONED -> Res.string.library_tab_postponed
        UserAnimeList.DROPPED -> Res.string.library_tab_dropped
    },
)

@Composable
fun AnimeListImportProgress.phaseLabel(): String =
    when (phase) {
        AnimeListImportPhase.RESOLVING_TITLES ->
            stringResource(Res.string.library_transfer_phase_resolving, processed, total)
        AnimeListImportPhase.LOADING_CURRENT_LIST ->
            stringResource(Res.string.library_transfer_phase_loading_current)
        AnimeListImportPhase.APPLYING_CHANGES ->
            stringResource(Res.string.library_transfer_phase_applying, processed, total)
    }

fun AnimeListImportProgress.fractionOrNull(): Float? =
    when (phase) {
        AnimeListImportPhase.LOADING_CURRENT_LIST -> null
        AnimeListImportPhase.RESOLVING_TITLES,
        AnimeListImportPhase.APPLYING_CHANGES,
        -> if (total > 0) (processed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else null
    }
