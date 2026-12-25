package su.afk.yummy.tv.ios.di

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.platformactions.PlatformActions
import su.afk.yummy.tv.feature.commonscreen.navigator.CommonScreenDestination
import su.afk.yummy.tv.feature.commonscreen.navigator.IErrorScreenEntry
import su.afk.yummy.tv.feature.commonscreen.navigator.IImageViewEntry
import su.afk.yummy.tv.feature.update.navigator.IUpdateEntry
import su.afk.yummy.tv.feature.update.navigator.UpdateDestination

internal class IosErrorScreenEntry(
    private val retryStorage: RetryStorage,
) : IErrorScreenEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ErrorNavigatorDest> { dest ->
                val error = dest.error
                val title = error.title.ifBlank { "Ошибка" }
                val message = error.message.ifBlank { error.fallback.orEmpty().ifBlank { "Произошла ошибка" } }
                val retryKey = error.retryKey
                BaseScreen(
                    isScroll = false,
                    contentModifier = Modifier.navigationBarsPadding(),
                    customTopBar = {
                        MobileTopBar(title = title, onBack = { nav.back() })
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
                        if (retryKey != null) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    val action = retryStorage.consume(retryKey)
                                    nav.back()
                                    action?.invoke()
                                },
                            ) {
                                Text("Повторить")
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = { nav.back() }) {
                            Text("Назад")
                        }
                    }
                }
            }
        }
}

internal class IosImageViewEntry : IImageViewEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<CommonScreenDestination.ImageViewDest> { dest ->
                val urls = dest.imageUrls.filter { it.isNotBlank() }
                val initialPage = dest.selectedIndex.coerceIn(0, (urls.size - 1).coerceAtLeast(0))
                val pagerState = rememberPagerState(initialPage = initialPage) { urls.size }
                val title = if (urls.size > 1) "${pagerState.currentPage + 1} / ${urls.size}" else ""
                BaseScreen(
                    isScroll = false,
                    contentModifier = Modifier.navigationBarsPadding(),
                    customTopBar = {
                        MobileTopBar(title = title, onBack = { nav.back() })
                    },
                ) {
                    if (urls.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                        ) { page ->
                            ZoomableImagePage(url = urls[page])
                        }
                    }
                }
            }
        }
}

@Composable
private fun ZoomableImagePage(url: String) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(url) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                )
            }
            .pointerInput(url) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                    scale = newScale
                    offset = if (newScale > 1f) offset + pan else Offset.Zero
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                ),
        )
    }
}

internal class IosUpdateEntry(
    private val platformActions: PlatformActions,
) : IUpdateEntry {
    override fun register(builder: EntryProviderScope<NavKey>, nav: INavigationManager) =
        with(builder) {
            entry<UpdateDestination> { dest ->
                val title = if (dest.version.isNotBlank()) "Версия ${dest.version}" else "Обновления"
                BaseScreen(
                    isScroll = false,
                    contentModifier = Modifier.navigationBarsPadding(),
                    customTopBar = {
                        MobileTopBar(title = title, onBack = { nav.back() })
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = dest.changelog.ifBlank {
                                    "Доступна новая версия YummyTV для iOS. Откройте релиз на GitHub для скачивания IPA."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (dest.apkUrl.startsWith("http", ignoreCase = true)) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { platformActions.openUrl(dest.apkUrl) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (dest.apkUrl.endsWith(".ipa", ignoreCase = true)) {
                                        "Скачать IPA"
                                    } else {
                                        "Открыть релиз на GitHub"
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
}
