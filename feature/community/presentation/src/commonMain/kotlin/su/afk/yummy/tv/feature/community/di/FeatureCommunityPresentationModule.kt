package su.afk.yummy.tv.feature.community.di

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.navigation.root.RootTab
import su.afk.yummy.tv.feature.account.IAccountNavigator
import su.afk.yummy.tv.feature.bloggers.IBloggerVideosNavigator
import su.afk.yummy.tv.feature.collection.ICollectionNavigator
import su.afk.yummy.tv.feature.community.CommunityViewModel
import su.afk.yummy.tv.feature.community.model.CommunitySection
import su.afk.yummy.tv.feature.community.resources.Res
import su.afk.yummy.tv.feature.community.resources.community_news_load_error
import su.afk.yummy.tv.feature.community.resources.community_videos_load_error
import su.afk.yummy.tv.feature.glossary.IGlossaryNavigator
import su.afk.yummy.tv.feature.messages.IMessagesNavigator
import su.afk.yummy.tv.feature.pages.ISitePagesNavigator
import su.afk.yummy.tv.feature.posts.IPostsNavigator
import su.afk.yummy.tv.feature.reviews.IReviewsNavigator
import su.afk.yummy.tv.feature.schedule.IScheduleNavigator

val featureCommunityPresentationModule = module {
    factory {
        val nav = get<INavigationManager>()
        val postsNavigator = get<IPostsNavigator>()
        val bloggerVideosNavigator = get<IBloggerVideosNavigator>()
        val messagesNavigator = get<IMessagesNavigator>()
        val sitePagesNavigator = get<ISitePagesNavigator>()
        val glossaryNavigator = get<IGlossaryNavigator>()
        val accountNavigator = get<IAccountNavigator>()
        val reviewsNavigator = get<IReviewsNavigator>()
        val collectionNavigator = get<ICollectionNavigator>()
        val scheduleNavigator = get<IScheduleNavigator>()
        CommunityViewModel(
            errorHandler = get(),
            retryStorage = get(),
            openNews = { nav.navigate(postsNavigator.list()) },
            openVideos = { nav.navigate(bloggerVideosNavigator.feed()) },
            openPost = { nav.navigate(postsNavigator.details(it)) },
            openVideo = { nav.navigate(bloggerVideosNavigator.video(it)) },
            openFriends = { nav.navigate(accountNavigator.getUserFriendsDest(it)) },
            openAccount = { nav.switchRoot(RootTab.ACCOUNT) },
            openDestination = { section ->
                nav.navigate(
                    when (section) {
                        CommunitySection.REVIEWS -> reviewsNavigator.feed()
                        CommunitySection.COLLECTIONS -> collectionNavigator.getCollectionsCatalogDest()
                        CommunitySection.SCHEDULE -> scheduleNavigator.getScheduleDest()
                        CommunitySection.CHAT -> messagesNavigator.dialogs()
                        CommunitySection.FRIENDS -> error("Friends are opened by openSection")
                        CommunitySection.USERS -> accountNavigator.getUserSearchDest()
                        CommunitySection.ABOUT -> sitePagesNavigator.pages()
                        CommunitySection.GLOSSARY -> glossaryNavigator.getGlossaryDest()
                    },
                )
            },
            newsError = UiText.ComposeRes(Res.string.community_news_load_error),
            videosError = UiText.ComposeRes(Res.string.community_videos_load_error),
            observeAccountSession = get(),
            getPosts = get(),
            cachedPosts = get(),
            cachedBloggerVideos = get(),
            getBloggerVideos = get(),
        )
    }
}
