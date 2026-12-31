package su.afk.yummy.tv.feature.details.ui.tv.full.view.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.model.anime.AnimeDetails
import su.afk.yummy.tv.feature.details.ui.tv.full.view.FocusableDetailsItem
import su.afk.yummy.tv.feature.details.ui.tv.full.view.FullDetailsChip
import su.afk.yummy.tv.feature.details.ui.tv.full.view.FullDetailsRow
import su.afk.yummy.tv.feature.details.ui.tv.full.view.FullDetailsTextRow
import su.afk.yummy.tv.feature.details.ui.tv.full.view.FullRatingRow

internal const val GenreChipPrefix = "genre:"
internal const val StudioChipPrefix = "studio:"
internal const val CreatorChipPrefix = "creator:"

@Composable
internal fun rememberFullDetailsChipFocusRequesters(details: AnimeDetails): Map<String, FocusRequester> =
    remember(details.genres, details.studios, details.creators) {
        buildMap {
            details.genres.forEach { g -> g.id?.let { put("$GenreChipPrefix$it", FocusRequester()) } }
            details.studios.forEach { st -> st.id?.let { put("$StudioChipPrefix$it", FocusRequester()) } }
            details.creators.forEach { c -> c.id?.let { put("$CreatorChipPrefix$it", FocusRequester()) } }
        }
    }

internal fun LazyListScope.fullDetailsHeaderSection(
    index: Int,
    listState: LazyListState,
    firstFocusRequester: FocusRequester,
    details: AnimeDetails,
) {
    item {
        FocusableDetailsItem(
            index = index,
            listState = listState,
            firstFocusRequester = firstFocusRequester,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FullRatingRow(details)
                Text(
                    text = details.title,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (details.otherTitles.isNotEmpty()) {
                    Text(
                        text = details.otherTitles.joinToString(" | "),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

internal data class FullDetailsChipItem(
    val id: Int?,
    val title: String,
    val onClick: (() -> Unit)?,
)

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.fullDetailsChipSection(
    index: Int,
    listState: LazyListState,
    labelRes: StringResource,
    chipPrefix: String,
    items: List<FullDetailsChipItem>,
    chipFocusRequesters: Map<String, FocusRequester>,
    onChipSelected: (String) -> Unit,
) {
    item {
        FocusableDetailsItem(
            index = index,
            listState = listState,
            focusable = false,
        ) {
            FullDetailsRow(label = stringResource(labelRes)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { entry ->
                        val chipKey = entry.id?.let { "$chipPrefix$it" }
                        FullDetailsChip(
                            label = entry.title,
                            onClick = entry.onClick?.let { action ->
                                {
                                    chipKey?.let(onChipSelected)
                                    action()
                                }
                            },
                            modifier = chipKey?.let { chipFocusRequesters[it] }
                                ?.let { Modifier.focusRequester(it) }
                                ?: Modifier,
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.fullDetailsTextSection(
    index: Int,
    listState: LazyListState,
    labelRes: StringResource,
    value: String,
) {
    item {
        FocusableDetailsItem(index = index, listState = listState) {
            FullDetailsTextRow(stringResource(labelRes), value)
        }
    }
}
