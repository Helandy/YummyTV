package su.afk.yummy.tv.di.feature.reviews.data

import org.koin.dsl.module
import su.afk.yummy.tv.core.network.yani.YANI_BASE_URL
import su.afk.yummy.tv.core.network.yani.YaniClientProvider
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.preferences.settings.currentLanguageCode
import su.afk.yummy.tv.core.storage.anime.AnimeStorage
import su.afk.yummy.tv.data.reviews.network.YaniReviewsApi
import su.afk.yummy.tv.data.reviews.repository.DefaultReviewMutationRepository
import su.afk.yummy.tv.data.reviews.repository.YaniReviewsRepository
import su.afk.yummy.tv.domain.reviews.repository.ReviewMutationRepository
import su.afk.yummy.tv.domain.reviews.repository.ReviewsRepository

val featureReviewsDataModule = module {
    factory { YaniReviewsApi(clientProvider = get<YaniClientProvider>()::get, base = YANI_BASE_URL) }
    single { DefaultReviewMutationRepository() }
    factory {
        val storage = get<AnimeStorage>()
        val settings = get<YaniAccountSettingsStore>()
        YaniReviewsRepository(api = get(), cache = get()) { animeId ->
            if (animeId != null) {
                storage.deleteDetails(animeId, settings.currentLanguageCode())
            } else {
                storage.expireAllDetails()
            }
        }
    }
    factory<ReviewsRepository> { get<YaniReviewsRepository>() }
    factory<ReviewMutationRepository> { get<DefaultReviewMutationRepository>() }
}
