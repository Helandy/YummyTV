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
import su.afk.yummy.tv.feature.details.resources.details_quality_auto
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_added
import su.afk.yummy.tv.feature.details.resources.details_episode_watch_later_removed
import su.afk.yummy.tv.feature.details.resources.details_episode_watched_sync_failed
import su.afk.yummy.tv.feature.details.resources.details_load_error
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
                thumbnailResolver.resolveUrl(EpisodeThumbnail(animeId = id, episode = episode, iframeUrl = url)).orEmpty()
            },
            resolveStream = { url ->
                val autoLabel = strings.getString(Res.string.details_quality_auto)
                val request = PlayerStreamRequest(iframeUrl = url, autoQualityLabel = autoLabel)
                when (val result = resolvePlayerStream(request)) {
                    is PlayerStreamResolveResult.Stream ->
                        EpisodeStream.Ready(result.url, result.headers, result.qualities, result.qualityHeaders)
                    is PlayerStreamResolveResult.KodikBlocked -> EpisodeStream.Failed(result.message)
                    is PlayerStreamResolveResult.Unavailable ->
                        EpisodeStream.Failed(result.message ?: strings.getString(Res.string.details_download_dubbing_unavailable))
                    is PlayerStreamResolveResult.Failed -> EpisodeStream.Failed(null)
                    PlayerStreamResolveResult.Unsupported -> {
                        val path = url.substringBefore('?').lowercase()
                        if (path.endsWith(".m3u8") || path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mkv")) {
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
            removeWatchedVideos = get(),
            pendingMutationQueue = get(),
        )
    }
    factory { EpisodeWatchLaterHandler(addWatchLaterEpisode = get(), removeWatchLaterEpisode = get()) }
    factory {
        val nav = get<INavigationManager>()
        val queue = get<DesktopDownloadRepository>()
        val details = get<IDetailsNavigator>()
        EpisodesViewModel.Factory { animeId, pendingEpisode ->
            EpisodesViewModel(
                animeId = animeId,
                pendingEpisode = null,
                scrollTarget = pendingEpisode,
                errorHandler = get(),
                retryStorage = get(),
                navigateBack = { nav.back() },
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
                openDubbings = { id, episode -> nav.navigate(details.getEpisodeDubbingsDest(id, episode)) },
                onDownloadQueued = { nav.switchRoot(RootTab.DOWNLOADS) },
                watchedHandler = get(),
                watchLaterHandler = get(),
                observeVideoDownloadStatuses = { id, videos ->
                    combine(queue.tasks, videos) { tasks, sources -> tasks.episodeStatuses(id, sources) }
                },
                observeWatchLaterEpisodes = get(),
                watchLaterMessage = { removed ->
                    getString(if (removed) Res.string.details_episode_watch_later_removed else Res.string.details_episode_watch_later_added)
                },
                textEpisodeWatchedSyncFailed = { getString(Res.string.details_episode_watched_sync_failed) },
                textDownloadResolvingQuality = { getString(Res.string.details_download_resolving_quality) },
                textDownloadReplaceDeleteError = { getString(Res.string.details_download_replace_delete_error) },
                textDownloadEnqueueError = { getString(Res.string.details_download_enqueue_error) },
                analytics = get(),
            )
        }
    }
    factory {
        EpisodeDubbingsViewModel.Factory { animeId, episode ->
            val nav = get<INavigationManager>()
            EpisodeDubbingsViewModel(
                animeId = animeId,
                episode = episode,
                errorHandler = get(),
                retryStorage = get(),
                navigateBack = { nav.back() },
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
            val nav = get<INavigationManager>()
            val settings = get<YaniAccountSettingsStore>()
            val handler = RatingMutationHandler(
                getAnimeRatingSummary = get(),
                getAnimeListStats = get(),
                getAnimeUserRating = get(),
                setAnimeRating = get(),
                deleteAnimeRating = get(),
                pendingMutationQueue = get(),
                setLibraryUserRating = get<SetLibraryUserRatingUseCase>()::invoke,
            )
            RatingViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                ratingMutationHandler = handler,
                userIds = settings.yaniUserId,
                loadError = UiText.ComposeRes(Res.string.details_load_error),
                authRequired = { UiText.ComposeRes(Res.string.details_rating_auth_required) },
                analytics = get(),
            )
        }
    }
    factory {
        RelationViewModel.Factory { kind, id, url ->
            val nav = get<INavigationManager>()
            val details = get<IDetailsNavigator>()
            RelationViewModel(
                kind = AnimeRelationKind.valueOf(kind.name), id = id, url = url,
                errorHandler = get(), retryStorage = get(), back = { nav.back() },
                openDetails = { nav.navigate(details.getDetailsDest(it)) },
                openGenre = { nav.navigate(details.getRelationDest(DetailsRelationKind.GENRE, it)) },
                getAnimeRelation = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        SiteLinkInputViewModel(get(), get(), { nav.navigate(DetailsSiteLinkDestination(it)) }, nav::back)
    }
    factory {
        DetailsSiteLinkViewModel.Factory { slug ->
            val nav = get<INavigationManager>()
            val details = get<IDetailsNavigator>()
            DetailsSiteLinkViewModel(
                slug = slug,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                isCurrent = { nav.backStack.lastOrNull() == DetailsSiteLinkDestination(slug) },
                replaceWithAnime = { nav.replace(details.getDetailsDest(it)) },
                resolveAnimeId = get(),
            )
        }
    }
    factory {
        SimilarViewModel.Factory { animeId ->
            val nav = get<INavigationManager>()
            val details = get<IDetailsNavigator>()
            val settings = get<YaniAccountSettingsStore>()
            SimilarViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openAnime = { nav.navigate(details.getDetailsDest(it)) },
                getAnimeRecommendations = get(),
                setAnimeRecommendationIgnored = get(),
                voteAnimeRecommendation = get(),
                hiddenIdsFlow = settings.hiddenRecommendationIds,
                userIds = settings.yaniUserId,
                authRequired = { UiText.ComposeRes(Res.string.details_similar_auth_required) },
                mutationError = { UiText.ComposeRes(Res.string.details_similar_mutation_error) },
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        ViewingOrderViewModel.Factory { animeId ->
            ViewingOrderViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openAnime = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                getAnimeDetails = get(),
                analytics = get(),
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val appLifecycleSettingsStore = get<AppLifecycleSettingsStore>()
        SubscriptionsViewModel.Factory { animeId ->
            SubscriptionsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                subscriptionHandler = get(),
                analytics = get(),
                permissionRequested = appLifecycleSettingsStore.notificationPermissionRequested,
                markRequested = appLifecycleSettingsStore::markNotificationPermissionRequested,
            )
        }
    }
    factory {
        val nav = get<INavigationManager>()
        val imageViewNavigator = get<IImageViewNavigator>()
        ScreenshotsViewModel.Factory { animeId ->
            ScreenshotsViewModel(
                animeId = animeId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                getAnimeDetails = get(),
                getAnimeEpisodeFrames = get(),
                analytics = get(),
                showImage = { urls, index, fallbacks ->
                    nav.navigate(imageViewNavigator.galleryWithFallbacks(urls, index, fallbacks))
                },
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
                if (uri == null) nav.switchRoot(RootTab.DOWNLOADS)
                else {
                    val title = downloads.tasks.value.firstOrNull { it.id == id }?.title.orEmpty()
                    nav.navigate(playerNavigator.getLocalFilePlayerDest(uri, title))
                }
            },
        )
    }
}
