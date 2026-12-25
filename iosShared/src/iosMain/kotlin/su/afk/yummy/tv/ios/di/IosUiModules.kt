package su.afk.yummy.tv.ios.di

import org.koin.core.module.Module
import su.afk.yummy.tv.feature.account.ui.mobile.di.featureAccountUiMobileModule
import su.afk.yummy.tv.feature.bloggers.ui.mobile.di.featureBloggersUiMobileModule
import su.afk.yummy.tv.feature.catalog.ui.mobile.di.featureCatalogUiMobileModule
import su.afk.yummy.tv.feature.collection.ui.mobile.di.featureCollectionUiMobileModule
import su.afk.yummy.tv.feature.comments.ui.mobile.di.featureCommentsUiMobileModule
import su.afk.yummy.tv.feature.community.ui.mobile.di.featureCommunityUiMobileModule
import su.afk.yummy.tv.feature.details.ui.mobile.di.featureDetailsUiMobileModule
import su.afk.yummy.tv.feature.faq.ui.mobile.di.featureFaqUiMobileModule
import su.afk.yummy.tv.feature.glossary.ui.mobile.di.featureGlossaryUiMobileModule
import su.afk.yummy.tv.feature.home.ui.mobile.di.featureHomeUiMobileModule
import su.afk.yummy.tv.feature.library.ui.mobile.di.featureLibraryUiMobileModule
import su.afk.yummy.tv.feature.main.ui.mobile.di.featureMainUiMobileModule
import su.afk.yummy.tv.feature.messages.ui.mobile.di.featureMessagesUiMobileModule
import su.afk.yummy.tv.feature.pages.ui.mobile.di.featurePagesUiMobileModule
import su.afk.yummy.tv.feature.player.ui.mobile.di.featurePlayerUiMobileModule
import su.afk.yummy.tv.feature.playersetup.ui.mobile.di.featurePlayersetupUiMobileModule
import su.afk.yummy.tv.feature.posts.ui.mobile.di.featurePostsUiMobileModule
import su.afk.yummy.tv.feature.reviews.ui.mobile.di.featureReviewsUiMobileModule
import su.afk.yummy.tv.feature.schedule.ui.mobile.di.featureScheduleUiMobileModule
import su.afk.yummy.tv.feature.settings.ui.mobile.di.featureSettingsUiMobileModule
import su.afk.yummy.tv.feature.videodownload.ui.mobile.di.featureVideoDownloadUiMobileModule
import su.afk.yummy.tv.feature.watchlater.ui.mobile.di.featureWatchLaterUiMobileModule

internal fun iosFeatureUiModules(): List<Module> = listOf(
    featureMainUiMobileModule,
    featureAccountUiMobileModule,
    featureBloggersUiMobileModule,
    featureCatalogUiMobileModule,
    featureCollectionUiMobileModule,
    featureCommentsUiMobileModule,
    featureCommunityUiMobileModule,
    featureDetailsUiMobileModule,
    featureFaqUiMobileModule,
    featureGlossaryUiMobileModule,
    featureHomeUiMobileModule,
    featureLibraryUiMobileModule,
    featureMessagesUiMobileModule,
    featurePagesUiMobileModule,
    featurePlayerUiMobileModule,
    featurePlayersetupUiMobileModule,
    featurePostsUiMobileModule,
    featureReviewsUiMobileModule,
    featureScheduleUiMobileModule,
    featureSettingsUiMobileModule,
    featureVideoDownloadUiMobileModule,
    featureWatchLaterUiMobileModule,
)
