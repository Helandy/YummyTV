package su.afk.yummy.tv.feature.details.ui.tv.full.view

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_full_age_rating
import su.afk.yummy.tv.feature.details.resources.details_full_episodes_progress
import su.afk.yummy.tv.feature.details.resources.details_full_genres
import su.afk.yummy.tv.feature.details.resources.details_full_next_episode
import su.afk.yummy.tv.feature.details.resources.details_full_status
import su.afk.yummy.tv.feature.details.resources.details_full_type
import su.afk.yummy.tv.feature.details.resources.details_full_year
import su.afk.yummy.tv.feature.details.resources.details_relation_director
import su.afk.yummy.tv.feature.details.resources.details_relation_studio
import su.afk.yummy.tv.feature.details.ui.tv.full.model.FullDetailsFocusOrder
import su.afk.yummy.tv.feature.details.ui.tv.full.model.LocalFullDetailsFocusOrder
import su.afk.yummy.tv.feature.details.ui.tv.full.utils.formatEpochSeconds
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.CreatorChipPrefix
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.FullDetailsChipItem
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.GenreChipPrefix
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.StudioChipPrefix
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.fullDetailsChipSection
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.fullDetailsHeaderSection
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.fullDetailsTextSection
import su.afk.yummy.tv.feature.details.ui.tv.full.view.sections.rememberFullDetailsChipFocusRequesters
import su.afk.yummy.tv.feature.details.ui.tv.utils.formatAiredProgress

private const val DescriptionScrollStepPx = 240f

/**
 * Индекс ряда чипов в [FullDetailsBody] по ключу чипа. Порядок рядов тот же, что в [LazyColumn]:
 * тайтл, описание, жанры, тип, возраст, статус, год, студии, режиссёры.
 */
private fun chipRowIndex(
    details: AnimeDetails,
    chipKey: String,
): Int? {
    val genreIndex = 1 + if (details.description.isNotBlank()) 1 else 0
    val infoCount = listOf(details.type, details.ageRating, details.status, details.year).count { it != null }
    val studioIndex = genreIndex + (if (details.genres.isNotEmpty()) 1 else 0) + infoCount
    val creatorIndex = studioIndex + if (details.studios.isNotEmpty()) 1 else 0
    return when {
        chipKey.startsWith(GenreChipPrefix) -> genreIndex.takeIf { details.genres.isNotEmpty() }
        chipKey.startsWith(StudioChipPrefix) -> studioIndex.takeIf { details.studios.isNotEmpty() }
        chipKey.startsWith(CreatorChipPrefix) -> creatorIndex.takeIf { details.creators.isNotEmpty() }
        else -> null
    }
}

private suspend fun restoreChipFocus(
    listState: LazyListState,
    itemIndex: Int,
    requester: FocusRequester,
) {
    listState.scrollToItem(itemIndex)
    requestFocusUntilTimeout(requester)
}

/** Тянет вниз/вверх список, пока текущий элемент виден не полностью, иначе отдаёт фокус дальше. */
private fun scrollWithinItemKeyEvent(
    scope: CoroutineScope,
    listState: LazyListState,
    itemIndex: Int,
): (KeyEvent) -> Boolean = { event ->
    if (event.type != KeyEventType.KeyDown) {
        false
    } else {
        val itemInfo = listState.layoutInfo.visibleItemsInfo.find { it.index == itemIndex }
        val viewportStart = listState.layoutInfo.viewportStartOffset
        val viewportEnd = listState.layoutInfo.viewportEndOffset
        when (event.key) {
            Key.DirectionDown -> {
                val canScrollDown = itemInfo != null && itemInfo.offset + itemInfo.size > viewportEnd
                if (canScrollDown) scope.launch { listState.animateScrollBy(DescriptionScrollStepPx) }
                canScrollDown
            }

            Key.DirectionUp -> {
                val canScrollUp = itemInfo != null && itemInfo.offset < viewportStart
                if (canScrollUp) scope.launch { listState.animateScrollBy(-DescriptionScrollStepPx) }
                canScrollUp
            }

            else -> false
        }
    }
}

