package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.DesktopCircleIconButton
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.DesktopPrimaryPill
import su.afk.yummy.tv.core.designsystem.desktop.DesktopTonalPill
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopWideWindow
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episodes
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.designsystem.desktop.desktop_subscriptions_title
import su.afk.yummy.tv.core.designsystem.desktop.library_add
import su.afk.yummy.tv.core.designsystem.desktop.library_favorite
import su.afk.yummy.tv.core.designsystem.desktop.library_remove
import su.afk.yummy.tv.core.designsystem.desktop.library_unfavorite
import su.afk.yummy.tv.core.designsystem.theme.YummySemanticColors
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.resources.Res as DetailsRes
import su.afk.yummy.tv.feature.details.resources.details_full_details
import su.afk.yummy.tv.feature.details.ui.desktop.utils.labelRes

private val NEXT_EPISODE_FORMAT = DateTimeFormatter.ofPattern("E, HH:mm", Locale.getDefault())

/**
 * Кинематографичный Hero экрана деталей (1-в-1 с TV `details.webp` / `DetailsHero`):
 * слева — заголовок + оценка пользователя, мета-строка, прогресс выхода + дата следующей серии,
 * pill-кнопки («Продолжить · Серия X» / «Смотреть», статус библиотеки, Избранное, Серии, Подписки, Подробнее),
 * чипы жанров/студий и описание прямо рядом с постером;
 * справа — крупный постер 2:3 с мягким свечением и рейтингами Yummy / КП / Shiki / MAL снизу.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailsHeroBanner(
    details: AnimeDetails?,
    state: DetailsState.State,
    displayTitle: String,
    displayPoster: String?,
    showChips: Boolean,
    showDescription: Boolean,
    onEvent: (DetailsState.Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wide = LocalDesktopWideWindow.current
    var listMenuExpanded by remember(details?.id) { mutableStateOf(false) }

    val resumeEpisode = details?.id?.let { state.watchProgress.latestMeaningful(it)?.episode }
        ?.takeIf { it.isNotBlank() }
    val episodeWord = stringResource(Res.string.desktop_episode)
    val watchButtonText = if (resumeEpisode != null) {
        "${stringResource(Res.string.desktop_continue_watching)} · $episodeWord $resumeEpisode"
    } else {
        stringResource(Res.string.desktop_play)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (wide) 36.dp else 24.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Заголовок + чип личной оценки пользователя
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = if (wide) 38.sp else 30.sp,
                        lineHeight = if (wide) 44.sp else 36.sp,
                        letterSpacing = (-0.5).sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f, fill = false),
                )
                state.userRating?.let { rating ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "★ $rating",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Мета-строка: [PG-13] 2026 · Сериал · онгоинг · 5,5M
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                details?.ageRating?.takeIf { it.isNotBlank() }?.let { age ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = age,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                val metaParts = buildList {
                    details?.year?.takeIf { it > 0 }?.let { add(it.toString()) }
                    details?.type?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                details?.status?.takeIf { it.isNotBlank() }?.let { status ->
                    Text(
                        text = "· $status",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                details?.views?.takeIf { it > 0 }?.let { views ->
                    Text(
                        text = "· ${formatViewsShort(views)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Прогресс выхода серий + тёплая плашка следующей серии (как в TV `details.webp`)
            details?.episodes?.let { ep ->
                val epProgress = when {
                    ep.aired != null && ep.count != null && ep.count!! > 0 ->
                        "${stringResource(Res.string.desktop_episodes)}: ${ep.aired} / ${ep.count}"
                    ep.aired != null && ep.aired!! > 0 ->
                        "${stringResource(Res.string.desktop_episodes)}: ${ep.aired}"
                    ep.count != null && ep.count!! > 0 ->
                        "${stringResource(Res.string.desktop_episodes)}: ${ep.count}"
                    else -> null
                }
                val nextEpoch = ep.nextDateEpochSeconds?.takeIf { it > System.currentTimeMillis() / 1000L }
                val nextLabel = nextEpoch?.let { epoch ->
                    val nextNum = (ep.aired ?: 0) + 1
                    val formatted = Instant.ofEpochSecond(epoch)
                        .atZone(ZoneId.systemDefault())
                        .format(NEXT_EPISODE_FORMAT)
                    "$episodeWord $nextNum — $formatted"
                }
                if (epProgress != null || nextLabel != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        epProgress?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                            )
                        }
                        nextLabel?.let { next ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            ) {
                                Text(
                                    text = next,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Главный ряд pill-кнопок (как в TV: [▶ Продолжить · Серия X] [Статус] [♥])
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (details != null) {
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
                            onClick = { listMenuExpanded = true },
                            height = 46.dp,
                            containerColor = if (hasStatus) statusTint.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            contentColor = if (hasStatus) statusTint else MaterialTheme.colorScheme.onSurface,
                            borderColor = if (hasStatus) statusTint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.testTag("libraryList"),
                        )
                        DropdownMenu(
                            expanded = listMenuExpanded,
                            onDismissRequest = { listMenuExpanded = false },
                        ) {
                            UserAnimeList.entries.forEach { list ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(list.labelRes())) },
                                    onClick = {
                                        listMenuExpanded = false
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
                                        listMenuExpanded = false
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
                if (details != null) {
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
                if (details != null) {
                    DesktopTonalPill(
                        text = stringResource(DetailsRes.string.details_full_details),
                        icon = DesktopIcons.Info,
                        onClick = { onEvent(DetailsState.Event.FullDetailsSelected) },
                        height = 38.dp,
                        modifier = Modifier.testTag("title_full_details"),
                    )
                }
            }

            // Жанры, студии и авторы — в одном чистом ряду чипов внутри Hero (как в TV `HeroChipsRow`)
            if (showChips && details != null) {
                val genres = details.genres.filter { it.title.isNotBlank() }
                val studios = details.studios.filter { it.title.isNotBlank() }
                val creators = details.creators.filter { it.title.isNotBlank() }
                if (genres.isNotEmpty() || studios.isNotEmpty() || creators.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        genres.forEach { genre ->
                            val id = genre.id
                            HeroChip(
                                text = genre.title,
                                onClick = id?.let { { onEvent(DetailsState.Event.GenreSelected(it)) } },
                                modifier = if (id != null) Modifier.testTag("title_genre_$id") else Modifier,
                            )
                        }
                        studios.forEach { studio ->
                            val id = studio.id
                            HeroChip(
                                text = studio.title,
                                accented = true,
                                onClick = id?.let { { onEvent(DetailsState.Event.StudioSelected(it, studio.url)) } },
                                modifier = if (id != null) Modifier.testTag("title_studio_$id") else Modifier,
                            )
                        }
                        creators.take(3).forEach { creator ->
                            val id = creator.id
                            HeroChip(
                                text = creator.title,
                                onClick = id?.let { { onEvent(DetailsState.Event.DirectorSelected(it)) } },
                                modifier = if (id != null) Modifier.testTag("title_creator_$id") else Modifier,
                            )
                        }
                    }
                }
            }

            // Описание прямо в Hero рядом с постером — сразу полностью, без доп. клика
            if (showDescription) {
                details?.description?.trim()?.takeIf { it.isNotBlank() }?.let { description ->
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // Правая колонка: крупный постер с мягким свечением + строка рейтингов снизу (как в TV `details.webp`)
        Column(
            modifier = Modifier.width(if (wide) 292.dp else 220.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val posterShape = RoundedCornerShape(20.dp)
            val posterGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .shadow(
                        elevation = 22.dp,
                        shape = posterShape,
                        ambientColor = posterGlow,
                        spotColor = posterGlow,
                    )
                    .clip(posterShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), posterShape)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(enabled = details?.poster != null) {
                        onEvent(DetailsState.Event.PosterClicked)
                    },
            ) {
                AsyncImage(
                    model = displayPoster,
                    contentDescription = displayTitle,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            details?.rating?.let { rating ->
                val hasAny = listOfNotNull(
                    rating.average?.takeIf { it > 0.0 },
                    rating.kinopoisk?.takeIf { it > 0.0 },
                    rating.shikimori?.takeIf { it > 0.0 },
                    rating.myAnimeList?.takeIf { it > 0.0 },
                ).isNotEmpty()
                if (hasAny) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rating.average?.takeIf { it > 0.0 }?.let { score ->
                            Text(
                                text = "★ ${String.format(Locale.US, "%.1f", score)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor(score),
                            )
                        }
                        rating.kinopoisk?.takeIf { it > 0.0 }?.let { score ->
                            ExternalScoreText("КП", score)
                        }
                        rating.shikimori?.takeIf { it > 0.0 }?.let { score ->
                            ExternalScoreText("Shiki", score)
                        }
                        rating.myAnimeList?.takeIf { it > 0.0 }?.let { score ->
                            ExternalScoreText("MAL", score)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroChip(
    text: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    accented: Boolean = false,
) {
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = CircleShape,
        color = if (accented) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            1.dp,
            if (accented) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            },
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (accented) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ExternalScoreText(label: String, score: Double) {
    Text(
        text = "$label ${String.format(Locale.US, "%.1f", score)}",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = scoreColor(score),
    )
}

@Composable
private fun scoreColor(score: Double): Color = when {
    score >= 8.0 -> YummySemanticColors.ScoreHigh
    score >= 5.0 -> YummySemanticColors.ScoreMid
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun formatViewsShort(views: Int): String = when {
    views >= 1_000_000 -> String.format(Locale.US, "%.1fM", views / 1_000_000.0)
    views >= 1_000 -> String.format(Locale.US, "%.1fK", views / 1_000.0)
    else -> views.toString()
}
