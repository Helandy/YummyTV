package su.afk.yummy.tv.di.feature.update.data

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import org.koin.core.qualifier.named
import org.koin.dsl.module
import su.afk.yummy.tv.data.update.apk.AndroidApkFiles
import su.afk.yummy.tv.data.update.apk.ApkInstallerImpl
import su.afk.yummy.tv.data.update.apk.ApkTransferRepository
import su.afk.yummy.tv.data.update.apk.PrefetchedApk
import su.afk.yummy.tv.data.update.network.GitHubReleaseParser
import su.afk.yummy.tv.data.update.network.GitHubReleaseSource
import su.afk.yummy.tv.data.update.notification.UpdateDownloadNotificationService
import su.afk.yummy.tv.data.update.repository.GitHubUpdateRepository
import su.afk.yummy.tv.data.update.repository.ServiceUpdateDownloadRepository
import su.afk.yummy.tv.data.update.repository.WorkUpdatePrefetchRepository
import su.afk.yummy.tv.data.update.repository.createUpdateDownloadRepository
import su.afk.yummy.tv.data.update.repository.createUpdatePrefetchRepository
import su.afk.yummy.tv.data.update.service.UpdateDownloadRunner
import su.afk.yummy.tv.data.update.service.UpdateDownloadStateHolder
import su.afk.yummy.tv.data.update.service.UpdateNetwork
import su.afk.yummy.tv.data.update.service.UpdatePrefetchWorker
import su.afk.yummy.tv.domain.update.repository.ApkDownloadRepository
import su.afk.yummy.tv.domain.update.repository.ApkInstallRepository
import su.afk.yummy.tv.domain.update.repository.UpdateDownloadRepository
import su.afk.yummy.tv.domain.update.repository.UpdatePrefetchRepository
import su.afk.yummy.tv.domain.update.repository.UpdateRepository

val featureUpdateDataModule = module {
    single {
        AndroidApkFiles(get()).repository(
            httpClient = get(named("UnauthenticatedJsonClient")),
            installer = get(),
        )
    }
    factory { ApkInstallerImpl(context = get(), analyticsTracker = get()) }
    single { PrefetchedApk(context = get(), analyticsTracker = get()) }
    factory { GitHubReleaseParser() }
    single {
        GitHubReleaseSource(
            client = get(named("UnauthenticatedJsonClient")),
            parser = get<GitHubReleaseParser>(),
            json = get(),
        )
    }
    factory { UpdateDownloadNotificationService(context = get()) }
    factory { GitHubUpdateRepository(source = get(), featureToggleProvider = get()) }
    factory { createUpdateDownloadRepository(context = get(), stateHolder = get(), runner = get()) }
    factory { createUpdatePrefetchRepository(context = get(), cache = get(), state = get(), network = get()) }
    single {
        UpdateDownloadRunner(
            context = get(),
            apkDownloadRepository = get(),
            cache = get(),
            stateHolder = get(),
            featureToggleProvider = get(),
        )
    }
    single { UpdateDownloadStateHolder() }
    factory { UpdateNetwork(context = get()) }
    factory<ListenableWorker>(
        named(UpdatePrefetchWorker::class.java.name),
    ) { (context: Context, params: WorkerParameters) ->
        UpdatePrefetchWorker(
            context = context,
            params = params,
            runner = get(),
            network = get(),
            cache = get(),
            current = get(named("appVersionName")),
        )
    }
    single<UpdatePrefetchRepository> { get<WorkUpdatePrefetchRepository>() }
    single<UpdateRepository> { get<GitHubUpdateRepository>() }
    single<UpdateDownloadRepository> { get<ServiceUpdateDownloadRepository>() }
    single<ApkDownloadRepository> { get<ApkTransferRepository>() }
    single<ApkInstallRepository> { get<ApkTransferRepository>() }
}
