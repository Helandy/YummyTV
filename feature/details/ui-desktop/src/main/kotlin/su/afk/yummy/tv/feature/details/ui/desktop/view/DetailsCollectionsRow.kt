package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCollectionCard
import su.afk.yummy.tv.core.designsystem.desktop.DesktopHorizontalCarousel
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopSectionHeader
import su.afk.yummy.tv.domain.account.model.AnimeCollectionSummary
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_collections_button
import su.afk.yummy.tv.feature.details.resources.details_mobile_universe_show_all

/**
 * TV-лента коллекций с тайтлом (`DetailsCollectionsRow`).
 * Если список коллекций пуст (например, до загрузки или в мок-тесте), выводит аккуратную `DetailsLinkRow`.
 */
@Composable
internal fun DetailsCollectionsRow(
    collections: List<AnimeCollectionSummary>,
    badge: String?,
    onCollectionClick: (Int) -> Unit,
    onShowAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (collections.isEmpty()) {
        DetailsLinkRow(
            label = stringResource(Res.string.details_collections_button),
            icon = DesktopIcons.Collections,
            badge = badge,
            onClick = onShowAllClick,
            modifier = modifier.testTag("title_collections"),
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DesktopSectionHeader(
            title = stringResource(Res.string.details_collections_button),
            action = {
                TextButton(
                    onClick = onShowAllClick,
                    modifier = Modifier.testTag("title_collections"),
                ) {
                    Text(
                        text = stringResource(Res.string.details_mobile_universe_show_all),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
        DesktopHorizontalCarousel(horizontalSpacing = 14.dp) {
            items(collections, key = { "details_col_${it.id}" }) { item ->
                DesktopCollectionCard(
                    title = item.title,
                    posterUrls = item.posterUrls.ifEmpty { listOfNotNull(item.posterUrl) },
                    likesCount = item.likes ?: 0,
                    viewsCount = item.views ?: 0,
                    onClick = { onCollectionClick(item.id) },
                    modifier = Modifier.width(320.dp),
                )
            }
        }
    }
}
