package su.afk.yummy.tv.desktop.di

import org.koin.core.module.Module
import su.afk.yummy.tv.data.update.di.desktopUpdateModule
import su.afk.yummy.tv.di.feature.account.data.desktopAccountDataModule
import su.afk.yummy.tv.di.feature.account.domain.featureAccountDomainModule
import su.afk.yummy.tv.di.feature.bloggers.data.featureBloggersDataModule
import su.afk.yummy.tv.di.feature.bloggers.domain.featureBloggersDomainModule
import su.afk.yummy.tv.di.feature.catalog.data.desktopCatalogDataModule
import su.afk.yummy.tv.di.feature.catalog.domain.featureCatalogDomainModule
import su.afk.yummy.tv.di.feature.collection.data.featureCollectionDataModule
import su.afk.yummy.tv.di.feature.collection.domain.featureCollectionDomainModule
import su.afk.yummy.tv.di.feature.comments.data.featureCommentsDataModule
import su.afk.yummy.tv.di.feature.comments.domain.featureCommentsDomainModule
import su.afk.yummy.tv.di.feature.details.data.featureDetailsCommonDataModule
import su.afk.yummy.tv.di.feature.details.data.featureDetailsThumbnailDataModule
import su.afk.yummy.tv.di.feature.details.domain.featureDetailsDomainModule
import su.afk.yummy.tv.di.feature.home.data.desktopHomeDataModule
import su.afk.yummy.tv.di.feature.home.domain.featureHomeDomainModule
import su.afk.yummy.tv.di.feature.library.data.desktopLibraryDataModule
import su.afk.yummy.tv.di.feature.library.domain.featureLibraryDomainModule
import su.afk.yummy.tv.di.feature.main.data.featureMainDataModule
import su.afk.yummy.tv.di.feature.messages.data.featureMessagesDataModule
import su.afk.yummy.tv.di.feature.messages.domain.featureMessagesDomainModule
import su.afk.yummy.tv.di.feature.pages.data.featurePagesDataModule
import su.afk.yummy.tv.di.feature.pages.domain.featurePagesDomainModule
import su.afk.yummy.tv.di.feature.player.data.featurePlayerDataModule
import su.afk.yummy.tv.di.feature.player.desktop.desktopPlaybackModule
import su.afk.yummy.tv.di.feature.player.presentation.featurePlayerPresentationModule
import su.afk.yummy.tv.di.feature.player.domain.featurePlayerDomainModule
import su.afk.yummy.tv.di.feature.player.extractor.featurePlayerExtractorModule
import su.afk.yummy.tv.di.feature.posts.data.featurePostsDataModule
import su.afk.yummy.tv.di.feature.posts.domain.featurePostsDomainModule
import su.afk.yummy.tv.di.feature.reviews.data.featureReviewsDataModule
import su.afk.yummy.tv.di.feature.reviews.domain.featureReviewsDomainModule
import su.afk.yummy.tv.di.feature.schedule.data.featureScheduleDataModule
import su.afk.yummy.tv.di.feature.schedule.domain.featureScheduleDomainModule
import su.afk.yummy.tv.di.feature.settings.data.desktopSettingsDataModule
import su.afk.yummy.tv.di.feature.update.domain.releaseHistoryDomainModule
import su.afk.yummy.tv.di.feature.videodownload.data.desktopDownloadDataModule
import su.afk.yummy.tv.di.feature.videodownload.domain.featureVideoDownloadDomainModule
import su.afk.yummy.tv.di.feature.watching.domain.featureWatchingDomainModule
import su.afk.yummy.tv.di.feature.watchlater.data.featureWatchLaterDataModule
import su.afk.yummy.tv.di.feature.watchlater.domain.featureWatchLaterDomainModule
import su.afk.yummy.tv.feature.account.di.featureAccountPresentationModule
import su.afk.yummy.tv.feature.bloggers.di.desktopBloggersPresentationModule
import su.afk.yummy.tv.feature.catalog.di.featureCatalogPresentationModule
import su.afk.yummy.tv.feature.collection.di.desktopCollectionPresentationModule
import su.afk.yummy.tv.feature.comments.di.commentsPresentationModule
import su.afk.yummy.tv.feature.community.di.featureCommunityPresentationModule
import su.afk.yummy.tv.feature.details.di.desktopDetailsPresentationModule
import su.afk.yummy.tv.feature.details.di.featureDetailsCommonPresentationModule
import su.afk.yummy.tv.feature.faq.di.featureFaqPresentationModule
import su.afk.yummy.tv.feature.glossary.di.featureGlossaryPresentationModule
import su.afk.yummy.tv.feature.home.di.desktopHomePresentationModule
import su.afk.yummy.tv.feature.home.di.featureHomeCommonPresentationModule
import su.afk.yummy.tv.feature.library.di.desktopLibraryPresentationModule
import su.afk.yummy.tv.feature.library.di.featureLibraryCommonPresentationModule
import su.afk.yummy.tv.feature.main.di.desktopWindowModule
import su.afk.yummy.tv.feature.messages.di.desktopMessagesPresentationModule
import su.afk.yummy.tv.feature.pages.di.featurePagesPresentationModule
import su.afk.yummy.tv.feature.posts.di.desktopPostsPresentationModule
import su.afk.yummy.tv.feature.reviews.di.desktopReviewDetailsPresentationModule
import su.afk.yummy.tv.feature.reviews.di.featureReviewsCommonPresentationModule
import su.afk.yummy.tv.feature.schedule.di.featureScheduleCommonPresentationModule
import su.afk.yummy.tv.feature.schedule.di.scheduleTimelineModule
import su.afk.yummy.tv.feature.settings.di.clientSettingsPresentationModule
import su.afk.yummy.tv.feature.settings.di.desktopPreferencesPresentationModule
import su.afk.yummy.tv.feature.videodownload.di.desktopDownloadPresentationModule
import su.afk.yummy.tv.feature.watchlater.di.featureWatchLaterPresentationModule

