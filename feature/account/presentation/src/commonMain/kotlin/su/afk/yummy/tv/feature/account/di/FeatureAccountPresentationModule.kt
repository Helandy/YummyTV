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
        val nav = get<INavigationManager>()
        val videoDownloadNavigator = get<IVideoDownloadNavigator>()
        val accountNavigator = get<IAccountNavigator>()
        val faqNavigator = get<IFaqNavigator>()
        val sitePagesNavigator = get<ISitePagesNavigator>()
        val settingsNavigator = get<ISettingsNavigator>()
        AccountViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            openNotifications = { nav.navigate(AccountNotificationsDestination) },
            settingsStore = get(),
            observeAccountSession = get(),
            openVideoDownload = { nav.navigate(videoDownloadNavigator.getVideoDownloadDest()) },
            openProfileEdit = { nav.navigate(accountNavigator.getProfileEditDest()) },
            openPasswordReset = { nav.navigate(accountNavigator.getPasswordResetDest()) },
            openRegistration = { nav.navigate(accountNavigator.getRegistrationDest()) },
            openGlossary = { nav.navigate(GlossaryDestination) },
            openSubscriptions = { nav.navigate(accountNavigator.getMySubscriptionsDest()) },
            openSearch = { nav.navigate(accountNavigator.getUserSearchDest()) },
            openLocalAuth = { nav.navigate(accountNavigator.getLocalAuthDest()) },
            openFaq = { nav.navigate(faqNavigator.getFaqDest()) },
            openSitepagesPages = { nav.navigate(sitePagesNavigator.pages()) },
            openSettings = { nav.navigate(settingsNavigator.getSettingsDest()) },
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
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val messagesNavigator = get<IMessagesNavigator>()
        FriendsViewModel.Factory { userId ->
            FriendsViewModel(
                userId = userId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openUserSearch = { nav.navigate(accountNavigator.getUserSearchDest()) },
                openUserProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                getUserFriends = get(),
                getAccountSession = get(),
                openMessagesDialogs = { nav.navigate(messagesNavigator.dialogs()) },
            )
        }
    }
    factory { LocalAuthAnalytics(tracker = get()) }
    factory {
        val nav = get<INavigationManager>()
        LocalAuthViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            localAuthHandler = get(),
            analytics = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        MySubscriptionsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            getAccountSession = get(),
            getVideoSubscriptions = get(),
        )
    }
    factory { AccountNavigator() }
    factory {
        val nav = get<INavigationManager>()
        val detailsNavigator = get<IDetailsNavigator>()
        val commentsNavigator = get<ICommentsNavigator>()
        val accountNavigator = get<IAccountNavigator>()
        NotificationsViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            settingsStore = get(),
            observeAccountSession = get(),
            openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
            postComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.POST, it, showDetailsAction = true)) },
            animeComments = { nav.navigate(commentsNavigator.getAnimeCommentsDest(it, showDetailsAction = true)) },
            openMySubscriptions = { nav.navigate(accountNavigator.getMySubscriptionsDest()) },
            hubHandler = get(),
            notificationHandler = get(),
            notificationMutationHandler = get(),
            analytics = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        PasswordResetViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            handler = get(),
        )
    }
    factory { PasswordResetHandler(requestPasswordReset = get()) }
    factory {
        val nav = get<INavigationManager>()
        ProfileEditViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            formatDate = { it.toIsoDate() },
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
        val nav = get<INavigationManager>()
        RegistrationViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            registerUserUseCase = get(),
        )
    }
    factory { UserProfileAnalytics(tracker = get()) }
    factory { (nickname: String) ->
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        UserProfileResolverViewModel(
            nickname = nickname,
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            openUserProfile = { nav.replace(accountNavigator.getUserProfileDest(it)) },
            getProfile = get(),
        )
    }
    factory {
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        val collectionNavigator = get<ICollectionNavigator>()
        val detailsNavigator = get<IDetailsNavigator>()
        val messagesNavigator = get<IMessagesNavigator>()
        val postsNavigator = get<IPostsNavigator>()
        val reviewsNavigator = get<IReviewsNavigator>()
        val commentsNavigator = get<ICommentsNavigator>()
        val appearanceSettingsStore = get<AppearanceSettingsStore>()
        UserProfileViewModel.Factory { userId ->
            UserProfileViewModel(
                userId = userId,
                errorHandler = get(),
                retryStorage = get(),
                back = { nav.back() },
                openFriends = { nav.navigate(accountNavigator.getUserFriendsDest(it)) },
                openUserProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
                openAccount = { nav.navigate(accountNavigator.getAccountDest()) },
                openCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
                openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
                openChat = { id, nickname, avatar -> nav.navigate(messagesNavigator.chat(userId = id, nickname = nickname, avatarUrl = avatar)) },
                openPostsDetails = { nav.navigate(postsNavigator.details(it)) },
                openReviewsDetails = { nav.navigate(reviewsNavigator.details(it)) },
                openComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.USER, it)) },
                contentHandler = get(),
                pagingFetchHandler = get(),
                friendshipHandler = get(),
                commentsHandler = get(),
                showTitleYear = appearanceSettingsStore.showLibraryTitleYear,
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
        val nav = get<INavigationManager>()
        val accountNavigator = get<IAccountNavigator>()
        UserSearchViewModel(
            errorHandler = get(),
            retryStorage = get(),
            back = { nav.back() },
            openUserProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
            openUserProfileByNickname = { nav.navigate(accountNavigator.getUserProfileByNicknameDest(it)) },
            searchUsers = get(),
        )
    }
    single<IAccountNavigator> { get<AccountNavigator>() }
}
