package su.afk.yummy.tv.ios.di

import org.koin.core.module.Module
import su.afk.yummy.tv.data.update.di.iosUpdateModule
import su.afk.yummy.tv.di.external.s3mirror.externalS3mirrorModule
import su.afk.yummy.tv.di.external.tenrai.externalTenraiModule
import su.afk.yummy.tv.di.feature.account.data.iosAccountDataModule
import su.afk.yummy.tv.di.feature.account.domain.featureAccountDomainModule
import su.afk.yummy.tv.di.feature.bloggers.data.featureBloggersDataModule
import su.afk.yummy.tv.di.feature.bloggers.domain.featureBloggersDomainModule
import su.afk.yummy.tv.di.feature.catalog.data.iosCatalogDataModule
import su.afk.yummy.tv.di.feature.catalog.domain.featureCatalogDomainModule
import su.afk.yummy.tv.di.feature.collection.data.featureCollectionDataModule
import su.afk.yummy.tv.di.feature.collection.domain.featureCollectionDomainModule
import su.afk.yummy.tv.di.feature.comments.data.featureCommentsDataModule
import su.afk.yummy.tv.di.feature.comments.domain.featureCommentsDomainModule
import su.afk.yummy.tv.di.feature.details.data.featureDetailsCommonDataModule
import su.afk.yummy.tv.di.feature.details.data.featureDetailsThumbnailDataModule
import su.afk.yummy.tv.di.feature.details.domain.featureDetailsDomainModule
import su.afk.yummy.tv.di.feature.home.data.iosHomeDataModule
import su.afk.yummy.tv.di.feature.home.domain.featureHomeDomainModule
import su.afk.yummy.tv.di.feature.library.data.iosLibraryDataModule
import su.afk.yummy.tv.di.feature.library.domain.featureLibraryDomainModule
import su.afk.yummy.tv.di.feature.main.data.featureMainDataModule
import su.afk.yummy.tv.di.feature.messages.data.featureMessagesDataModule
import su.afk.yummy.tv.di.feature.messages.domain.featureMessagesDomainModule
import su.afk.yummy.tv.di.feature.pages.data.featurePagesDataModule
import su.afk.yummy.tv.di.feature.pages.domain.featurePagesDomainModule
import su.afk.yummy.tv.di.feature.player.data.featurePlayerDataModule
import su.afk.yummy.tv.di.feature.player.domain.featurePlayerDomainModule
import su.afk.yummy.tv.di.feature.player.extractor.featurePlayerExtractorModule
import su.afk.yummy.tv.di.feature.player.presentation.featurePlayerPresentationModule
import su.afk.yummy.tv.di.feature.playersetup.presentation.featurePlayersetupPresentationModule
import su.afk.yummy.tv.di.source.aksor.data.sourceAksorDataModule
import su.afk.yummy.tv.di.source.alloha.data.sourceAllohaDataModule
import su.afk.yummy.tv.di.source.availability.data.sourceAvailabilityDataModule
import su.afk.yummy.tv.di.source.cvh.data.sourceCvhDataModule
import su.afk.yummy.tv.di.source.kodik.data.sourceKodikDataModule
import su.afk.yummy.tv.di.source.rutube.data.sourceRutubeDataModule
import su.afk.yummy.tv.di.source.sibnet.data.sourceSibnetDataModule
import su.afk.yummy.tv.di.source.vk.data.sourceVkDataModule
import su.afk.yummy.tv.di.source.zedfilm.data.sourceZedfilmDataModule
import su.afk.yummy.tv.di.feature.posts.data.featurePostsDataModule
import su.afk.yummy.tv.di.feature.posts.domain.featurePostsDomainModule
import su.afk.yummy.tv.di.feature.reviews.data.featureReviewsDataModule
import su.afk.yummy.tv.di.feature.reviews.domain.featureReviewsDomainModule
import su.afk.yummy.tv.di.feature.schedule.data.featureScheduleDataModule
import su.afk.yummy.tv.di.feature.schedule.domain.featureScheduleDomainModule
import su.afk.yummy.tv.di.feature.settings.data.iosSettingsDataModule
import su.afk.yummy.tv.di.feature.update.domain.featureUpdateDomainModule
import su.afk.yummy.tv.di.feature.videodownload.data.iosDownloadDataModule
import su.afk.yummy.tv.di.feature.videodownload.domain.featureVideoDownloadDomainModule
import su.afk.yummy.tv.di.feature.watching.domain.featureWatchingDomainModule
import su.afk.yummy.tv.di.feature.watchlater.data.featureWatchLaterDataModule
import su.afk.yummy.tv.di.feature.watchlater.domain.featureWatchLaterDomainModule
import su.afk.yummy.tv.feature.account.di.featureAccountPresentationModule
import su.afk.yummy.tv.feature.bloggers.di.featureBloggersPresentationModule
import su.afk.yummy.tv.feature.catalog.di.featureCatalogPresentationModule
import su.afk.yummy.tv.feature.collection.di.iosCollectionPresentationModule
import su.afk.yummy.tv.feature.comments.di.featureCommentsPresentationModule
import su.afk.yummy.tv.feature.community.di.featureCommunityPresentationModule
import su.afk.yummy.tv.feature.details.di.iosDetailsPresentationModule
import su.afk.yummy.tv.feature.faq.di.featureFaqPresentationModule
import su.afk.yummy.tv.feature.glossary.di.featureGlossaryPresentationModule
import su.afk.yummy.tv.feature.home.di.iosHomePresentationModule
import su.afk.yummy.tv.feature.library.di.iosLibraryPresentationModule
import su.afk.yummy.tv.feature.main.di.featureMainPresentationModule
import su.afk.yummy.tv.feature.messages.di.iosMessagesPresentationModule
import su.afk.yummy.tv.feature.pages.di.featurePagesPresentationModule
import su.afk.yummy.tv.feature.posts.di.featurePostsPresentationModule
import su.afk.yummy.tv.feature.reviews.di.featureReviewsPresentationModule
import su.afk.yummy.tv.feature.schedule.di.iosSchedulePresentationModule
import su.afk.yummy.tv.feature.settings.di.iosSettingsPresentationModule
import su.afk.yummy.tv.feature.videodownload.di.iosVideoDownloadPresentationModule
import su.afk.yummy.tv.feature.watchlater.di.featureWatchLaterPresentationModule

