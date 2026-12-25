package su.afk.yummy.tv.feature.player.mapper

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_loading_stream
import su.afk.yummy.tv.feature.player.resources.player_problem_episode_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_link_not_found
import su.afk.yummy.tv.feature.player.resources.player_problem_player_not_found
import su.afk.yummy.tv.feature.player.resources.player_resolve_checking_qualities
import su.afk.yummy.tv.feature.player.resources.player_resolve_decoding_links
import su.afk.yummy.tv.feature.player.resources.player_resolve_extracting_link
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_checking_qualities
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_decoding_links
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_extracting_link
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_fetching_page
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_loading_player_script
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_loading_playlist
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_opening_session
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_parsing_page
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_requesting_stream
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_response_error
import su.afk.yummy.tv.feature.player.resources.player_resolve_failed_selecting_dubbing
import su.afk.yummy.tv.feature.player.resources.player_resolve_fetching_page
import su.afk.yummy.tv.feature.player.resources.player_resolve_loading_player_script
import su.afk.yummy.tv.feature.player.resources.player_resolve_loading_playlist
import su.afk.yummy.tv.feature.player.resources.player_resolve_opening_session
import su.afk.yummy.tv.feature.player.resources.player_resolve_parsing_page
import su.afk.yummy.tv.feature.player.resources.player_resolve_requesting_stream
import su.afk.yummy.tv.feature.player.resources.player_resolve_response_error
import su.afk.yummy.tv.feature.player.resources.player_resolve_retrying
import su.afk.yummy.tv.feature.player.resources.player_resolve_searching_episode
import su.afk.yummy.tv.feature.player.resources.player_resolve_selecting_dubbing
import su.afk.yummy.tv.feature.player.resources.player_resolve_waiting_for_ad
import su.afk.yummy.tv.feature.player.resources.player_resolve_waiting_for_torrent
import su.afk.yummy.tv.feature.player.resources.player_resolve_waiting_for_torrent_file
import org.jetbrains.compose.resources.StringResource

import su.afk.yummy.tv.core.common.player.PlayerStreamResolveStatus

/** Текст шага на экране ожидания потока. */
fun PlayerStreamResolveStatus?.loadingTextRes(): StringResource = when (this) {
    null, PlayerStreamResolveStatus.Preparing -> Res.string.player_loading_stream
    PlayerStreamResolveStatus.FetchingPage -> Res.string.player_resolve_fetching_page
    PlayerStreamResolveStatus.ParsingPage -> Res.string.player_resolve_parsing_page
    PlayerStreamResolveStatus.RequestingStream -> Res.string.player_resolve_requesting_stream
    PlayerStreamResolveStatus.CheckingQualities -> Res.string.player_resolve_checking_qualities
    PlayerStreamResolveStatus.OpeningSession -> Res.string.player_resolve_opening_session
    PlayerStreamResolveStatus.Retrying -> Res.string.player_resolve_retrying
    PlayerStreamResolveStatus.ResponseError -> Res.string.player_resolve_response_error
    PlayerStreamResolveStatus.LoadingPlayerScript -> Res.string.player_resolve_loading_player_script
    PlayerStreamResolveStatus.SelectingDubbing -> Res.string.player_resolve_selecting_dubbing
    PlayerStreamResolveStatus.DecodingLinks -> Res.string.player_resolve_decoding_links
    PlayerStreamResolveStatus.SearchingEpisode -> Res.string.player_resolve_searching_episode
    PlayerStreamResolveStatus.ExtractingLink -> Res.string.player_resolve_extracting_link
    PlayerStreamResolveStatus.LoadingPlaylist -> Res.string.player_resolve_loading_playlist
    PlayerStreamResolveStatus.EpisodeNotFound -> Res.string.player_problem_episode_not_found
    PlayerStreamResolveStatus.PlayerNotFound -> Res.string.player_problem_player_not_found
    PlayerStreamResolveStatus.LinkNotFound -> Res.string.player_problem_link_not_found
    PlayerStreamResolveStatus.WaitingForAd -> Res.string.player_resolve_waiting_for_ad
    PlayerStreamResolveStatus.WaitingForTorrent -> Res.string.player_resolve_waiting_for_torrent
    PlayerStreamResolveStatus.WaitingForTorrentFile -> Res.string.player_resolve_waiting_for_torrent_file
}

/** Строка ошибки: на каком шаге оборвалось получение потока. */
fun PlayerStreamResolveStatus.failedStepTextRes(): StringResource = when (this) {
    PlayerStreamResolveStatus.Preparing,
    PlayerStreamResolveStatus.FetchingPage,
        -> Res.string.player_resolve_failed_fetching_page

    PlayerStreamResolveStatus.ParsingPage -> Res.string.player_resolve_failed_parsing_page
    PlayerStreamResolveStatus.RequestingStream,
    PlayerStreamResolveStatus.Retrying,
    PlayerStreamResolveStatus.WaitingForAd,
    PlayerStreamResolveStatus.WaitingForTorrent,
    PlayerStreamResolveStatus.WaitingForTorrentFile,
        -> Res.string.player_resolve_failed_requesting_stream

    PlayerStreamResolveStatus.ResponseError -> Res.string.player_resolve_failed_response_error
    PlayerStreamResolveStatus.CheckingQualities -> Res.string.player_resolve_failed_checking_qualities
    PlayerStreamResolveStatus.LoadingPlayerScript -> Res.string.player_resolve_failed_loading_player_script
    PlayerStreamResolveStatus.SelectingDubbing -> Res.string.player_resolve_failed_selecting_dubbing
    PlayerStreamResolveStatus.DecodingLinks -> Res.string.player_resolve_failed_decoding_links
    PlayerStreamResolveStatus.SearchingEpisode -> Res.string.player_problem_episode_not_found
    PlayerStreamResolveStatus.ExtractingLink -> Res.string.player_resolve_failed_extracting_link
    PlayerStreamResolveStatus.LoadingPlaylist -> Res.string.player_resolve_failed_loading_playlist
    PlayerStreamResolveStatus.EpisodeNotFound -> Res.string.player_problem_episode_not_found
    PlayerStreamResolveStatus.PlayerNotFound -> Res.string.player_problem_player_not_found
    PlayerStreamResolveStatus.LinkNotFound -> Res.string.player_problem_link_not_found
    PlayerStreamResolveStatus.OpeningSession -> Res.string.player_resolve_failed_opening_session
}
