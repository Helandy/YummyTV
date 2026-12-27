package su.afk.yummy.tv.feature.account.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppLifecycleSettingsStore
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.domain.anime.usecase.GetMeaningfulAnimeProgressUseCase
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.account.account.AccountAnalytics
import su.afk.yummy.tv.feature.account.account.AccountViewModel
import su.afk.yummy.tv.feature.account.account.handler.AccountAuthHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountHubHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountLocalAuthHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountNotificationHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountNotificationMutationHandler
import su.afk.yummy.tv.feature.account.account.handler.AccountSessionHandler
import su.afk.yummy.tv.feature.account.chooser.AccountChooserViewModel
import su.afk.yummy.tv.feature.account.friends.FriendsViewModel
import su.afk.yummy.tv.feature.account.localauth.LocalAuthAnalytics
import su.afk.yummy.tv.feature.account.localauth.LocalAuthViewModel
import su.afk.yummy.tv.feature.account.mysubscriptions.MySubscriptionsViewModel
import su.afk.yummy.tv.feature.account.navigator.AccountNavigator
import su.afk.yummy.tv.feature.account.navigator.AccountNotificationsDestination
import su.afk.yummy.tv.feature.account.notifications.NotificationsViewModel
import su.afk.yummy.tv.feature.account.passwordreset.PasswordResetViewModel
import su.afk.yummy.tv.feature.account.passwordreset.handler.PasswordResetHandler
import su.afk.yummy.tv.feature.account.profileedit.ProfileEditViewModel
import su.afk.yummy.tv.feature.account.profileedit.handler.ProfileEditHandler
import su.afk.yummy.tv.feature.account.profileedit.utils.toIsoDate
import su.afk.yummy.tv.feature.account.registration.RegistrationViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileAnalytics
import su.afk.yummy.tv.feature.account.userprofile.UserProfileResolverViewModel
import su.afk.yummy.tv.feature.account.userprofile.UserProfileViewModel
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileCommentsHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileContentHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileFriendshipHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfilePagingFetchHandler
import su.afk.yummy.tv.feature.account.usersearch.UserSearchViewModel
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.faq.IFaqNavigator
import su.afk.yummy.tv.feature.glossary.navigator.GlossaryDestination
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.settings.ISettingsNavigator
import su.afk.yummy.tv.feature.videodownload.IVideoDownloadNavigator

val featureAccountPresentationModule = module {
    factory { AccountAnalytics(tracker = get()) }
    factory {
        AccountViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            accountNavigator = get(),
            videoDownloadNavigator = get(),
            faqNavigator = get(),
            sitePagesNavigator = get(),
            settingsNavigator = get(),
            settingsStore = get(),
            observeAccountSession = get(),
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
        val lifecycleSettings = get<AppLifecycleSettingsStore>()
        AccountChooserViewModel(
            getSavedAccounts = get(),
            getSession = get(),
            observeSession = get(),
            selectAccount = get(),
            removeAccount = get(),
            viewerPickerOnStart = lifecycleSettings.tvViewerPickerOnStart,
            errorHandler = get(),
            retryStorage = get(),
        )
    }
    factory {
        FriendsViewModel.Factory { userId ->
            FriendsViewModel(
                userId = userId,
                errorHandler = get(),
                retryStorage = get(),
                nav = get(),
                accountNavigator = get(),
                messagesNavigator = get(),
                getUserFriends = get(),
                getAccountSession = get(),
            )
        }
    }
    factory { LocalAuthAnalytics(tracker = get()) }
    factory {
        LocalAuthViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            localAuthHandler = get(),
            analytics = get(),
        )
    }
    factory {
        MySubscriptionsViewModel(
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
        NotificationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            detailsNavigator = get(),
            commentsNavigator = get(),
            accountNavigator = get(),
            settingsStore = get(),
            observeAccountSession = get(),
            hubHandler = get(),
            notificationHandler = get(),
            notificationMutationHandler = get(),
            analytics = get(),
        )
    }
    factory {
        PasswordResetViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            handler = get(),
        )
    }
    factory { PasswordResetHandler(requestPasswordReset = get()) }
    factory {
        ProfileEditViewModel(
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
        RegistrationViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            registerUserUseCase = get(),
        )
    }
    factory { UserProfileAnalytics(tracker = get()) }
    factory { (nickname: String) ->
        UserProfileResolverViewModel(
            nickname = nickname,
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            accountNavigator = get(),
            getProfile = get(),
        )
    }
    factory {
        UserProfileViewModel.Factory { userId ->
            UserProfileViewModel(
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
        UserSearchViewModel(
            errorHandler = get(),
            retryStorage = get(),
            nav = get(),
            accountNavigator = get(),
            searchUsers = get(),
        )
    }
    single<IAccountNavigator> { get<AccountNavigator>() }
}
