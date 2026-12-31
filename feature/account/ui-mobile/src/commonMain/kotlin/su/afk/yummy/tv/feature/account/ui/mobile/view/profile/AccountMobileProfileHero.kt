package su.afk.yummy.tv.feature.account.ui.mobile.view.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.core.designsystem.components.rememberCachedImageRequest
import su.afk.yummy.tv.core.designsystem.seasonal.ChristmasTree
import su.afk.yummy.tv.core.designsystem.seasonal.SeasonalAvatarFrame
import su.afk.yummy.tv.core.designsystem.seasonal.rememberSeasonalTheme
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme

/**
 * Шапка профиля: баннер (или градиент, если баннера нет), аватар с обводкой,
 * наполовину заходящий на баннер, и произвольное содержимое под ним.
 */
@Composable
internal fun AccountMobileProfileHero(
    bannerUrl: String,
    bannerWideUrl: String?,
    avatarUrl: String,
    nickname: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    /** Ёлка показывается только в шапке собственного профиля. */
    showChristmasTree: Boolean = false,
    /** Скругление низа карточки; 0 — шапка продолжается следующим блоком (вкладки чужого профиля). */
    bottomCorner: Dp = HeroCorner,
    /** Слот слева сверху — например кнопка «назад» на чужом профиле. */
    navigationAction: @Composable BoxScope.() -> Unit = {},
    topActions: @Composable RowScope.() -> Unit = {},
    /** Поверх аватара без обрезки кругом — например точка «в сети» у края. */
    avatarBadge: @Composable BoxScope.() -> Unit = {},
    /** Высота плашки поверх баннера: кнопки и аватар сдвигаются вниз, баннер остаётся под статус-баром. */
    topExtra: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    var avatarOpened by remember { mutableStateOf(false) }
    if (avatarOpened && avatarUrl.isNotBlank()) {
        AccountMobileAvatarViewer(avatarUrl = avatarUrl, onDismiss = { avatarOpened = false })
    }
    // Баннер на всю ширину и под статус-баром, как фон деталки.
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bannerHeight = statusBarTop + topExtra + BannerHeight
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = bottomCorner, bottomEnd = bottomCorner))
            .background(surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                        ),
                    ),
                ),
        ) {
            // Широкую панораму (AVIF) платформа декодирует с Android 12; иначе или при ошибке — cropped.
            // Пока сводка профиля перезагружается, URL приходит пустым: держим последний, чтобы баннер не мигал.
            var lastBannerUrl by remember { mutableStateOf("") }
            if (bannerUrl.isNotBlank()) lastBannerUrl = bannerUrl
            var useWide by remember(bannerWideUrl) {
                mutableStateOf(!bannerWideUrl.isNullOrBlank() && isWideBannerAvifSupported())
            }
            val model = if (useWide) bannerWideUrl else lastBannerUrl.takeIf { it.isNotBlank() }
            if (model != null) {
                AsyncImage(
                    model = rememberCachedImageRequest(model),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { if (useWide) useWide = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Затемнение под статус-баром — чтобы его иконки читались на светлом баннере.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarTop + 32.dp)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))),
            )
            // Лёгкое затемнение только у нижней кромки: картинку не съедаем, переход в карточку мягкий.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.8f to Color.Transparent,
                            1f to surface.copy(alpha = 0.85f),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = topExtra)
                    .padding(12.dp),
                content = navigationAction,
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = topExtra)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                content = topActions,
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = bannerHeight - (AvatarSize + AvatarRing * 2) / 3,
                    bottom = 20.dp,
                ),
        ) {
            // На очень узком экране аватар и текст важнее украшения; ни один элемент не накладывается на другой.
            val season = rememberSeasonalTheme()
            val showTree = showChristmasTree && season == SeasonalTheme.NEW_YEAR && maxWidth >= 252.dp
            val density = LocalDensity.current
            val fallbackLine = with(density) { (AvatarSize + AvatarRing * 2 + 55.dp).roundToPx() }
            val treeBelowDate = with(density) { 4.dp.roundToPx() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (showTree) 12.dp else 0.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (showTree) {
                                Modifier.alignBy { measured ->
                                    measured[RegistrationBottomLine].takeIf { it != AlignmentLine.Unspecified }
                                        ?: fallbackLine
                                }
                            } else {
                                Modifier
                            },
                        )
                        .testTag("mobile_profile_identity_column"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SeasonalAvatarFrame(avatarSize = AvatarSize + AvatarRing * 2) {
                        Box(modifier = Modifier.size(AvatarSize + AvatarRing * 2)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(surface)
                                    .clickable(enabled = avatarUrl.isNotBlank()) { avatarOpened = true }
                                    .padding(AvatarRing),
                            ) {
                                AccountMobileAvatar(
                                    avatarUrl = avatarUrl,
                                    nickname = nickname,
                                    isLoading = isLoading,
                                    modifier = Modifier.size(AvatarSize),
                                )
                            }
                            avatarBadge()
                        }
                    }
                    content()
                }
                if (showTree) {
                    ChristmasTree(
                        modifier = Modifier
                            .width(92.dp)
                            .aspectRatio(320f / 420f)
                            // В эскизе основание находится на 394-й единице из 420, а не на краю Canvas.
                            .alignBy { it.measuredHeight * 394 / 420 - treeBelowDate }
                            .testTag("mobile_profile_christmas_tree"),
                    )
                }
            }
        }
    }
}

private val BannerHeight = 96.dp
private val HeroCorner = 28.dp
private val AvatarSize = 90.dp
private val AvatarRing = 4.dp
