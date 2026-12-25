package su.afk.yummy.tv.ios.di

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.player.IPlayerNavigator
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

internal class IosPlayerNavigator : IPlayerNavigator {
    override fun getPlayerDest(
        iframeUrl: String,
        animeTitle: String,
        episode: String,
        playerName: String,
        dubbing: String,
        selectedVideoId: Int,
        selectedPlayerId: Int?,
        selectedScreenshotUrl: String,
        animeId: Int,
        posterUrl: String,
        resumeFromMs: Long,
    ): NavKey = PlayerDestination(
        iframeUrl = iframeUrl,
        animeTitle = animeTitle,
        episode = episode,
        playerName = playerName,
        dubbing = dubbing,
        animeId = animeId,
        posterUrl = posterUrl,
        selectedVideoId = selectedVideoId,
        selectedPlayerId = selectedPlayerId,
        selectedScreenshotUrl = selectedScreenshotUrl,
        resumeFromMs = resumeFromMs,
    )

    override fun getDownloadedPlayerDest(downloadId: Long, resumeFromMs: Long): NavKey =
        PlayerDestination(
            iframeUrl = "",
            animeTitle = "",
            episode = "",
            playerName = "",
            downloadId = downloadId,
            resumeFromMs = resumeFromMs,
        )

    override fun getLocalFilePlayerDest(uri: String, title: String): NavKey =
        PlayerDestination(
            iframeUrl = "",
            animeTitle = title,
            episode = "",
            playerName = "",
            localFileUri = uri,
        )
}

internal class IosErrorScreenEntry : IErrorScreenEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ErrorNavigatorDest> { dest ->
                IosSimpleMessageScreen(
                    title = "Ошибка",
                    message = dest.error.message.orEmpty().ifBlank { "Произошла ошибка" },
                    onBack = { nav.back() },
                )
            }
        }
}

internal class IosImageViewEntry : IImageViewEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ImageViewDest> { dest ->
                val url = dest.imageUrls.getOrNull(dest.selectedIndex) ?: dest.imageUrls.firstOrNull().orEmpty()
                BaseScreen(
                    isScroll = false,
                    contentModifier = Modifier.navigationBarsPadding(),
                    customTopBar = {
                        MobileTopBar(title = "", onBack = { nav.back() })
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
}

internal class IosUpdateEntry : IUpdateEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<UpdateDestination> { dest ->
                IosSimpleMessageScreen(
                    title = if (dest.version.isNotBlank()) "Версия ${dest.version}" else "Обновления",
                    message = dest.changelog.ifBlank { "Обновления iOS распространяются через App Store / TestFlight." },
                    onBack = { nav.back() },
                )
            }
        }
}

@Composable
private fun IosSimpleMessageScreen(
    title: String,
    message: String,
    onBack: () -> Unit,
) {
    BaseScreen(
        isScroll = false,
        contentModifier = Modifier.navigationBarsPadding(),
        customTopBar = {
            MobileTopBar(title = title, onBack = onBack)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
