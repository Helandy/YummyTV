package su.afk.yummy.tv.source.movy.data.source

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.preferences.settings.SettingsStore
import su.afk.yummy.tv.domain.anime.repository.ExtraVideoRepository
import su.afk.yummy.tv.source.availability.domain.model.AvailabilityLookup
import su.afk.yummy.tv.source.availability.domain.usecase.FindSourceAvailabilityUseCase
import su.afk.yummy.tv.source.movy.data.R
import su.afk.yummy.tv.source.movy.data.mapper.movyVideos
import javax.inject.Inject

internal class MovyExtraVideoRepository @Inject constructor(
    private val findAvailability: FindSourceAvailabilityUseCase,
    private val settings: SettingsStore,
    @ApplicationContext private val context: Context,
) : ExtraVideoRepository {
    override val sourceId = "movy"

    override suspend fun cacheKeySuffix() = ":${settings.movyEnabled.first()}"

    override suspend fun videos(details: AnimeDetails): List<AnimeVideo> {
        if (!settings.movyEnabled.first()) return emptyList()
        val lookup = with(details) { AvailabilityLookup(malId, title, otherTitles, year, type, episodes?.count) }
        val source = findAvailability(sourceId, lookup) ?: return emptyList()
        return source.movyVideos(context.getString(R.string.movy_sub), context.getString(R.string.movy_dub))
    }
}
