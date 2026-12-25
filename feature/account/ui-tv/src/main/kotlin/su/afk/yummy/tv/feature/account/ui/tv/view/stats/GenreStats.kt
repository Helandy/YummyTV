package su.afk.yummy.tv.feature.account.ui.tv.view.stats

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserGenreStat
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.account_stats_genres
import su.afk.yummy.tv.feature.account.ui.common.android.utils.label

@Composable
internal fun GenreStats(topGenres: List<UserGenreStat>) {
    StatSection(title = stringResource(Res.string.account_stats_genres)) {
        val max = topGenres.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
        topGenres.forEach { genre ->
            StatBar(label = genre.title, valueLabel = genre.count.toString(), fraction = genre.count.toFloat() / max)
        }
    }
}
