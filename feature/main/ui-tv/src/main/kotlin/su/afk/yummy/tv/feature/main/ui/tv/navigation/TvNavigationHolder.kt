package su.afk.yummy.tv.feature.main.ui.tv.navigation

import su.afk.yummy.tv.core.navigation.registrar.NavRegistrar
import su.afk.yummy.tv.feature.account.ITvAccountEntry
import su.afk.yummy.tv.feature.bloggers.ITvBloggerVideosEntry
import su.afk.yummy.tv.feature.collection.ITvCollectionEntry
import su.afk.yummy.tv.feature.comments.ITvCommentsEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.details.ITvDetailsEntry
import su.afk.yummy.tv.feature.home.ITvHomeEntry
import su.afk.yummy.tv.feature.library.ITvLibraryEntry
import su.afk.yummy.tv.feature.player.ITvPlayerEntry
import su.afk.yummy.tv.feature.playersetup.navigator.ITvPlayerSetupEntry
import su.afk.yummy.tv.feature.posts.ITvPostsEntry
import su.afk.yummy.tv.feature.reviews.ITvReviewsEntry
import su.afk.yummy.tv.feature.schedule.ITvScheduleEntry
import su.afk.yummy.tv.feature.catalog.ITvCatalogEntry
import su.afk.yummy.tv.feature.settings.ITvSettingsEntry
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry

/**
 * Явный список экранов TV-графа. Каждая фича отдаёт свою точку входа через `api`-контракт,
 * полноту регистраций проверяет тест графа Koin.
 */

class TvNavigationHolder(
    account: ITvAccountEntry,
    bloggerVideos: ITvBloggerVideosEntry,
    collection: ITvCollectionEntry,
    comments: ITvCommentsEntry,
    details: ITvDetailsEntry,
    home: ITvHomeEntry,
    library: ITvLibraryEntry,
    player: ITvPlayerEntry,
    posts: ITvPostsEntry,
    reviews: ITvReviewsEntry,
    schedule: ITvScheduleEntry,
    catalog: ITvCatalogEntry,
    settings: ITvSettingsEntry,
    playerSetup: ITvPlayerSetupEntry,
    update: IUpdateEntry,
    errorScreen: IErrorScreenEntry,
    imageView: IImageViewEntry,
) {
    val registrars: Set<NavRegistrar> = setOf(
        account,
        bloggerVideos,
        collection,
        comments,
        details,
        home,
        library,
        player,
        posts,
        reviews,
        schedule,
        catalog,
        settings,
        playerSetup,
        update,
        errorScreen,
        imageView,
    )
}
