package su.afk.yummy.tv.di.feature.account.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.account.usecase.AddFriendUseCase
import su.afk.yummy.tv.domain.account.usecase.ApplyYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.ChangePasswordUseCase
import su.afk.yummy.tv.domain.account.usecase.CreateYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteAllNotificationsUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteAnimeRatingUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteNotificationUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteProfileImageUseCase
import su.afk.yummy.tv.domain.account.usecase.DeleteYaniDevAppUseCase
import su.afk.yummy.tv.domain.account.usecase.DiscoverLocalAuthDevicesUseCase
import su.afk.yummy.tv.domain.account.usecase.EnsureYaniDevAppTokenUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.GetYaniDevAppsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAllUserAnimeListsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAnimeCollectionsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAnimeListStateUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAnimeListStatsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAnimeRatingSummaryUseCase
import su.afk.yummy.tv.domain.account.usecase.GetAnimeUserRatingUseCase
import su.afk.yummy.tv.domain.account.usecase.GetCachedProfileNotificationsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetCachedUserProfileSummaryUseCase
import su.afk.yummy.tv.domain.account.usecase.GetCachedUserStatsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetEditableProfileUseCase
import su.afk.yummy.tv.domain.account.usecase.GetFriendshipUseCase
import su.afk.yummy.tv.domain.account.usecase.GetNotificationCountsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetPasskeyCreationOptionsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetPasskeyLoginRequestUseCase
import su.afk.yummy.tv.domain.account.usecase.GetProfileNotificationsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetSavedAccountsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserCollectionsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserFavoriteAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserFriendsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserPostsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserProfileByNicknameUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserProfileSummaryUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserReviewsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetUserStatsUseCase
import su.afk.yummy.tv.domain.account.usecase.GetVideoSubscriptionsUseCase
import su.afk.yummy.tv.domain.account.usecase.HasCachedUserListsUseCase
import su.afk.yummy.tv.domain.account.usecase.LoginUseCase
import su.afk.yummy.tv.domain.account.usecase.LoginWithPasskeyUseCase
import su.afk.yummy.tv.domain.account.usecase.LogoutUseCase
import su.afk.yummy.tv.domain.account.usecase.MarkAllNotificationsReadUseCase
import su.afk.yummy.tv.domain.account.usecase.MarkNotificationReadUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.ObserveAnimeUserRatingUseCase
import su.afk.yummy.tv.domain.account.usecase.RefreshAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.RefreshYaniQuotaUseCase
import su.afk.yummy.tv.domain.account.usecase.RegisterPasskeyUseCase
import su.afk.yummy.tv.domain.account.usecase.RegisterUserUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveFriendUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveSavedAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveWatchedVideosUseCase
import su.afk.yummy.tv.domain.account.usecase.RequestPasswordResetUseCase
import su.afk.yummy.tv.domain.account.usecase.ResolveNotificationAnimeIdUseCase
import su.afk.yummy.tv.domain.account.usecase.RestoreAccountSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.account.usecase.SearchUsersUseCase
import su.afk.yummy.tv.domain.account.usecase.SelectSavedAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeFavoriteUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeRatingUseCase
import su.afk.yummy.tv.domain.account.usecase.SetVideoSubscriptionUseCase
import su.afk.yummy.tv.domain.account.usecase.StartLocalAuthServerUseCase
import su.afk.yummy.tv.domain.account.usecase.StopLocalAuthServerUseCase
import su.afk.yummy.tv.domain.account.usecase.SyncVideoWatchesUseCase
import su.afk.yummy.tv.domain.account.usecase.TransferSessionUseCase
import su.afk.yummy.tv.domain.account.usecase.UnlinkAccountUseCase
import su.afk.yummy.tv.domain.account.usecase.UpdateOnlineStatusUseCase
import su.afk.yummy.tv.domain.account.usecase.UpdateProfileUseCase
import su.afk.yummy.tv.domain.account.usecase.UploadProfileImageUseCase

