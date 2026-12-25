package su.afk.yummy.tv.feature.details.ui.mobile.details.view

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.mobile.input.popOnSelect
import su.afk.yummy.tv.core.designsystem.mobile.input.rememberToggleHaptic
import su.afk.yummy.tv.core.designsystem.onboarding.onboardingTarget
import su.afk.yummy.tv.core.designsystem.seasonal.seasonalButtonDecor
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.MOBILE_DETAILS_WATCH_TARGET
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.libraryLabel
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.watchAction
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_add_favorite
import su.afk.yummy.tv.feature.details.resources.details_continue_dubbing_hint
import su.afk.yummy.tv.feature.details.utils.statusColor
import su.afk.yummy.tv.feature.details.utils.statusIcon

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DetailsPrimaryActions(
    state: DetailsState.State,
    details: AnimeDetails,
    onWatchSelected: () -> Unit,
    onWatchLongClick: (String) -> Unit,
    onLibraryToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (watchLabel, episode) = state.watchAction(details)
    val showHint = episode != null && state.showContinueDubbingHint
    Column(
        modifier = modifier.fillMaxWidth(),
        // Между «Смотреть» и рядом «В список»/«Любимое»: 8dp выглядело слитно (issue #69).
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val enabled = !state.isWatchDataLoading
        val colors = ButtonDefaults.buttonColors()
        Surface(
            shape = ButtonDefaults.shape,
            color = if (enabled) colors.containerColor else colors.disabledContainerColor,
            contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (showHint) 60.dp else 50.dp)
                .seasonalButtonDecor()
                .onboardingTarget(MOBILE_DETAILS_WATCH_TARGET),
        ) {
            Row(
                modifier = Modifier
                    .testTag("watch_button")
                    .combinedClickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onWatchSelected,
                        onLongClick = episode?.let { { onWatchLongClick(it) } },
                    ),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = watchLabel,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showHint) {
                        Text(
                            text = stringResource(Res.string.details_continue_dubbing_hint),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        val libraryStatusColor = state.libraryList?.takeIf { state.isInLibrary }?.statusColor()
        ButtonGroup(
            overflowIndicator = {},
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = onLibraryToggle,
                        interactionSource = interactionSource,
                        colors = if (libraryStatusColor != null) {
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = libraryStatusColor.copy(alpha = 0.18f),
                                contentColor = libraryStatusColor,
                            )
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource)
                            .height(46.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isInLibrary) {
                                (state.libraryList ?: UserAnimeList.WATCHING).statusIcon()
                            } else {
                                Icons.AutoMirrored.Filled.PlaylistAdd
                            },
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.libraryLabel(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = {},
            )
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    val toggleHaptic = rememberToggleHaptic()
                    FilledTonalButton(
                        onClick = {
                            toggleHaptic(state.isFavorite)
                            onFavoriteToggle()
                        },
                        interactionSource = interactionSource,
                        colors = if (state.isFavorite) {
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = YummySemanticColors.StatusFavorite.copy(alpha = 0.18f),
                                contentColor = YummySemanticColors.StatusFavorite,
                            )
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource)
                            .height(46.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.popOnSelect(state.isFavorite),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(Res.string.details_add_favorite),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = {},
            )
        }
    }
}
