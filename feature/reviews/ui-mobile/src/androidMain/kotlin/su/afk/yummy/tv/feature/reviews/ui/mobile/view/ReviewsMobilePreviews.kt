package su.afk.yummy.tv.feature.reviews.ui.mobile.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.reviews.model.ReviewSort
import su.afk.yummy.tv.domain.reviews.model.ReviewStatus
import su.afk.yummy.tv.domain.reviews.model.ReviewVote

@Preview(name = "General feed", showBackground = true)
@Composable
internal fun ReviewMobileCardGeneralPreview() = ScreenPreviewTheme {
    ReviewMobileCard(
        review = previewReview,
        reactions = previewReview.reactions,
        showAnime = true,
        onOpen = {},
        onAuthor = {},
        onVote = {},
    )
}

@Preview(name = "Anime reviews", showBackground = true)
@Composable
internal fun ReviewMobileCardAnimePreview() = ScreenPreviewTheme {
    ReviewMobileCard(
        review = previewReview.copy(status = ReviewStatus.WAITING),
        reactions = previewReview.reactions.copy(vote = ReviewVote.NONE),
        showAnime = false,
        onOpen = {},
        onAuthor = {},
        onVote = {},
    )
}

@Preview(name = "General feed", showBackground = true)
@Composable
private fun ReviewsSortSelectorGeneralPreview() = ScreenPreviewTheme {
    ReviewsSortSelector(
        sorts = listOf(ReviewSort.NEW, ReviewSort.TOP),
        selectedSort = ReviewSort.NEW,
        onSortSelected = {},
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview(name = "Anime reviews", showBackground = true)
@Composable
private fun ReviewsSortSelectorAnimePreview() = ScreenPreviewTheme {
    ReviewsSortSelector(
        sorts = ReviewSort.entries,
        selectedSort = ReviewSort.TOP,
        onSortSelected = {},
        modifier = Modifier.fillMaxWidth(),
    )
}
