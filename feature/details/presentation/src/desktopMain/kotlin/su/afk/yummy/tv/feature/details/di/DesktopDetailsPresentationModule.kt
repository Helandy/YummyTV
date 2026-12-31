package su.afk.yummy.tv.feature.details.di

import kotlinx.coroutines.flow.combine
import org.jetbrains.compose.resources.getString
import org.koin.dsl.module
import su.afk.yummy.tv.core.common.coroutines.runSuspendCatching
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnail
import su.afk.yummy.tv.core.utils.episode.EpisodeThumbnailResolver
import su.afk.yummy.tv.domain.anime.model.AnimeRelationKind
import su.afk.yummy.tv.domain.anime.repository.EpisodeMarkRepository
import su.afk.yummy.tv.domain.library.usecase.SetLibraryUserRatingUseCase
import su.afk.yummy.tv.domain.player.model.PlayerStreamRequest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.domain.videodownload.repository.DesktopDownloadRepository
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.details.details.handler.DetailsPlayback
import su.afk.yummy.tv.feature.details.details.model.DetailsPlayerSelection
import su.afk.yummy.tv.feature.details.episodes.EpisodesViewModel
import su.afk.yummy.tv.feature.details.episodes.dubbings.EpisodeDubbingsViewModel
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeDownloadHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeStream
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchLaterHandler
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeWatchedHandler
import su.afk.yummy.tv.feature.details.mapper.episodeStatuses
import su.afk.yummy.tv.feature.details.navigator.DetailsRelationKind
import su.afk.yummy.tv.feature.details.navigator.DetailsSiteLinkDestination
import su.afk.yummy.tv.feature.details.rating.RatingViewModel
import su.afk.yummy.tv.feature.details.rating.handler.RatingMutationHandler
import su.afk.yummy.tv.feature.details.relation.RelationViewModel
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_download_dubbing_unavailable
import su.afk.yummy.tv.feature.details.resources.details_download_enqueue_error
import su.afk.yummy.tv.feature.details.resources.details_download_replace_delete_error
import su.afk.yummy.tv.feature.details.resources.details_download_resolve_error
import su.afk.yummy.tv.feature.details.resources.details_download_resolving_quality
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_added
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_removed
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_quality_auto
import su.afk.yummy.tv.feature.details.resources.details_rating_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_auth_required
import su.afk.yummy.tv.feature.details.resources.details_similar_mutation_error
import su.afk.yummy.tv.feature.details.screenshots.ScreenshotsViewModel
import su.afk.yummy.tv.feature.details.similar.SimilarViewModel
import su.afk.yummy.tv.feature.details.sitelink.DetailsSiteLinkViewModel
import su.afk.yummy.tv.feature.details.sitelink.SiteLinkInputViewModel
import su.afk.yummy.tv.feature.details.subscriptions.SubscriptionsViewModel
import su.afk.yummy.tv.feature.details.viewingorder.ViewingOrderViewModel
import su.afk.yummy.tv.feature.player.IPlayerNavigator

