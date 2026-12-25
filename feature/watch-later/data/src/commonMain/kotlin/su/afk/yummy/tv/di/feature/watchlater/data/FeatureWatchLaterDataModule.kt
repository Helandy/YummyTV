package su.afk.yummy.tv.di.feature.watchlater.data

import kotlinx.coroutines.flow.map
import org.koin.dsl.module
import su.afk.yummy.tv.core.storage.watchlater.WatchLaterStorage
import su.afk.yummy.tv.data.watchlater.mapper.toDomain
import su.afk.yummy.tv.data.watchlater.repository.DefaultWatchLaterRepository
import su.afk.yummy.tv.domain.watchlater.repository.WatchLaterRepository

val featureWatchLaterDataModule = module {
    factory {
        val storage = get<WatchLaterStorage>()
        DefaultWatchLaterRepository(
            observe = { storage.observeAll().map { rows -> rows.map { it.toDomain() } } },
            episodes = { id -> storage.observeByAnimeId(id).map { rows -> rows.map { it.episode } } },
            save = { item ->
                storage.save(
                    animeId = item.animeId,
                    episode = item.episode,
                    animeTitle = item.animeTitle,
                    posterUrl = item.posterUrl,
                    screenshotUrl = item.screenshotUrl,
                    addedAt = item.addedAt,
                )
            },
            delete = storage::delete,
        )
    }
    single<WatchLaterRepository> { get<DefaultWatchLaterRepository>() }
}
