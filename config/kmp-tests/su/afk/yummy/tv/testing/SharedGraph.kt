package su.afk.yummy.tv.testing

import org.koin.core.Koin
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.yani.realtime.YaniRealtimeClient
import su.afk.yummy.tv.domain.account.repository.AccountMutationErrorRepository
import su.afk.yummy.tv.domain.account.repository.AccountRepository
import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository
import su.afk.yummy.tv.domain.account.repository.ProfileNotificationsRepository
import su.afk.yummy.tv.domain.account.repository.ProfileSettingsRepository
import su.afk.yummy.tv.domain.account.repository.UserDirectoryRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileContentRepository
import su.afk.yummy.tv.domain.account.repository.UserProfileRepository
import su.afk.yummy.tv.domain.account.repository.UserStatsRepository
import su.afk.yummy.tv.domain.account.repository.VideoSubscriptionRepository
import su.afk.yummy.tv.domain.account.repository.VideoWatchesRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeRecommendationsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeTrailersRelationsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeVideosRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeWatchProgressRepository
import su.afk.yummy.tv.domain.anime.usecase.GetMeaningfulAnimeProgressUseCase
import su.afk.yummy.tv.domain.catalog.repository.SearchHistoryRepository
import su.afk.yummy.tv.domain.catalog.repository.SearchRepository
import su.afk.yummy.tv.domain.comments.repository.CommentsRepository
import su.afk.yummy.tv.domain.home.repository.HomeFeedRepository
import su.afk.yummy.tv.domain.home.repository.RemoteContinueWatchingRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import su.afk.yummy.tv.domain.library.repository.WatchHistoryRepository
import su.afk.yummy.tv.domain.player.repository.PlayerStreamRepository
import su.afk.yummy.tv.domain.reviews.repository.ReviewMutationRepository
import su.afk.yummy.tv.domain.reviews.repository.ReviewsRepository
import su.afk.yummy.tv.domain.schedule.repository.AnimeScheduleRepository
import su.afk.yummy.tv.domain.settings.repository.ClientPreferencesRepository
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase
import su.afk.yummy.tv.domain.watching.usecase.ResolveContinueWatchingLaunchUseCase
import su.afk.yummy.tv.feature.details.di.DetailsResumeVideoResolver
import su.afk.yummy.tv.feature.schedule.di.ScheduleTimelineBuilder

/** Один набор ожиданий для фактически собранных графов обоих приложений. */
fun Koin.checkSharedGraph(platformChecks: Koin.() -> Unit = {}) {
    platformChecks()
    checkImplementation<AccountMutationErrorRepository>(
        "su.afk.yummy.tv.data.account.repository.DefaultAccountMutationErrorNotifier",
    )
    checkImplementation<AccountRepository>("su.afk.yummy.tv.data.account.repository.YaniAccountRepository")
    checkImplementation<AnimeDetailsRepository>("su.afk.yummy.tv.data.details.repository.YaniAnimeDetailsRepository")
    checkImplementation<AnimeEpisodeMetadataRepository>(
        "su.afk.yummy.tv.data.details.repository.YaniAnimeEpisodeMetadataRepository",
    )
    checkImplementation<AnimeExtrasRepository>("su.afk.yummy.tv.data.account.repository.YaniAnimeExtrasRepository")
    checkImplementation<AnimeRecommendationsRepository>(
        "su.afk.yummy.tv.data.details.repository.YaniAnimeRecommendationsRepository",
    )
    checkImplementation<AnimeScheduleRepository>("su.afk.yummy.tv.data.schedule.repository.CachedScheduleRepository")
    checkImplementation<AnimeTrailersRelationsRepository>(
        "su.afk.yummy.tv.data.details.repository.YaniAnimeTrailersRelationsRepository",
    )
    checkImplementation<AnimeVideosRepository>("su.afk.yummy.tv.data.details.repository.YaniAnimeVideosRepository")
    checkImplementation<AnimeWatchProgressRepository>(
        "su.afk.yummy.tv.data.details.repository.DefaultAnimeWatchProgressRepository",
    )
    checkImplementation<ClientPreferencesRepository>(
        "su.afk.yummy.tv.data.settings.repository.DefaultClientPreferencesRepository",
    )
    checkImplementation<CommentsRepository>("su.afk.yummy.tv.data.comments.repository.YaniCommentsRepository")
    checkImplementation<HomeFeedRepository>("su.afk.yummy.tv.data.home.repository.YaniHomeFeedRepository")
    checkImplementation<LibraryRepository>("su.afk.yummy.tv.data.library.repository.DefaultLibraryRepository")
    checkImplementation<PendingMutationFlusher>("su.afk.yummy.tv.data.main.outbox.PendingMutationFlushRunner")
    checkImplementation<ProfileNotificationsRepository>(
        "su.afk.yummy.tv.data.account.repository.YaniProfileNotificationsRepository",
    )
    checkImplementation<ProfileSettingsRepository>(
        "su.afk.yummy.tv.data.account.repository.YaniProfileSettingsRepository",
    )
    checkImplementation<RemoteContinueWatchingRepository>(
        "su.afk.yummy.tv.data.home.repository.YaniRemoteContinueWatchingRepository",
    )
    checkImplementation<ReviewMutationRepository>(
        "su.afk.yummy.tv.data.reviews.repository.DefaultReviewMutationRepository",
    )
    checkImplementation<ReviewsRepository>("su.afk.yummy.tv.data.reviews.repository.YaniReviewsRepository")
    checkImplementation<SearchHistoryRepository>(
        "su.afk.yummy.tv.data.catalog.repository.DataStoreSearchHistoryRepository",
    )
    checkImplementation<SearchRepository>("su.afk.yummy.tv.data.catalog.repository.YaniSearchRepository")
    checkImplementation<UserDirectoryRepository>("su.afk.yummy.tv.data.account.repository.YaniUserDirectoryRepository")
    checkImplementation<UserListsRepository>("su.afk.yummy.tv.data.account.repository.YaniUserListsRepository")
    checkImplementation<UserProfileContentRepository>(
        "su.afk.yummy.tv.data.account.repository.YaniUserProfileContentRepository",
    )
    checkImplementation<UserProfileRepository>("su.afk.yummy.tv.data.account.repository.YaniUserProfileRepository")
    checkImplementation<UserStatsRepository>("su.afk.yummy.tv.data.account.repository.YaniUserStatsRepository")
    checkImplementation<VideoSubscriptionRepository>(
        "su.afk.yummy.tv.data.account.repository.YaniVideoSubscriptionRepository",
    )
    checkImplementation<VideoWatchesRepository>("su.afk.yummy.tv.data.account.repository.YaniVideoWatchesRepository")
    checkImplementation<WatchHistoryRepository>("su.afk.yummy.tv.data.library.repository.YaniWatchHistoryRepository")
    get<ResolveContinueWatchingLaunchUseCase>()
    get<GetMeaningfulAnimeProgressUseCase>()
    get<FindDownloadedEpisodeUseCase>()
    get<DetailsResumeVideoResolver>()
    get<ScheduleTimelineBuilder>()
    get<PlayerStreamRepository>()
    get<YaniRealtimeClient>()
    get<INavigationManager>()
}

private inline fun <reified T : Any> Koin.checkImplementation(expected: String) {
    val actual = get<T>()::class.qualifiedName
    check(actual == expected) { "${T::class.simpleName}: expected $expected, got $actual" }
}
