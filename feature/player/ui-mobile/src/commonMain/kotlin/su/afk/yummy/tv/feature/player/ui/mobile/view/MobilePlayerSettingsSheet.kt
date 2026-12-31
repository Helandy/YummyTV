package su.afk.yummy.tv.feature.player.ui.mobile.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseBottomSheetCustom
import su.afk.yummy.tv.core.designsystem.baseScreen.HideSheetWindowSystemBars
import su.afk.yummy.tv.core.designsystem.components.ScrollToTopOnChange
import su.afk.yummy.tv.core.designsystem.mobile.tabs.asMobileTabTransition
import su.afk.yummy.tv.core.designsystem.utils.balancerFallbackIcon
import su.afk.yummy.tv.core.designsystem.utils.balancerLogoRes
import su.afk.yummy.tv.core.designsystem.utils.dubbingDisplayName
import su.afk.yummy.tv.core.designsystem.utils.dubbingLogoRes
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_balancer_external_meta
import su.afk.yummy.tv.feature.player.resources.player_balancer_meta
import su.afk.yummy.tv.feature.player.resources.player_dubbing_title
import su.afk.yummy.tv.feature.player.resources.player_episode_unavailable
import su.afk.yummy.tv.feature.player.resources.player_mobile_track_settings_title
import su.afk.yummy.tv.feature.player.resources.player_name_prefix
import su.afk.yummy.tv.feature.player.ui.mobile.isLandscapeOrientation
import su.afk.yummy.tv.feature.player.ui.mobile.model.MobilePlayerTrackSettingsTab
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MobilePlayerSettingsSheet(
    dubbingNames: List<String>,
    dubbingEpisodeCounts: List<Int>,
    dubbingViews: List<Int>,
    dubbingSourceNames: List<String>,
    dubbingAvailability: List<Boolean>,
    selectedDubbingIndex: Int,
    onDubbingSelected: (Int) -> Unit,
    balancerNames: List<String>,
    balancerAvailability: List<Boolean>,
    balancerExternal: List<Boolean>,
    selectedBalancerIndex: Int,
    onBalancerSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
    initialTrackTab: MobilePlayerTrackSettingsTab = MobilePlayerTrackSettingsTab.Dubbing,
    onTrackTabChanged: (MobilePlayerTrackSettingsTab) -> Unit = {},
) {
    val trackTabs = MobilePlayerTrackSettingsTab.entries
    val startTab = initialTrackTab
    val trackPagerState = rememberPagerState(
        initialPage = trackTabs.indexOf(startTab).coerceAtLeast(0),
        pageCount = { trackTabs.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(trackPagerState, trackTabs) {
        snapshotFlow { trackPagerState.settledPage }
            // Первое значение - стартовая страница: если это откат с недоступного таба, он не
            // должен затирать запомненный выбор. Наверх уходят только переключения юзера.
            .drop(1)
            .collect { page -> trackTabs.getOrNull(page)?.let(onTrackTabChanged) }
    }

    BaseBottomSheetCustom(onDismissRequest = onDismiss) { maxHeight ->
        HideSheetWindowSystemBars()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxHeight)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val dubbingLabel = stringResource(Res.string.player_dubbing_title)
            val playerLabel = stringResource(Res.string.player_name_prefix)
            val isLandscape = isLandscapeOrientation()
            val tabs: @Composable (Modifier) -> Unit = { tabsModifier ->
                MobilePlayerTrackSettingsTabs(
                    tabs = trackTabs,
                    selectedTab = trackTabs[trackPagerState.currentPage],
                    labelFor = { tab ->
                        when (tab) {
                            MobilePlayerTrackSettingsTab.Dubbing -> dubbingLabel
                            MobilePlayerTrackSettingsTab.Player -> playerLabel
                        }
                    },
                    onTabSelected = { tab ->
                        val target = trackTabs.indexOf(tab)
                        if (trackPagerState.currentPage != target ||
                            abs(trackPagerState.currentPageOffsetFraction) > 0.001f
                        ) {
                            scope.launch { trackPagerState.animateScrollToPage(target) }
                        }
                    },
                    compact = isLandscape,
                    transition = trackPagerState::asMobileTabTransition,
                    modifier = tabsModifier,
                )
            }
            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MobilePlayerMenuPageHeader(
                        title = stringResource(Res.string.player_mobile_track_settings_title),
                        onBack = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    tabs(Modifier)
                }
            } else {
                MobilePlayerMenuPageHeader(
                    title = stringResource(Res.string.player_mobile_track_settings_title),
                    onBack = onDismiss,
                )
                tabs(Modifier)
            }
            HorizontalPager(
                state = trackPagerState,
                verticalAlignment = Alignment.Top,
                pageSpacing = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val listState = rememberLazyListState()
                ScrollToTopOnChange(
                    order = if (trackTabs[page] ==
                        MobilePlayerTrackSettingsTab.Dubbing
                    ) {
                        dubbingNames
                    } else {
                        balancerNames
                    },
                    state = listState,
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (trackTabs[page]) {
                        MobilePlayerTrackSettingsTab.Dubbing -> {
                            item(key = "title") {
                                MobilePlayerSettingsSection(title = stringResource(Res.string.player_dubbing_title)) {}
                            }
                            itemsIndexed(dubbingNames, key = { index, name -> "$index-$name" }) { index, name ->
                                val enabled = dubbingAvailability.getOrElse(index) { true }
                                MobilePlayerSelectionRow(
                                    label = name.dubbingDisplayName(),
                                    selected = index == selectedDubbingIndex,
                                    enabled = enabled,
                                    accentLabel = true,
                                    logoRes = dubbingLogoRes(name),
                                    logoFallbackIcon = Icons.Filled.Mic,
                                    metaContent = { contentColor ->
                                        if (enabled) {
                                            MobilePlayerDubbingMeta(
                                                views = dubbingViews.getOrElse(index) { 0 },
                                                episodeCount = dubbingEpisodeCounts.getOrElse(index) { 0 },
                                                sourceNames = dubbingSourceNames.getOrElse(index) { "" },
                                                contentColor = contentColor,
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(Res.string.player_episode_unavailable),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = contentColor.copy(alpha = 0.68f),
                                            )
                                        }
                                    },
                                    onClick = { onDubbingSelected(index) },
                                )
                            }
                        }

                        MobilePlayerTrackSettingsTab.Player -> {
                            item(key = "title") {
                                MobilePlayerSettingsSection(title = stringResource(Res.string.player_name_prefix)) {}
                            }
                            itemsIndexed(balancerNames, key = { index, name -> "$index-$name" }) { index, name ->
                                val enabled = balancerAvailability.getOrElse(index) { true }
                                MobilePlayerSelectionRow(
                                    label = name,
                                    selected = index == selectedBalancerIndex,
                                    enabled = enabled,
                                    accentLabel = true,
                                    logoRes = balancerLogoRes(name),
                                    logoFallbackIcon = balancerFallbackIcon(name),
                                    metaContent = { contentColor ->
                                        Text(
                                            text = stringResource(
                                                if (!enabled) {
                                                    Res.string.player_episode_unavailable
                                                } else if (balancerExternal.getOrElse(index) { false }) {
                                                    Res.string.player_balancer_external_meta
                                                } else {
                                                    Res.string.player_balancer_meta
                                                },
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (enabled) contentColor else contentColor.copy(alpha = 0.68f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = { onBalancerSelected(index) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