internal fun desktopFeatureDataAndDomainModules(config: DesktopAppConfig): List<Module> = listOf(
    featurePlayerDataModule,
    featurePlayerDomainModule,
    featurePlayerExtractorModule,
    featureMainDataModule,
    featureWatchingDomainModule,
    featureWatchLaterDataModule,
    featureWatchLaterDomainModule,
    desktopSettingsDataModule(config.env),
    desktopDownloadDataModule(config.downloadDirectory),
    featureVideoDownloadDomainModule,
    desktopCatalogDataModule(config.searchHistoryPath),
    featureCatalogDomainModule,
    desktopHomeDataModule(),
    featureHomeDomainModule,
    desktopLibraryDataModule,
    featureLibraryDomainModule,
    featureDetailsCommonDataModule,
    featureDetailsThumbnailDataModule,
    featureDetailsDomainModule,
    desktopAccountDataModule(),
    featureAccountDomainModule,
    featureScheduleDataModule,
    featureScheduleDomainModule,
    featureCommentsDataModule,
    featureCommentsDomainModule,
    featureCollectionDataModule,
    featureCollectionDomainModule,
    featureReviewsDataModule,
    featureReviewsDomainModule,
    featurePostsDataModule,
    featurePostsDomainModule,
    featureBloggersDataModule,
    featureBloggersDomainModule,
    featureMessagesDataModule,
    featureMessagesDomainModule,
    featurePagesDataModule,
    featurePagesDomainModule,
    desktopUpdateModule,
    releaseHistoryDomainModule,
)

internal fun desktopFeaturePresentationModules(): List<Module> = listOf(
    featureWatchLaterPresentationModule,
    desktopWindowModule(),
    desktopDownloadPresentationModule(),
    clientSettingsPresentationModule(),
    desktopPreferencesPresentationModule(),
    desktopPlaybackModule(),
    featurePlayerPresentationModule,
    desktopMessagesPresentationModule(),
    featureCatalogPresentationModule,
    featureHomeCommonPresentationModule,
    desktopHomePresentationModule,
    featureLibraryCommonPresentationModule,
    desktopLibraryPresentationModule,
    featureDetailsCommonPresentationModule,
    desktopDetailsPresentationModule,
    desktopCollectionPresentationModule,
    featureAccountPresentationModule,
    featureFaqPresentationModule,
    featureGlossaryPresentationModule,
    featurePagesPresentationModule,
    featureScheduleCommonPresentationModule,
    scheduleTimelineModule,
    commentsPresentationModule(replaceDialog = true),
    featureReviewsCommonPresentationModule,
    desktopReviewDetailsPresentationModule,
    desktopPostsPresentationModule,
    featureCommunityPresentationModule,
    desktopBloggersPresentationModule,
)
