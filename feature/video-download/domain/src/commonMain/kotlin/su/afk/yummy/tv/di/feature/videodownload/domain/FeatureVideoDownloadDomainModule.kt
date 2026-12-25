package su.afk.yummy.tv.di.feature.videodownload.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadExportRepository
import su.afk.yummy.tv.domain.videodownload.repository.VideoDownloadRepository
import su.afk.yummy.tv.domain.videodownload.usecase.CancelOrDeleteVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CancelVideoExportUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.CheckExportedFileExistsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoDownloadErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ClearVideoExportErrorUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.EnqueueVideoExportUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.GetDownloadedEpisodesUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.GetVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoDownloadStatusesUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ObserveVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PauseAllVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PauseVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.PrepareVideoDownloadQualityOptionsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.RestartVideoDownloadUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.ResumeAllVideoDownloadsUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SelectVideoExportDestinationUseCase
import su.afk.yummy.tv.domain.videodownload.usecase.SetVideoDownloadWifiOnlyUseCase

val featureVideoDownloadDomainModule = module {
    factory { CancelOrDeleteVideoDownloadUseCase(repository = get<VideoDownloadRepository>()) }
    factory { CancelVideoExportUseCase(repository = get()) }
    factory { CheckExportedFileExistsUseCase(repository = get()) }
    factory { ClearVideoDownloadErrorUseCase(repository = get<VideoDownloadRepository>()) }
    factory { ClearVideoExportErrorUseCase(repository = get()) }
    factory { EnqueueVideoDownloadUseCase(repository = get<VideoDownloadRepository>()) }
    factory { EnqueueVideoExportUseCase(repository = get()) }
    factory { FindDownloadedEpisodeUseCase(repository = get()) }
    factory { GetDownloadedEpisodesUseCase(repository = get()) }
    factory { GetVideoDownloadUseCase(repository = get()) }
    factory { ObserveVideoDownloadStatusesUseCase(repository = get()) }
    factory { ObserveVideoDownloadsUseCase(repository = get()) }
    factory { ObserveVideoExportDestinationUseCase(repository = get<VideoDownloadExportRepository>()) }
    factory { PauseAllVideoDownloadsUseCase(repository = get()) }
    factory { PauseVideoDownloadUseCase(repository = get()) }
    factory { PrepareVideoDownloadQualityOptionsUseCase() }
    factory { RestartVideoDownloadUseCase(repository = get()) }
    factory { ResumeAllVideoDownloadsUseCase(repository = get()) }
    factory { SelectVideoExportDestinationUseCase(repository = get<VideoDownloadExportRepository>()) }
    factory { SetVideoDownloadWifiOnlyUseCase(repository = get<VideoDownloadRepository>()) }
}
