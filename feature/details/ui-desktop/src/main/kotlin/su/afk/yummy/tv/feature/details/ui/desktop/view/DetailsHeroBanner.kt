package su.afk.yummy.tv.feature.details.ui.desktop.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.LocalDesktopWideWindow
import su.afk.yummy.tv.core.designsystem.desktop.Res
import su.afk.yummy.tv.core.designsystem.desktop.desktop_continue_watching
import su.afk.yummy.tv.core.designsystem.desktop.desktop_episode
import su.afk.yummy.tv.core.designsystem.desktop.desktop_play
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.feature.details.details.DetailsState
import su.afk.yummy.tv.feature.details.ui.desktop.view.hero.DetailsHeroActionRows
import su.afk.yummy.tv.feature.details.ui.desktop.view.hero.DetailsHeroChipsRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.hero.DetailsHeroEpisodesRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.hero.DetailsHeroMetaRow
import su.afk.yummy.tv.feature.details.ui.desktop.view.hero.DetailsHeroPosterColumn

/**
 * Кинематографичный Hero экрана деталей (1-в-1 с TV `details.webp` / `DetailsHero`):
 * слева — заголовок + оценка пользователя, мета-строка, прогресс выхода + дата следующей серии,
 * pill-кнопки («Продолжить · Серия X» / «Смотреть», статус библиотеки, Избранное, Серии, Подписки, Подробнее),
 * чипы жанров/студий и описание прямо рядом с постером;
 * справа — крупный постер 2:3 с мягким свечением и рейтингами Yummy / КП / Shiki / MAL снизу.
 */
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
            DetailsHeroMetaRow(details)
            // Прогресс выхода серий + тёплая плашка следующей серии (как в TV `details.webp`)
            DetailsHeroEpisodesRow(details, episodeWord)

            Spacer(Modifier.height(4.dp))

            DetailsHeroActionRows(
                hasDetails = details != null,
                state = state,
                watchButtonText = watchButtonText,
                listMenuExpanded = listMenuExpanded,
                onListMenuExpandedChange = { listMenuExpanded = it },
                onEvent = onEvent,
            )

            // Жанры, студии и авторы — в одном чистом ряду чипов внутри Hero (как в TV `HeroChipsRow`)
            if (showChips && details != null) {
                DetailsHeroChipsRow(details, onEvent)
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
        DetailsHeroPosterColumn(
            details = details,
            displayTitle = displayTitle,
            displayPoster = displayPoster,
            wide = wide,
            onPosterClick = { onEvent(DetailsState.Event.PosterClicked) },
        )
    }
}