val desktopDetailsPresentationModule = module {
    factory {
        val resolvePlayerStream = get<ResolvePlayerStreamUseCase>()
        val queue = get<DesktopDownloadRepository>()
        val thumbnailResolver = get<EpisodeThumbnailResolver>()
        val strings = get<StringProvider>()
        EpisodeDownloadHandler(
            prepareDownloadQualities = get(),
            enqueueVideoDownload = get(),
            cancelOrDeleteVideoDownload = get(),
            clearVideoDownloadError = get(),
            downloadSettings = get<SettingsStore>(),
            resolutionError = { strings.getString(Res.string.details_download_resolve_error) },
            thumbnail = { id, episode, url ->
                thumbnailResolver.resolveUrl(
                    EpisodeThumbnail(animeId = id, episode = episode, iframeUrl = url),
                ).orEmpty()
            },
            resolveStream = { url ->
                val autoLabel = strings.getString(Res.string.details_quality_auto)
                val request = PlayerStreamRequest(iframeUrl = url, autoQualityLabel = autoLabel)
                when (val result = resolvePlayerStream(request)) {
                    is PlayerStreamResolveResult.Stream ->
                        EpisodeStream.Ready(result.url, result.headers, result.qualities, result.qualityHeaders)
                    is PlayerStreamResolveResult.KodikBlocked -> EpisodeStream.Failed(result.message)
                    is PlayerStreamResolveResult.Unavailable ->
                        EpisodeStream.Failed(
                            result.message ?: strings.getString(Res.string.details_download_dubbing_unavailable),
                        )
                    is PlayerStreamResolveResult.Failed -> EpisodeStream.Failed(null)
                    PlayerStreamResolveResult.Unsupported -> {
                        val path = url.substringBefore('?').lowercase()
                        val isDirectMedia = listOf(".m3u8", ".mp4", ".webm", ".mkv").any(path::endsWith)
                        if (isDirectMedia) {
                            val options = linkedMapOf(autoLabel to url)
                            if (path.endsWith(".m3u8")) {
                                runSuspendCatching { queue.heights(url) }.getOrDefault(emptyList()).forEach {
                                    options["${it}p"] = url
                                }
                            }
                            EpisodeStream.Ready(url, emptyMap(), options, emptyMap())
                        } else {
                            EpisodeStream.Failed(null)
                        }
                    }
                }
            },
        )
    }
    factory {
        val marks = get<EpisodeMarkRepository>()
        EpisodeWatchedHandler(
            markEpisodeWatchedLocally = { id, episode, video, duration, meta ->
                marks.mark(id, episode, video, duration, meta.animeTitle, meta.posterUrl)
            },
            clearEpisodeWatchProgress = marks::clear,
            saveVideoWatchProgress = get(),
            syncVideoWatches = get(),
            removeWatchedVideos = get(),
            pendingMutationQueue = get(),
        )
    }
    factory { EpisodeWatchLaterHandler(addWatchLaterEpisode = get(), removeWatchLaterEpisode = get()) }
    factory {
        val nav = get<INavigationManager>()
        val queue = get<DesktopDownloadRepository>()
        EpisodesViewModel.Factory { animeId, pendingEpisode ->
            EpisodesViewModel(
                animeId = animeId,
                pendingEpisode = null,
                scrollTarget = pendingEpisode,
                errorHandler = get(),
                retryStorage = get(),
                nav = nav,
                detailsNavigator = get(),
                appLifecycleSettingsStore = get(),
                navigateDownloads = { nav.switchRoot(RootTab.DOWNLOADS) },
                getAnimeDetails = get(),
                observeAnimeVideos = get(),
                getAnimeEpisodeInfo = get(),
                observeAnimeEpisodeFlags = get(),
                appearanceSettingsStore = get(),
                refreshAnimeVideos = get(),
                observeAnimeWatchProgress = get(),
                settingsStore = get<PlayerSettingsStore>(),
                observeAccountSession = get(),
                playerNavigationHandler = get(),
                sourceStars = get(),
                downloadHandler = get(),
                onDownloadQueued = { nav.switchRoot(RootTab.DOWNLOADS) },
                watchedHandler = get(),
                watchLaterHandler = get(),
                observeVideoDownloadStatuses = { id, videos ->
                    combine(queue.tasks, videos) { tasks, sources -> tasks.episodeStatuses(id, sources) }
                },
                observeWatchLaterEpisodes = get(),
                stringProvider = get(),
                analytics = get(),
            )
        }
    }
    factory {
        EpisodeDubbingsViewModel.Factory { animeId, episode ->
            EpisodeDubbingsViewModel(
                animeId = animeId,
                episode = episode,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                getAnimeDetails = get(),
                getAnimeVideos = get(),
                settingsStore = get<PlayerSettingsStore>(),
                playerNavigationHandler = get(),
                sourceStars = get(),
                analytics = get(),
            )
        }
    }
    factory {
        RatingViewModel.Factory { animeId ->
            val handler = RatingMutationHandler(
                getAnimeRatingSummary = get(),
                getAnimeListStats = get(),
                getAnimeUserRating = get(),
                setAnimeRating = get(),
                deleteAnimeRating = get(),
                pendingMutationQueue = get(),
                setLibraryUserRating = get(),
            )
            RatingViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                ratingMutationHandler = handler,
                settingsStore = get(),
                analytics = get(),
            )
        }
    }
    factory {
        RelationViewModel.Factory { kind, id, url ->
            RelationViewModel(
                kind = AnimeRelationKind.valueOf(kind.name),
                id = id,
                url = url,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                getAnimeRelation = get(),
            )
        }
    }
    factory {
        SiteLinkInputViewModel(errorHandler = get(), retryStorage = get(), nav = get())
    }
    factory {
        DetailsSiteLinkViewModel.Factory { slug ->
            DetailsSiteLinkViewModel(
                slug = slug,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                resolveAnimeId = get(),
            )
        }
    }
    factory {
        SimilarViewModel.Factory { animeId ->
            SimilarViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                getAnimeRecommendations = get(),
                setAnimeRecommendationIgnored = get(),
                voteAnimeRecommendation = get(),
                settingsStore = get(),
                analytics = get(),
            )
        }
    }
    factory {
        ViewingOrderViewModel.Factory { animeId ->
            ViewingOrderViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                detailsNavigator = get(),
                getAnimeDetails = get(),
                analytics = get(),
            )
        }
    }
    factory {
        SubscriptionsViewModel.Factory { animeId ->
            SubscriptionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                subscriptionHandler = get(),
                analytics = get(),
                appLifecycleSettingsStore = get(),
            )
        }
    }
    factory {
        ScreenshotsViewModel.Factory { animeId ->
            ScreenshotsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                imageViewNavigator = get(),
                getAnimeDetails = get(),
                getAnimeEpisodeFrames = get(),
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val downloads = get<DesktopDownloadRepository>()
        val playerNavigator = get<IPlayerNavigator>()
        DetailsPlayback(
            confirmOpen = { true },
            select = { video, _, _ -> DetailsPlayerSelection.Navigate(video) },
            prepare = { video, title, id, poster, resumeMs ->
                {
                    nav.navigate(
                        playerNavigator.getPlayerDest(
                            iframeUrl = video.iframeUrl,
                            animeTitle = title,
                            episode = video.episode,
                            playerName = video.player,
                            dubbing = video.dubbing,
                            selectedVideoId = video.id,
                            selectedPlayerId = video.playerId,
                            animeId = id,
                            posterUrl = poster,
                            resumeFromMs = resumeMs,
                        ),
                    )
                }
            },
            openDownload = { id ->
                val uri = downloads.open(id)
                if (uri == null) {
                    nav.switchRoot(RootTab.DOWNLOADS)
                } else {
                    val title = downloads.tasks.value.firstOrNull { it.id == id }?.title.orEmpty()
                    nav.navigate(playerNavigator.getLocalFilePlayerDest(uri, title))
                }
            },
        )
    }
}
