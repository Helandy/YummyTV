package su.afk.yummy.tv.core.designsystem.seasonal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.gif.repeatCount
import coil3.request.ImageRequest
import su.afk.yummy.tv.core.designsystem.locals.LocalStaticBaseUrl
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme

/** Анимированный WebP декора (шляпа, росчерк, хвост) с сервера, папка static. */
private const val HalloweenAvatarDecorFile = "halloween-avatar-decor.webp"

/** Анимированный WebP декора (морозное кольцо с блёстками) с сервера, папка static. */
private const val NewYearAvatarDecorFile = "new-year-avatar-decor.webp"

/** Во сколько раз квадрат декора больше аватарки: аватарка занимает 240 из 288 px кадра. */
private const val AvatarDecorScale = 1.2f

private fun SeasonalTheme.avatarDecorFile(): String? = when (this) {
    SeasonalTheme.HALLOWEEN -> HalloweenAvatarDecorFile
    SeasonalTheme.NEW_YEAR -> NewYearAvatarDecorFile
    SeasonalTheme.NONE -> null
}

/**
 * Область аватарки с сезонным декором. В праздничных темах (Хэллоуин, Новый год) это квадрат, в который целиком
 * вписан анимированный декор, а круглая аватарка из [content] лежит внутри и сохраняет размер [avatarSize]. В
 * остальное время — квадрат [avatarSize]. [content] сам скругляет аватарку.
 */
@Composable
fun SeasonalAvatarFrame(
    avatarSize: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val decorFile = rememberSeasonalTheme().avatarDecorFile()
    if (decorFile == null) {
        Box(
            modifier = modifier.size(avatarSize),
            contentAlignment = Alignment.Center,
        ) { content() }
        return
    }
    val animated = rememberSeasonalOverlayEnabled()
    val decorUrl = LocalStaticBaseUrl.current + decorFile
    val request = ImageRequest.Builder(LocalContext.current)
        .data(decorUrl)
        .diskCacheKey(decorUrl)
        // Без анимаций проигрываем один раз и замираем на последнем кадре.
        .apply { if (!animated) repeatCount(0) }
        .build()
    Box(
        modifier = modifier.size(avatarSize * AvatarDecorScale),
        contentAlignment = Alignment.Center,
    ) {
        content()
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
