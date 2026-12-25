package su.afk.yummy.tv.feature.library.ui.tv.transfer

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.dimensions.TvScreenPadding
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.focus.requestFocusUntilTimeout
import su.afk.yummy.tv.core.designsystem.locals.LocalPreferredContentFocusRequester
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.library.model.ExternalListFormat
import su.afk.yummy.tv.feature.library.model.ListTransferExportSummaryUi
import su.afk.yummy.tv.feature.library.model.ListTransferPreviewUi
import su.afk.yummy.tv.feature.library.model.ListTransferStatusCountUi
import su.afk.yummy.tv.feature.library.resources.Res
import su.afk.yummy.tv.feature.library.resources.library_transfer_account_guest
import su.afk.yummy.tv.feature.library.resources.library_transfer_account_signed_in
import su.afk.yummy.tv.feature.library.resources.library_transfer_subtitle
import su.afk.yummy.tv.feature.library.resources.library_transfer_title
import su.afk.yummy.tv.feature.library.transfer.ListTransferState
import su.afk.yummy.tv.feature.library.ui.tv.transfer.view.ListTransferTvEffects
import su.afk.yummy.tv.feature.library.ui.tv.transfer.view.ListTransferTvErrorBanner
import su.afk.yummy.tv.feature.library.ui.tv.transfer.view.ListTransferTvExitImportDialog
import su.afk.yummy.tv.feature.library.ui.tv.transfer.view.ListTransferTvExportSection
import su.afk.yummy.tv.feature.library.ui.tv.transfer.view.ListTransferTvImportSection
import su.afk.yummy.tv.feature.library.utils.KeepTransferScreenOnEffect

@Preview(
    name = "Default (TV 960x540dp)",
    device = "spec:width=960dp,height=540dp,dpi=320",
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun ListTransferTvScreenDefaultPreview() = ScreenPreviewTheme {
    ListTransferTvScreen(
        state = ListTransferState.State(isSignedIn = true),
        effect = emptyFlow(),
        onEvent = {},
    )
}

@Preview(
    name = "PreviewAndExported",
    device = "spec:width=960dp,height=540dp,dpi=320",
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun ListTransferTvScreenLoadedPreview() = ScreenPreviewTheme {
    ListTransferTvScreen(
        state = ListTransferState.State(
            isSignedIn = true,
            importPreview = ListTransferPreviewUi(
                format = ExternalListFormat.SHIKIMORI_JSON,
                totalCount = 210,
                statusCounts = persistentListOf(
                    ListTransferStatusCountUi(UserAnimeList.WATCHING, 8),
                    ListTransferStatusCountUi(UserAnimeList.COMPLETED, 160),
                    ListTransferStatusCountUi(UserAnimeList.PLANNED, 42),
                ),
                ratedCount = 134,
                withWatchedEpisodesCount = 168,
            ),
            exportSummary = ListTransferExportSummaryUi(
                format = ExternalListFormat.MAL_XML,
                exportedCount = 204,
                skippedWithoutExternalIdCount = 2,
                skippedFavoriteOnlyCount = 5,
            ),
        ),
        effect = emptyFlow(),
        onEvent = {},
    )
}

@Composable
fun ListTransferTvScreen(
    state: ListTransferState.State,
    effect: Flow<ListTransferState.Effect>,
    onEvent: (ListTransferState.Event) -> Unit,
) {
    ListTransferTvEffects(effect = effect, onEvent = onEvent)
    KeepTransferScreenOnEffect(keepScreenOn = state.keepScreenOn)
    BackHandler { onEvent(ListTransferState.Event.BackClicked) }

    if (state.showExitImportDialog) {
        ListTransferTvExitImportDialog(
            onContinue = { onEvent(ListTransferState.Event.DismissExitImportDialog) },
            onConfirmExit = { onEvent(ListTransferState.Event.ConfirmExitImportClicked) },
        )
    }

    val initialFocusRequester = remember { FocusRequester() }
    val registerPreferredContentFocusRequester = LocalPreferredContentFocusRequester.current
    DisposableEffect(initialFocusRequester, registerPreferredContentFocusRequester) {
        registerPreferredContentFocusRequester?.invoke(initialFocusRequester)
        onDispose { registerPreferredContentFocusRequester?.invoke(null) }
    }
    LaunchedEffect(Unit) {
        requestFocusUntilTimeout(initialFocusRequester)
    }

    val colors = MaterialTheme.colorScheme
    val errorContextText = state.errorContext?.asString()
    val errorText = state.errorMessage?.asString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = TvScreenPadding.Horizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.library_transfer_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.library_transfer_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(
                    if (state.isSignedIn) {
                        Res.string.library_transfer_account_signed_in
                    } else {
                        Res.string.library_transfer_account_guest
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(colors.surfaceContainer, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        if (errorText != null) {
            ListTransferTvErrorBanner(
                title = errorContextText?.takeIf { it != errorText },
                message = errorText,
                onRetry = if (state.canRetry && !state.isBusy) {
                    { onEvent(ListTransferState.Event.RetryLastActionClicked) }
                } else {
                    null
                },
                onDismiss = { onEvent(ListTransferState.Event.DismissError) },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.Top,
        ) {
            ListTransferTvImportSection(
                state = state,
                initialFocusRequester = initialFocusRequester,
                onEvent = onEvent,
                modifier = Modifier.weight(1.1f),
            )
            ListTransferTvExportSection(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.weight(0.9f),
            )
        }
    }
}
