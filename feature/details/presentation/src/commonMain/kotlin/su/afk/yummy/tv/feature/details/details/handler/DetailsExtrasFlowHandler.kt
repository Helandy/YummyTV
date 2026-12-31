package su.afk.yummy.tv.feature.details.details.handler

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.model.settings.DetailsSectionKind
import su.afk.yummy.tv.feature.details.details.DetailsState

/**
 * Управляет ленивой загрузкой и обновлением дополнительных секций деталей:
 * трейлеров, рейтинга, коллекций и кадров серий.
 */
internal class DetailsExtrasFlowHandler(
    private val animeId: Int,
    private val scope: CoroutineScope,
    private val extrasHandler: DetailsExtrasHandler,
    private val currentState: () -> DetailsState.State,
    private val updateState: (DetailsState.State.() -> DetailsState.State) -> Unit,
) {
    private var trailersRequested = false
    private var ratingOverviewRequested = false
    private var collectionsRequested = false

    fun reset() {
        trailersRequested = false
        ratingOverviewRequested = false
        collectionsRequested = false
    }

    fun shouldRefreshTrailers(): Boolean = trailersRequested && DetailsSectionKind.VIDEO in currentState().sections

    fun shouldRefreshRating(): Boolean = ratingOverviewRequested && DetailsSectionKind.RATING in currentState().sections

    fun shouldRefreshCollections(): Boolean =
        collectionsRequested && DetailsSectionKind.COLLECTIONS in currentState().sections

    fun onTrailersSectionVisible() {
        if (trailersRequested) return
        if (DetailsSectionKind.VIDEO !in currentState().sections) return
        trailersRequested = true
        if (currentState().details?.trailersCount == 0) return
        scope.launch { loadTrailers() }
    }

    fun onRatingSectionVisible() {
        if (ratingOverviewRequested) return
        if (DetailsSectionKind.RATING !in currentState().sections) return
        ratingOverviewRequested = true
        scope.launch { loadRatingOverview() }
    }

    fun onCollectionsSectionVisible() {
        if (collectionsRequested) return
        if (DetailsSectionKind.COLLECTIONS !in currentState().sections) return
        collectionsRequested = true
        scope.launch { loadCollections() }
    }

    suspend fun loadEpisodeFrames() {
        val frames = extrasHandler.loadEpisodeFrames(animeId)
        updateState { copy(episodeFrames = frames) }
    }

    suspend fun refreshEpisodeFrames() {
        extrasHandler.refreshEpisodeFrames(animeId)
            .onSuccess { frames -> updateState { copy(episodeFrames = frames) } }
    }

    suspend fun refreshTrailers() {
        extrasHandler.refreshTrailers(animeId, currentState().details?.trailersCount)
            .onSuccess { trailers -> updateState { copy(trailers = trailers.toImmutableList()) } }
    }

    suspend fun refreshRating() {
        extrasHandler.refreshRatingOverview(animeId)
            .onSuccess { overview ->
                updateState { copy(ratingOverview = overview, isRatingOverviewLoaded = true) }
            }
    }

    suspend fun refreshCollections() {
        extrasHandler.refreshCollections(animeId).onSuccess { collections ->
            updateState {
                copy(
                    collectionsBadge = collections.badge,
                    collections = collections.items.toImmutableList(),
                )
            }
        }
    }

    fun refreshRatingOverview() {
        if (!ratingOverviewRequested) return
        scope.launch {
            val overview = extrasHandler.loadRatingOverview(animeId)
            overview?.let { updateState { copy(ratingOverview = it, isRatingOverviewLoaded = true) } }
        }
    }

    private suspend fun loadTrailers() {
        updateState { copy(isTrailersLoading = true) }
        try {
            val trailers = extrasHandler.loadTrailers(animeId, trailersCount = currentState().details?.trailersCount)
            updateState { copy(trailers = trailers.toImmutableList()) }
        } finally {
            updateState { copy(isTrailersLoading = false) }
        }
    }

    private suspend fun loadRatingOverview() {
        updateState { copy(isRatingOverviewLoading = true) }
        try {
            val overview = extrasHandler.loadRatingOverview(animeId)
            updateState { copy(ratingOverview = overview, isRatingOverviewLoaded = true) }
        } finally {
            updateState { copy(isRatingOverviewLoading = false) }
        }
    }

    private suspend fun loadCollections() {
        val collections = extrasHandler.loadCollections(animeId)
        updateState {
            copy(
                collectionsBadge = collections.badge,
                collections = collections.items.toImmutableList(),
            )
        }
    }
}
