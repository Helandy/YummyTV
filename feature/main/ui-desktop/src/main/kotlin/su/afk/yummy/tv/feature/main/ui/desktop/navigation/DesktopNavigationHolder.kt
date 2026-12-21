package su.afk.yummy.tv.feature.main.ui.desktop.navigation

import su.afk.yummy.tv.core.navigation.registrar.NavRegistrar
import su.afk.yummy.tv.feature.account.IDesktopAccountEntry
import su.afk.yummy.tv.feature.bloggers.IDesktopBloggerVideosEntry
import su.afk.yummy.tv.feature.catalog.IDesktopCatalogEntry
import su.afk.yummy.tv.feature.collection.IDesktopCollectionEntry
import su.afk.yummy.tv.feature.comments.IDesktopCommentsEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.community.IDesktopCommunityEntry
import su.afk.yummy.tv.feature.details.IDesktopDetailsEntry
import su.afk.yummy.tv.feature.faq.IDesktopFaqEntry
import su.afk.yummy.tv.feature.glossary.IDesktopGlossaryEntry
import su.afk.yummy.tv.feature.home.IDesktopHomeEntry
import su.afk.yummy.tv.feature.library.IDesktopLibraryEntry
import su.afk.yummy.tv.feature.messages.IDesktopMessagesEntry
import su.afk.yummy.tv.feature.pages.IDesktopSitePagesEntry
import su.afk.yummy.tv.feature.player.IDesktopPlayerEntry
import su.afk.yummy.tv.feature.posts.IDesktopPostsEntry
import su.afk.yummy.tv.feature.reviews.IDesktopReviewsEntry
import su.afk.yummy.tv.feature.schedule.IDesktopScheduleEntry
import su.afk.yummy.tv.feature.settings.IDesktopSettingsEntry
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.videodownload.IDesktopVideoDownloadEntry
import su.afk.yummy.tv.feature.watchlater.IDesktopWatchLaterEntry

/**
 * Явный список точек входа экранов графа Desktop. Каждая фича регистрирует свои маршруты через
 * контракт `IDesktop*Entry` из `api`, полноту графа проверяет `DesktopModulesTest`.
 */
class DesktopNavigationHolder(
    account: IDesktopAccountEntry,
    bloggerVideos: IDesktopBloggerVideosEntry,
    catalog: IDesktopCatalogEntry,
    collection: IDesktopCollectionEntry,
    comments: IDesktopCommentsEntry,
    community: IDesktopCommunityEntry,
    details: IDesktopDetailsEntry,
    faq: IDesktopFaqEntry,
    glossary: IDesktopGlossaryEntry,
    home: IDesktopHomeEntry,
    library: IDesktopLibraryEntry,
    messages: IDesktopMessagesEntry,
    sitePages: IDesktopSitePagesEntry,
    player: IDesktopPlayerEntry,
    posts: IDesktopPostsEntry,
    reviews: IDesktopReviewsEntry,
    schedule: IDesktopScheduleEntry,
    settings: IDesktopSettingsEntry,
    update: IUpdateEntry,
    videoDownload: IDesktopVideoDownloadEntry,
    watchLater: IDesktopWatchLaterEntry,
    errorScreen: IErrorScreenEntry,
    imageView: IImageViewEntry,
) {
    val registrars: Set<NavRegistrar> = setOf(
        account,
        bloggerVideos,
        catalog,
        collection,
        comments,
        community,
        details,
        faq,
        glossary,
        home,
        library,
        messages,
        sitePages,
        player,
        posts,
        reviews,
        schedule,
        settings,
        update,
        videoDownload,
        watchLater,
        errorScreen,
        imageView,
    )
}