@Composable
internal fun FullDetailsBody(
    details: AnimeDetails,
    onGenreSelected: (Int) -> Unit,
    onStudioSelected: (Int, String?) -> Unit,
    onDirectorSelected: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val firstFocusRequester = remember { FocusRequester() }
    val focusOrder = remember { FullDetailsFocusOrder(firstFocusRequester) }
    val episodeProgress = details.episodes?.formatAiredProgress()

    // Запоминаем чип, с которого ушли на экран жанра/студии/режиссёра, чтобы при возврате назад
    // вернуть фокус именно на него, а не на первый фокусируемый элемент.
    var lastSelectedChip by rememberSaveable(details.id) { mutableStateOf<String?>(null) }
    val chipFocusRequesters = rememberFullDetailsChipFocusRequesters(details)

    LaunchedEffect(details.id) {
        val chipIndex = lastSelectedChip?.let { chipRowIndex(details, it) }
        val chipRequester = lastSelectedChip?.let { chipFocusRequesters[it] }
        if (chipIndex != null && chipRequester != null) {
            restoreChipFocus(listState, chipIndex, chipRequester)
        } else {
            firstFocusRequester.requestFocus()
        }
    }

    CompositionLocalProvider(LocalFullDetailsFocusOrder provides focusOrder) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 28.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Счётчик живёт внутри билдера: лямбда перезапускается, и внешний счётчик
            // уезжал бы дальше, сдвигая индексы рядов.
            var itemIndex = 0
            fun nextIndex() = itemIndex++

            fullDetailsHeaderSection(nextIndex(), listState, firstFocusRequester, details)

            if (details.hasExternalRatingLinks()) {
                val externalRatingsRowIndex = nextIndex()
                item {
                    FocusableDetailsItem(
                        index = externalRatingsRowIndex,
                        listState = listState,
                        focusable = false,
                    ) {
                        FullExternalRatingsRow(details)
                    }
                }
            }

            if (details.description.isNotBlank()) {
                val descriptionIndex = nextIndex()
                item {
                    FocusableDetailsItem(
                        index = descriptionIndex,
                        listState = listState,
                        onPreviewKeyEvent = scrollWithinItemKeyEvent(scope, listState, descriptionIndex),
                    ) {
                        Text(
                            text = details.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                        )
                    }
                }
            }

            if (details.genres.isNotEmpty()) {
                fullDetailsChipSection(
                    index = nextIndex(),
                    listState = listState,
                    labelRes = Res.string.details_full_genres,
                    chipPrefix = GenreChipPrefix,
                    items = details.genres.map { genre ->
                        FullDetailsChipItem(genre.id, genre.title, genre.id?.let { id -> { onGenreSelected(id) } })
                    },
                    chipFocusRequesters = chipFocusRequesters,
                    onChipSelected = { lastSelectedChip = it },
                )
            }

            details.type?.let { fullDetailsTextSection(nextIndex(), listState, Res.string.details_full_type, it) }
            details.ageRating?.let {
                fullDetailsTextSection(nextIndex(), listState, Res.string.details_full_age_rating, it)
            }
            details.status?.let { fullDetailsTextSection(nextIndex(), listState, Res.string.details_full_status, it) }
            details.year?.let {
                fullDetailsTextSection(nextIndex(), listState, Res.string.details_full_year, it.toString())
            }

            if (details.studios.isNotEmpty()) {
                fullDetailsChipSection(
                    index = nextIndex(),
                    listState = listState,
                    labelRes = Res.string.details_relation_studio,
                    chipPrefix = StudioChipPrefix,
                    items = details.studios.map { studio ->
                        FullDetailsChipItem(
                            studio.id,
                            studio.title,
                            studio.id?.let { id -> { onStudioSelected(id, studio.url) } },
                        )
                    },
                    chipFocusRequesters = chipFocusRequesters,
                    onChipSelected = { lastSelectedChip = it },
                )
            }

            if (details.creators.isNotEmpty()) {
                fullDetailsChipSection(
                    index = nextIndex(),
                    listState = listState,
                    labelRes = Res.string.details_relation_director,
                    chipPrefix = CreatorChipPrefix,
                    items = details.creators.map { creator ->
                        FullDetailsChipItem(
                            creator.id,
                            creator.title,
                            creator.id?.let { id -> { onDirectorSelected(id) } },
                        )
                    },
                    chipFocusRequesters = chipFocusRequesters,
                    onChipSelected = { lastSelectedChip = it },
                )
            }

            episodeProgress?.let {
                fullDetailsTextSection(nextIndex(), listState, Res.string.details_full_episodes_progress, it)
            }
            details.episodes?.nextDateEpochSeconds?.let {
                fullDetailsTextSection(
                    nextIndex(),
                    listState,
                    Res.string.details_full_next_episode,
                    it.formatEpochSeconds(),
                )
            }
        }
    }
}
