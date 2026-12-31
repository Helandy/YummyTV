package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.HttpException
import coil3.request.ImageRequest
import su.afk.yummy.tv.core.designsystem.error.isIoException
import su.afk.yummy.tv.core.model.anime.utils.isStaticMirrorPosterUrl
import su.afk.yummy.tv.core.model.anime.utils.isStaticMirrorStillUrl
import su.afk.yummy.tv.core.model.anime.utils.yaniPosterCacheKey

/**
 * Картинка с цепочкой запасных моделей: если текущая не загрузилась (битая версия на сервере,
 * 404, обрыв), берётся следующая из [models].
 */
@Composable
fun FallbackAsyncImage(
    models: List<Any>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    alpha: Float = DefaultAlpha,
    cacheKey: String? = null,
) {
    var index by remember(models) { mutableIntStateOf(0) }
    val context = LocalPlatformContext.current
    val model = models.getOrNull(index)
    val key = cacheKey ?: (model as? String)?.let(::yaniPosterCacheKey)
    val request = remember(model, key, context) {
        if (key != null && model is String) {
            ImageRequest.Builder(context).data(model).memoryCacheKey(key).diskCacheKey(key).build()
        } else {
            model
        }
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        alignment = alignment,
        alpha = alpha,
        onError = { state ->
            val next = models.getOrNull(index + 1)
            if (next != null && shouldFallback(next, state.result.throwable)) index++
        },
    )
}

private fun shouldFallback(
    next: Any,
    error: Throwable,
): Boolean {
    if (next !is String || (!isStaticMirrorPosterUrl(next) && !isStaticMirrorStillUrl(next))) return true
    if (error is HttpException) return error.response.code.let { it == 403 || it == 404 || it in 500..599 }
    return isIoException(error)
}
