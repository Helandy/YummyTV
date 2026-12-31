package su.afk.yummy.tv.core.designsystem.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.components.FallbackAsyncImage
import su.afk.yummy.tv.core.designsystem.components.ListStatusBadge
import su.afk.yummy.tv.core.designsystem.components.ListStatusBadgeHeight
import su.afk.yummy.tv.core.designsystem.components.MarqueeTitleText
import su.afk.yummy.tv.core.designsystem.dimensions.TITLE_POSTER_ASPECT_RATIO
import su.afk.yummy.tv.core.designsystem.dimensions.currentTvTitleCardDimensions
import su.afk.yummy.tv.core.designsystem.focus.tvFocusableClick
import su.afk.yummy.tv.core.designsystem.locals.LocalLibraryListStatuses
import su.afk.yummy.tv.core.designsystem.seasonal.seasonalCardDecor

@Composable
fun TvTitleCard(
    title: String,
    posterUrls: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    caption: String? = null,
    /** Резерв высоты под [caption], чтобы карточки с короткой и длинной подписью в ряду были одной высоты. */
    captionMinLines: Int = 1,
    onFocused: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    width: Dp? = null,
    /** Если задан — карточка подписывается списком пользователя, в котором лежит тайтл. */
    animeId: Int? = null,
    posterOverlay: @Composable (BoxScope.() -> Unit)? = null,
    /** Слот под текстом карточки — например кнопки голосования. Живёт внутри Card. */
    footer: @Composable ColumnScope.() -> Unit = {},
) {
    val shape = MaterialTheme.shapes.medium
    val cardDimensions = currentTvTitleCardDimensions()
    val cardWidth = width ?: cardDimensions.width
    var isFocused by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .width(cardWidth)
            .onFocusChanged { focusState ->
                val focused = focusState.isFocused || focusState.hasFocus
                if (focused && !isFocused) onFocused()
                isFocused = focused
            }
            .tvFocusableClick(onClick = onClick, shape = shape, onLongClick = onLongClick),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Высота от фактической ширины: в гриде ячейка может быть уже или шире cardWidth.
                    .aspectRatio(TITLE_POSTER_ASPECT_RATIO)
                    .seasonalCardDecor(animeId ?: posterUrls.firstOrNull().hashCode())
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                FallbackAsyncImage(
                    models = posterUrls,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                if (posterUrls.isEmpty()) {
                    Text(
                        text = title.take(1),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                    )
                }
                val listStatus = animeId?.let { LocalLibraryListStatuses.current[it] }
                // Плашка занимает нижнюю кромку постера, поэтому нижние оверлеи (год) поднимаем над ней.
                if (posterOverlay != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .padding(bottom = if (listStatus != null) ListStatusBadgeHeight else 0.dp),
                    ) {
                        posterOverlay.invoke(this)
                    }
                }
                listStatus?.let { status ->
                    ListStatusBadge(
                        status = status,
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                MarqueeTitleText(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    minLines = 2,
                    maxLines = 2,
                    isFocused = isFocused,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!caption.isNullOrBlank() || captionMinLines > 1) {
                    Text(
                        text = caption.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        // Отсчёт до серии в одну строку карточки не влезает.
                        minLines = captionMinLines,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            footer()
        }
    }
}
