package su.afk.yummy.tv.di.feature.main.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.model.mutation.PendingMutationFlusher
import su.afk.yummy.tv.data.main.outbox.PendingMutationFlushRunner

val featureMainDataModule = module {
    single {
        PendingMutationFlushRunner(
            outbox = get(),
            settings = get(),
            saveVideoWatchProgress = get(),
            removeWatchedVideos = get(),
            setAnimeList = get(),
            removeAnimeList = get(),
            setAnimeFavorite = get(),
            setAnimeRating = get(),
            deleteAnimeRating = get(),
            voteReview = get(),
        )
    }
    single<PendingMutationFlusher> { get<PendingMutationFlushRunner>() }
}
