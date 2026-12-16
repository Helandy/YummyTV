package su.afk.yummy.tv.feature.account.userprofile

import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.model.comments.CommentTargetType
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.preferences.settings.AppearanceSettingsStore
import su.afk.yummy.tv.domain.collection.repository.CollectionMutationRepository
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileCommentsHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileContentHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfileFriendshipHandler
import su.afk.yummy.tv.feature.account.userprofile.handler.UserProfilePagingFetchHandler
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.comments.ICommentsNavigator
import su.afk.yummy.tv.feature.details.IDetailsNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator

internal fun createAndroidUserProfileViewModel(
    userId: Int,
    errorHandler: ErrorHandler,
    retryStorage: RetryStorage,
    nav: INavigationManager,
    accountNavigator: IAccountNavigator,
    collectionNavigator: ICollectionNavigator,
    detailsNavigator: IDetailsNavigator,
    messagesNavigator: IMessagesNavigator,
    postsNavigator: IPostsNavigator,
    reviewsNavigator: IReviewsNavigator,
    commentsNavigator: ICommentsNavigator,
    contentHandler: UserProfileContentHandler,
    pagingFetchHandler: UserProfilePagingFetchHandler,
    friendshipHandler: UserProfileFriendshipHandler,
    commentsHandler: UserProfileCommentsHandler,
    appearanceSettingsStore: AppearanceSettingsStore,
    collectionMutationNotifier: CollectionMutationRepository,
    analytics: UserProfileAnalytics,
): UserProfileViewModel = UserProfileViewModel(
    userId = userId,
    errorHandler = errorHandler,
    retryStorage = retryStorage,
    back = { nav.back() },
    openUserProfile = { nav.navigate(accountNavigator.getUserProfileDest(it)) },
    openAccount = { nav.navigate(accountNavigator.getAccountDest()) },
    openCollection = { nav.navigate(collectionNavigator.getCollectionDest(it)) },
    openDetails = { nav.navigate(detailsNavigator.getDetailsDest(it)) },
    openChat = { id, nickname, avatar -> nav.navigate(messagesNavigator.chat(userId = id, nickname = nickname, avatarUrl = avatar)) },
    openPostsDetails = { nav.navigate(postsNavigator.details(it)) },
    openReviewsDetails = { nav.navigate(reviewsNavigator.details(it)) },
    openComments = { nav.navigate(commentsNavigator.getCommentsDest(CommentTargetType.USER, it)) },
    contentHandler = contentHandler,
    pagingFetchHandler = pagingFetchHandler,
    friendshipHandler = friendshipHandler,
    commentsHandler = commentsHandler,
    showTitleYear = appearanceSettingsStore.showLibraryTitleYear,
    collectionMutationNotifier = collectionMutationNotifier,
    analytics = analytics,
)
