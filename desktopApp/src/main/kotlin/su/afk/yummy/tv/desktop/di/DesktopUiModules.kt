package su.afk.yummy.tv.desktop.di

import org.koin.core.module.Module
import su.afk.yummy.tv.feature.account.ui.desktop.di.featureAccountDesktopUiModule
import su.afk.yummy.tv.feature.bloggers.ui.desktop.di.featureBloggersDesktopUiModule
import su.afk.yummy.tv.feature.catalog.ui.desktop.di.featureCatalogDesktopUiModule
import su.afk.yummy.tv.feature.collection.ui.desktop.di.featureCollectionDesktopUiModule
import su.afk.yummy.tv.feature.comments.ui.desktop.di.featureCommentsDesktopUiModule
import su.afk.yummy.tv.feature.community.ui.desktop.di.featureCommunityDesktopUiModule
import su.afk.yummy.tv.feature.details.ui.desktop.di.featureDetailsDesktopUiModule
import su.afk.yummy.tv.feature.faq.ui.desktop.di.featureFaqDesktopUiModule
import su.afk.yummy.tv.feature.glossary.ui.desktop.di.featureGlossaryDesktopUiModule
import su.afk.yummy.tv.feature.home.ui.desktop.di.featureHomeDesktopUiModule
import su.afk.yummy.tv.feature.library.ui.desktop.di.featureLibraryDesktopUiModule
import su.afk.yummy.tv.feature.main.ui.desktop.di.featureMainDesktopUiModule
import su.afk.yummy.tv.feature.messages.ui.desktop.di.featureMessagesDesktopUiModule
import su.afk.yummy.tv.feature.pages.ui.desktop.di.featurePagesDesktopUiModule
import su.afk.yummy.tv.feature.player.ui.desktop.di.featurePlayerDesktopUiModule
import su.afk.yummy.tv.feature.posts.ui.desktop.di.featurePostsDesktopUiModule
import su.afk.yummy.tv.feature.reviews.ui.desktop.di.featureReviewsDesktopUiModule
import su.afk.yummy.tv.feature.schedule.ui.desktop.di.featureScheduleDesktopUiModule
import su.afk.yummy.tv.feature.settings.ui.desktop.di.featureSettingsDesktopUiModule
import su.afk.yummy.tv.feature.update.ui.desktop.di.featureUpdateDesktopUiModule
import su.afk.yummy.tv.feature.videodownload.ui.desktop.di.featureVideoDownloadDesktopUiModule
import su.afk.yummy.tv.feature.watchlater.ui.desktop.di.featureWatchLaterDesktopUiModule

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