val featureAccountDomainModule = module {
    factory { AddFriendUseCase(repository = get()) }
    factory { ApplyYaniDevAppUseCase(repository = get()) }
    factory { ChangePasswordUseCase(repository = get()) }
    factory { CreateYaniDevAppUseCase(repository = get()) }
    factory { DeleteAllNotificationsUseCase(repository = get()) }
    factory { DeleteAnimeRatingUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { DeleteNotificationUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { DeleteProfileImageUseCase(repository = get()) }
    factory { DeleteYaniDevAppUseCase(repository = get()) }
    factory { DiscoverLocalAuthDevicesUseCase(repository = get()) }
    factory { EnsureYaniDevAppTokenUseCase(repository = get()) }
    factory { GetAccountSessionUseCase(repository = get()) }
    factory { GetYaniDevAppsUseCase(repository = get()) }
    factory { GetAllUserAnimeListsUseCase(repository = get()) }
    factory { GetAnimeCollectionsUseCase(repository = get()) }
    factory { GetAnimeListStateUseCase(repository = get()) }
    factory { GetAnimeListStatsUseCase(repository = get()) }
    factory { GetAnimeRatingSummaryUseCase(repository = get()) }
    factory { GetAnimeUserRatingUseCase(repository = get()) }
    factory { GetCachedProfileNotificationsUseCase(repository = get()) }
    factory { GetCachedUserProfileSummaryUseCase(repository = get()) }
    factory { GetCachedUserStatsUseCase(repository = get()) }
    factory { GetEditableProfileUseCase(repository = get()) }
    factory { GetFriendshipUseCase(repository = get()) }
    factory { GetNotificationCountsUseCase(repository = get()) }
    factory { GetPasskeyCreationOptionsUseCase(repository = get()) }
    factory { GetPasskeyLoginRequestUseCase(repository = get()) }
    factory { GetProfileNotificationsUseCase(repository = get()) }
    factory { GetSavedAccountsUseCase(repository = get()) }
    factory { GetUserAnimeListUseCase(repository = get()) }
    factory { GetUserCollectionsUseCase(repository = get()) }
    factory { GetUserFavoriteAnimeListUseCase(repository = get()) }
    factory { GetUserFriendsUseCase(repository = get()) }
    factory { GetUserPostsUseCase(repository = get()) }
    factory { GetUserProfileByNicknameUseCase(repository = get()) }
    factory { GetUserProfileSummaryUseCase(repository = get()) }
    factory { GetUserReviewsUseCase(repository = get()) }
    factory { GetUserStatsUseCase(repository = get()) }
    factory { GetVideoSubscriptionsUseCase(repository = get()) }
    factory { HasCachedUserListsUseCase(repository = get()) }
    factory { LoginUseCase(repository = get()) }
    factory { LoginWithPasskeyUseCase(repository = get()) }
    factory { LogoutUseCase(repository = get()) }
    factory { MarkAllNotificationsReadUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { MarkNotificationReadUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { ObserveAccountSessionUseCase(repository = get()) }
    factory { ObserveAnimeUserRatingUseCase(repository = get()) }
    factory { RefreshAccountUseCase(repository = get()) }
    factory { RefreshYaniQuotaUseCase(repository = get()) }
    factory { RegisterPasskeyUseCase(repository = get()) }
    factory { RegisterUserUseCase(repository = get()) }
    factory { RemoveAnimeListUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { RemoveFriendUseCase(repository = get()) }
    factory { RemoveSavedAccountUseCase(repository = get()) }
    factory { RemoveWatchedVideosUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { RequestPasswordResetUseCase(repository = get()) }
    factory { ResolveNotificationAnimeIdUseCase(repository = get()) }
    factory { RestoreAccountSessionUseCase(repository = get()) }
    factory { SaveVideoWatchProgressUseCase(repository = get()) }
    factory { SearchUsersUseCase(repository = get()) }
    factory { SelectSavedAccountUseCase(repository = get()) }
    factory { SetAnimeFavoriteUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { SetAnimeListUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { SetAnimeRatingUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { SetVideoSubscriptionUseCase(repository = get(), mutationErrorNotifier = get()) }
    factory { StartLocalAuthServerUseCase(repository = get()) }
    factory { StopLocalAuthServerUseCase(repository = get()) }
    factory { SyncVideoWatchesUseCase(repository = get()) }
    factory { TransferSessionUseCase(repository = get()) }
    factory { UnlinkAccountUseCase(repository = get()) }
    factory { UpdateOnlineStatusUseCase(repository = get()) }
    factory { UpdateProfileUseCase(repository = get()) }
    factory { UploadProfileImageUseCase(repository = get()) }
}