internal fun iosFeatureDataAndDomainModules(): List<Module> = listOf(
    externalS3mirrorModule,
    externalTenraiModule,
    sourceAvailabilityDataModule,
    featurePlayerDomainModule,
    featurePlayerExtractorModule,
    featurePlayerDataModule,
    sourceKodikDataModule,
    sourceAllohaDataModule,
    sourceCvhDataModule,
    sourceSibnetDataModule,
    sourceVkDataModule,
    sourceRutubeDataModule,
    sourceAksorDataModule,
    sourceZedfilmDataModule,
    featureMainDataModule,
    featureWatchingDomainModule,
    featureWatchLaterDataModule,
    featureWatchLaterDomainModule,
    iosSettingsDataModule,
    iosDownloadDataModule,
    featureVideoDownloadDomainModule,
    iosCatalogDataModule(),
    featureCatalogDomainModule,
    iosHomeDataModule(),
    featureHomeDomainModule,
    iosLibraryDataModule,
    featureLibraryDomainModule,
    featureDetailsCommonDataModule,
    featureDetailsThumbnailDataModule,
    featureDetailsDomainModule,
    iosAccountDataModule(),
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
    iosUpdateModule,
    featureUpdateDomainModule,
)

internal fun iosFeaturePresentationModules(): List<Module> = listOf(
    featureMainPresentationModule,
    featureAccountPresentationModule,
    featureBloggersPresentationModule,
    featureCatalogPresentationModule,
    iosCollectionPresentationModule,
    featureCommentsPresentationModule,
    featureCommunityPresentationModule,
    iosDetailsPresentationModule,
    featureFaqPresentationModule,
    featureGlossaryPresentationModule,
    iosHomePresentationModule,
    iosLibraryPresentationModule,
    iosMessagesPresentationModule,
    featurePagesPresentationModule,
    featurePlayerPresentationModule,
    featurePlayersetupPresentationModule,
    featurePostsPresentationModule,
    featureReviewsPresentationModule,
    iosSchedulePresentationModule,
    iosSettingsPresentationModule,
    iosVideoDownloadPresentationModule,
    featureWatchLaterPresentationModule,
)
