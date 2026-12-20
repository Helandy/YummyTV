package su.afk.yummy.tv.desktop.di

import org.koin.core.module.Module
import su.afk.yummy.tv.feature.account.desktop.di.featureAccountDesktopUiModule
import su.afk.yummy.tv.feature.bloggers.desktop.di.featureBloggersDesktopUiModule
import su.afk.yummy.tv.feature.catalog.desktop.di.featureCatalogDesktopUiModule
import su.afk.yummy.tv.feature.collection.desktop.di.featureCollectionDesktopUiModule
import su.afk.yummy.tv.feature.comments.desktop.di.featureCommentsDesktopUiModule
import su.afk.yummy.tv.feature.community.desktop.di.featureCommunityDesktopUiModule
import su.afk.yummy.tv.feature.details.desktop.di.featureDetailsDesktopUiModule
import su.afk.yummy.tv.feature.faq.desktop.di.featureFaqDesktopUiModule
import su.afk.yummy.tv.feature.glossary.desktop.di.featureGlossaryDesktopUiModule
import su.afk.yummy.tv.feature.home.desktop.di.featureHomeDesktopUiModule
import su.afk.yummy.tv.feature.library.desktop.di.featureLibraryDesktopUiModule
import su.afk.yummy.tv.feature.main.desktop.di.featureMainDesktopUiModule
import su.afk.yummy.tv.feature.messages.desktop.di.featureMessagesDesktopUiModule
import su.afk.yummy.tv.feature.pages.desktop.di.featurePagesDesktopUiModule
import su.afk.yummy.tv.feature.player.desktop.di.featurePlayerDesktopUiModule
import su.afk.yummy.tv.feature.posts.desktop.di.featurePostsDesktopUiModule
import su.afk.yummy.tv.feature.reviews.desktop.di.featureReviewsDesktopUiModule
import su.afk.yummy.tv.feature.schedule.desktop.di.featureScheduleDesktopUiModule
import su.afk.yummy.tv.feature.settings.desktop.di.featureSettingsDesktopUiModule
import su.afk.yummy.tv.feature.update.desktop.di.featureUpdateDesktopUiModule
import su.afk.yummy.tv.feature.videodownload.desktop.di.featureVideoDownloadDesktopUiModule
import su.afk.yummy.tv.feature.watchlater.desktop.di.featureWatchLaterDesktopUiModule

internal fun desktopFeatureUiModules(): List<Module> = listOf(
    featureMainDesktopUiModule,
    featureAccountDesktopUiModule,
    featureBloggersDesktopUiModule,
    featureCatalogDesktopUiModule,
    featureCollectionDesktopUiModule,
    featureCommentsDesktopUiModule,
    featureCommunityDesktopUiModule,
    featureDetailsDesktopUiModule,
    featureFaqDesktopUiModule,
    featureGlossaryDesktopUiModule,
    featureHomeDesktopUiModule,
    featureLibraryDesktopUiModule,
    featureMessagesDesktopUiModule,
    featurePagesDesktopUiModule,
    featurePlayerDesktopUiModule,
    featurePostsDesktopUiModule,
    featureReviewsDesktopUiModule,
    featureScheduleDesktopUiModule,
    featureSettingsDesktopUiModule,
    featureUpdateDesktopUiModule,
    featureVideoDownloadDesktopUiModule,
    featureWatchLaterDesktopUiModule,
)
