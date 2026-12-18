package su.afk.yummy.tv.feature.account.di

import org.koin.dsl.module
import su.afk.yummy.tv.domain.anime.usecase.GetMeaningfulAnimeProgressUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.account.account.AccountAnalytics
import su.afk.yummy.tv.feature.account.account.createAndroidAccountViewModel
import su.afk.yummy.tv.feature.account.account.handler.AccountAuthHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountHubHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountLocalAuthHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountNotificationHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountNotificationMutationHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountSessionHandler
import su.afk.yummy.tv.feature.account.chooser.createAndroidAccountChooserViewModel
import su.afk.yummy.tv.feature.account.friends.FriendsViewModel
import su.afk.yummy.tv.feature.account.friends.createAndroidFriendsViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthAnalytics
import su.afk.yummy.tv.feature.account.localauth.createAndroidLocalAuthViewModel
import su.afk.yummy.tv.feature.account.mysubscriptions.createAndroidMySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.navigator.AccountNavigator
import su.afk.yummy.tv.feature.account.notifications.createAndroidNotificationsViewModel
import su.afk.yummy.tv.feature.account.passwordreset.createAndroidPasswordResetViewModel
import su.afk.yummy.tv.feature.account.passwordreset.handler.PasswordResetHandler
import su.afk.yummy.tv.feature.account.profileedit.createAndroidProfileEditViewModel
import su.afk.yummy.tv.feature.account.profileedit.handler.ProfileEditHandler
import su.afk.yummy.tv.feature.account.registration.createAndroidRegistrationViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileAnalytics
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.userprofile.createAndroidUserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.createAndroidUserProfileViewModel
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileCommentsHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileContentHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileFriendshipHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfilePagingFetchHandler
import su.afk.yummy.tv.feature.account.usersearch.createAndroidUserSearchViewModel

val featureAccountPresentationModule = module {
    factory { AccountAnalytics(tracker = get()) }
    factory {
        createAndroidAccountViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            settingsStore = get(),
            observeAccountSession = get(),
            videoDownloadNavigator = get(),
            accountNavigator = get(),
            faqNavigator = get(),
            sitePagesNavigator = get(),
            settingsNavigator = get(),
            sessionHandler = get(),
            hubHandler = get(),
            localAuthHandler = get(),
            analytics = get(),
            localAuthAnalytics = get(),
        )
    }
    factory {
        AccountAuthHandler(
            loginUseCase = get(),
            getPasskeyLoginRequestUseCase = get(),
            loginWithPasskeyUseCase = get(),
            logoutUseCase = get(),
            refreshAccountUseCase = get(),
            syncVideoWatches = get(),
            refreshHomeFeed = get(),
            getMeaningfulVideoProgress = get<GetMeaningfulAnimeProgressUseCase>()::invoke,
            analyticsTracker = get(),
            errorHandler = get(),
        )
    }
    factory {
        AccountHubHandler(
            settingsStore = get(),
            getUserProfileSummary = get(),
            getUserStats = get(),
            getNotifications = get(),
            getNotificationCounts = get(),
            getCachedUserProfileSummary = get(),
            getCachedUserStats = get(),
            getCachedNotifications = get(),
        )
    }
    factory {
        AccountLocalAuthHandler(
            startServerUseCase = get(),
            stopServerUseCase = get(),
            discoverDevicesUseCase = get(),
            transferSessionUseCase = get(),
            authPreferences = get(),
        )
    }
    factory {
        AccountNotificationHandler(
            settingsStore = get(),
            resolveNotificationAnimeId = get(),
            markNotificationReadUseCase = get(),
            markAllNotificationsReadUseCase = get(),
            deleteNotificationUseCase = get(),
            deleteAllNotificationsUseCase = get(),
        )
    }
    factory { AccountNotificationMutationHandler(notificationHandler = get()) }
    factory { AccountSessionHandler(authHandler = get()) }
    factory {
        createAndroidAccountChooserViewModel(
            getSavedAccounts = get(),
            getSession = get(),
            observeSession = get(),
            selectAccount = get(),
            removeAccount = get(),
            lifecycleSettings = get(),
            errorHandler = get(),
            retryStorage = get(),
        )
    }
    factory {
        FriendsViewModel.Factory { userId ->
            createAndroidFriendsViewModel(
                userId = userId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                getUserFriends = get(),
                getAccountSession = get(),
                messagesNavigator = get(),
            )
        }
    }
    factory { LocalAuthAnalytics(tracker = get()) }
    factory {
        createAndroidLocalAuthViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            localAuthHandler = get(),
            analytics = get(),
        )
    }
    factory {
        createAndroidMySubscriptionsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            getAccountSession = get(),
            getVideoSubscriptions = get(),
        )
    }
    factory { AccountNavigator() }
    factory {
        createAndroidNotificationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            settingsStore = get(),
            observeAccountSession = get(),
            detailsNavigator = get(),
            commentsNavigator = get(),
            accountNavigator = get(),
            hubHandler = get(),
            notificationHandler = get(),
            notificationMutationHandler = get(),
            analytics = get(),
        )
    }
    factory { createAndroidPasswordResetViewModel(errorHandler = get(), retryStorage = get(), nav = get(), handler = get()) }
    factory { PasswordResetHandler(requestPasswordReset = get()) }
    factory {
        createAndroidProfileEditViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            handler = get(),
            settingsStore = get(),
        )
    }
    factory {
        ProfileEditHandler(
            getProfile = get(),
            updateProfile = get(),
            uploadImage = get(),
            deleteImage = get(),
            changePasswordUseCase = get(),
            getPasskeyCreationOptionsUseCase = get(),
            registerPasskeyUseCase = get(),
            unlinkAccountUseCase = get(),
        )
    }
    factory {
        createAndroidRegistrationViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            registerUserUseCase = get(),
        )
    }
    factory { UserProfileAnalytics(tracker = get()) }
    factory {
        UserProfileResolverViewModel.Factory { nickname ->
            createAndroidUserProfileResolverViewModel(
                nickname = nickname,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                getProfile = get(),
            )
        }
    }
    factory {
        UserProfileViewModel.Factory { userId ->
            createAndroidUserProfileViewModel(
                userId = userId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                collectionNavigator = get(),
                detailsNavigator = get(),
                messagesNavigator = get(),
                postsNavigator = get(),
                reviewsNavigator = get(),
                commentsNavigator = get(),
                contentHandler = get(),
                pagingFetchHandler = get(),
                friendshipHandler = get(),
                commentsHandler = get(),
                appearanceSettingsStore = get(),
                collectionMutationNotifier = get(),
                analytics = get(),
            )
        }
    }
    factory { UserProfileCommentsHandler(getComments = get()) }
    factory {
        UserProfileContentHandler(
            getUserProfileSummary = get(),
            getUserStats = get(),
            getUserFavoriteAnimeList = get(),
            getUserAnimeList = get(),
        )
    }
    factory {
        UserProfileFriendshipHandler(
            getAccountSession = get(),
            getFriendship = get(),
            addFriend = get(),
            removeFriend = get(),
        )
    }
    factory {
        UserProfilePagingFetchHandler(
            getUserCollections = get(),
            getUserPosts = get(),
            getUserReviews = get(),
            getUserFriends = get(),
        )
    }
    factory {
        createAndroidUserSearchViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            accountNavigator = get(),
            searchUsers = get(),
        )
    }
    single<IAccountNavigator> { get<AccountNavigator>() }
}
