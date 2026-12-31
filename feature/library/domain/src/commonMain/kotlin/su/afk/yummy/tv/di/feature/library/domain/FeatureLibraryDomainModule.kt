package su.afk.yummy.tv.di.feature.library.domain

import org.koin.dsl.module
import su.afk.yummy.tv.domain.library.usecase.ExportAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.GetGuestLibrarySummaryUseCase
import su.afk.yummy.tv.domain.library.usecase.GetWatchHistoryPageUseCase
import su.afk.yummy.tv.domain.library.usecase.HydrateLocalLibraryUseCase
import su.afk.yummy.tv.domain.library.usecase.ImportAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.LoadRemoteLibrarySnapshotUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveAnimeLibraryStateUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryAnimeIdsUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryItemsUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryListStatusesUseCase
import su.afk.yummy.tv.domain.library.usecase.ObserveLibraryUserRatingsUseCase
import su.afk.yummy.tv.domain.library.usecase.ParseExternalAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.PushLocalLibraryChangesUseCase
import su.afk.yummy.tv.domain.library.usecase.RefreshLibraryMetadataUseCase
import su.afk.yummy.tv.domain.library.usecase.RemoveLibraryItemUseCase
import su.afk.yummy.tv.domain.library.usecase.SaveExportedAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.SetLibraryFavoriteUseCase
import su.afk.yummy.tv.domain.library.usecase.SetLibraryUserRatingUseCase
import su.afk.yummy.tv.domain.library.usecase.ShareExportedAnimeListUseCase
import su.afk.yummy.tv.domain.library.usecase.SyncRemoteLibraryUseCase
import su.afk.yummy.tv.domain.library.usecase.TransferGuestLibraryToAccountUseCase
import su.afk.yummy.tv.domain.library.usecase.UpsertLibraryItemUseCase

val featureLibraryDomainModule = module {
    factory { ExportAnimeListUseCase(repository = get(), clock = get()) }
    factory {
        GetGuestLibrarySummaryUseCase(
            libraryRepository = get(),
            guestDataTransferRepository = get(),
        )
    }
    factory { GetWatchHistoryPageUseCase(repository = get()) }
    factory { HydrateLocalLibraryUseCase(libraryRepository = get(), clock = get()) }
    factory {
        ImportAnimeListUseCase(
            transferRepository = get(),
            libraryRepository = get(),
            userListsRepository = get(),
            animeExtrasRepository = get(),
            clock = get(),
        )
    }
    factory { LoadRemoteLibrarySnapshotUseCase(getAllUserAnimeLists = get()) }
    factory { ObserveAnimeLibraryStateUseCase(repository = get()) }
    factory { ObserveLibraryAnimeIdsUseCase(repository = get()) }
    factory { ObserveLibraryItemsUseCase(repository = get()) }
    factory { ObserveLibraryListStatusesUseCase(repository = get()) }
    factory { ObserveLibraryUserRatingsUseCase(repository = get()) }
    factory { ParseExternalAnimeListUseCase(repository = get()) }
    factory {
        PushLocalLibraryChangesUseCase(
            libraryRepository = get(),
            setAnimeList = get(),
            setAnimeFavorite = get(),
        )
    }
    factory { RefreshLibraryMetadataUseCase(repository = get()) }
    factory { RemoveLibraryItemUseCase(repository = get()) }
    factory { SaveExportedAnimeListUseCase(repository = get()) }
    factory { SetLibraryFavoriteUseCase(repository = get()) }
    factory { SetLibraryUserRatingUseCase(repository = get()) }
    factory { ShareExportedAnimeListUseCase(repository = get()) }
    factory {
        SyncRemoteLibraryUseCase(
            libraryRepository = get(),
            hasCachedUserLists = get(),
            loadRemoteSnapshot = get(),
            pushLocalChanges = get(),
            hydrateLocalLibrary = get(),
            clock = get(),
            pendingMutationFlusher = get(),
        )
    }
    factory {
        TransferGuestLibraryToAccountUseCase(
            libraryRepository = get(),
            guestDataTransferRepository = get(),
            loadRemoteSnapshot = get(),
            userListsRepository = get(),
            animeExtrasRepository = get(),
            syncRemoteLibrary = get(),
        )
    }
    factory { UpsertLibraryItemUseCase(repository = get(), clock = get()) }
}
