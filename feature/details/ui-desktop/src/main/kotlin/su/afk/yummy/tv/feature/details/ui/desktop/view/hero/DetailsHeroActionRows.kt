package su.afk.yummy.tv.feature.details.ui.desktop.view.hero

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCircleIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.core.designsystem.desktop.library_add
import su.afk.yummy.tv.core.designsystem.desktop.library_favorite
import su.afk.yummy.tv.core.designsystem.desktop.library_remove
import su.afk.yummy.tv.core.designsystem.desktop.library_unfavorite
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.details_full_details
import su.afk.yummy.tv.feature.details.ui.desktop.utils.labelRes
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroActionRows(
    hasDetails: Boolean,
    state: DetailsState.State,
    watchButtonText: String,
    listMenuExpanded: Boolean,
    onListMenuExpandedChange: (Boolean) -> Unit,
    onEvent: (DetailsState.Event) -> Unit,
) {
    // Главный ряд pill-кнопок (как в TV: [▶ Продолжить · Серия X] [Статус] [♥])
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasDetails) {
            DesktopPrimaryPill(
                text = watchButtonText,
                icon = DesktopIcons.PlayFilled,
                onClick = { onEvent(DetailsState.Event.WatchSelected) },
                height = 46.dp,
                modifier = Modifier.testTag("detailsHeroWatch"),
            )
        }

        if (state.isSignedIn) {
            val statusTint = when (state.libraryList) {
                UserAnimeList.COMPLETED -> YummySemanticColors.StatusCompleted
                UserAnimeList.WATCHING -> YummySemanticColors.StatusWatching
                UserAnimeList.PLANNED -> YummySemanticColors.StatusPlanned
                UserAnimeList.POSTPONED -> YummySemanticColors.StatusPostponed
                UserAnimeList.DROPPED -> YummySemanticColors.StatusDropped
                null -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val hasStatus = state.libraryList != null
            Box {
                DesktopTonalPill(
                    text = stringResource(state.libraryList?.labelRes() ?: Res.string.library_add),
                    icon = DesktopIcons.Flag,
                    onClick = { onListMenuExpandedChange(true) },
                    height = 46.dp,
                    containerColor = if (hasStatus) {
                        statusTint.copy(alpha = 0.24f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)
                    },
                    contentColor = if (hasStatus) statusTint else MaterialTheme.colorScheme.onSurface,
                    borderColor = if (hasStatus) {
                        statusTint.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.testTag("libraryList"),
                )
                DropdownMenu(
                    expanded = listMenuExpanded,
                    onDismissRequest = { onListMenuExpandedChange(false) },
                ) {
                    UserAnimeList.entries.forEach { list ->
                        DropdownMenuItem(
                            text = { Text(stringResource(list.labelRes())) },
                            onClick = {
                                onListMenuExpandedChange(false)
                                onEvent(DetailsState.Event.LibraryListSelected(list))
                            },
                            modifier = Modifier.testTag("librarySet_${list.id}"),
                        )
                    }
                    if (state.isInLibrary) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(Res.string.library_remove),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                onListMenuExpandedChange(false)
                                onEvent(DetailsState.Event.LibraryToggled)
                            },
                            modifier = Modifier.testTag("libraryRemove"),
                        )
                    }
                }
            }

            DesktopCircleIconButton(
                icon = if (state.isFavorite) DesktopIcons.HeartFilled else DesktopIcons.Heart,
                contentDescription = stringResource(
                    if (state.isFavorite) Res.string.library_unfavorite else Res.string.library_favorite,
                ),
                active = state.isFavorite,
                activeTint = YummySemanticColors.StatusFavorite,
                onClick = { onEvent(DetailsState.Event.FavoriteToggled) },
                size = 46.dp,
                modifier = Modifier.testTag("libraryFavorite"),
            )
        }
    }

    // Второй ряд pill-кнопок (как в TV: [Серии] [Подписки] [Подробнее])
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasDetails) {
            DesktopTonalPill(
                text = stringResource(Res.string.desktop_episodes),
                icon = DesktopIcons.Episodes,
                onClick = { onEvent(DetailsState.Event.EpisodesSelected) },
                height = 38.dp,
                modifier = Modifier.testTag("title_episodes"),
            )
        }
        if (state.isSignedIn) {
            DesktopTonalPill(
                text = stringResource(Res.string.desktop_subscriptions_title),
                icon = DesktopIcons.Bell,
                onClick = { onEvent(DetailsState.Event.SubscriptionsRouteSelected) },
                height = 38.dp,
                modifier = Modifier.testTag("title_subscriptions"),
            )
        }
        if (hasDetails) {
            DesktopTonalPill(
                text = stringResource(DetailsRes.string.details_full_details),
                icon = DesktopIcons.Info,
                onClick = { onEvent(DetailsState.Event.FullDetailsSelected) },
                height = 38.dp,
                modifier = Modifier.testTag("title_full_details"),
            )
        }
    }
}
