package su.afk.yummy.tv.feature.library.ui.mobile

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.domain.library.model.UnmatchedExternalAnime
import su.afk.yummy.tv.feature.library.LibraryState
import su.afk.yummy.tv.feature.library.model.ListTransferImportSummaryUi
import su.afk.yummy.tv.feature.library.model.ListTransferPreviewUi
import su.afk.yummy.tv.feature.library.model.ListTransferStatusCountUi
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.ui.mobile.transfer.ListTransferMobileScreen

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun LibraryMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        LibraryMobileScreen(LibraryState.State(), emptyFlow()) {}
    }

@Preview(name = "Transfer Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun ListTransferMobileScreenDefaultPreview() = ScreenPreviewTheme {
    ListTransferMobileScreen(
        state = ListTransferState.State(isSignedIn = true),
        effect = emptyFlow(),
        onEvent = {},
    )
}

@Preview(name = "Transfer Loaded", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun ListTransferMobileScreenLoadedPreview() = ScreenPreviewTheme {
    ListTransferMobileScreen(
        state = ListTransferState.State(
            isSignedIn = true,
            importPreview = ListTransferPreviewUi(
                format = ExternalListFormat.MAL_XML,
                totalCount = 148,
                statusCounts = persistentListOf(
                    ListTransferStatusCountUi(UserAnimeList.WATCHING, 12),
                    ListTransferStatusCountUi(UserAnimeList.COMPLETED, 96),
                    ListTransferStatusCountUi(UserAnimeList.PLANNED, 40),
                ),
                ratedCount = 87,
                withWatchedEpisodesCount = 108,
            ),
            importSummary = ListTransferImportSummaryUi(
                addedCount = 42,
                updatedCount = 5,
                skippedExistingCount = 99,
                failedCount = 0,
                unmatched = persistentListOf(
                    UnmatchedExternalAnime(
                        externalId = 59999,
                        title = "Unknown Special OVA",
                        list = UserAnimeList.PLANNED,
                    ),
                ),
            ),
        ),
        effect = emptyFlow(),
        onEvent = {},
    )
}
