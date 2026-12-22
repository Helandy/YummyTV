package su.afk.yummy.tv.feature.details.ui.mobile.rating

import su.afk.yummy.tv.core.model.text.effectText
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.mobileContentMaxWidth
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileStateContent
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.details.ui.mobile.rating.view.MobileListStats
import su.afk.yummy.tv.feature.details.ui.mobile.rating.view.MobileRatingDistribution
import su.afk.yummy.tv.feature.details.ui.mobile.rating.view.MobileRatingOverview
import su.afk.yummy.tv.feature.details.ui.mobile.rating.view.MobileRatingPicker
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_load_error
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_rating_delete
import su.afk.yummy.tv.feature.details.rating.RatingState

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun RatingMobileScreenDefaultPreview() = ScreenPreviewTheme {
    RatingMobileScreen(RatingState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun RatingMobileScreenLoadingPreview() = ScreenPreviewTheme {
    RatingMobileScreen(RatingState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun RatingMobileScreenErrorPreview() = ScreenPreviewTheme {
    RatingMobileScreen(
        RatingState.State(isLoading = false, error = UiText.ComposeRes(Res.string.details_load_error)),
        emptyFlow()
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun RatingMobileScreen(
    state: RatingState.State,
    effect: Flow<RatingState.Effect>,
    onEvent: (RatingState.Event) -> Unit,
) {
    val context = LocalContext.current

    effect.collectAsEffect { event ->
        when (event) {
            is RatingState.Effect.ShowToast ->
                Toast.makeText(context, event.message.effectText(), Toast.LENGTH_SHORT).show()
        }
    }

    BaseScreen(
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.details_rating_button),
                onBack = { onEvent(RatingState.Event.BackSelected) },
            )
        },
    ) {
        MobileStateContent(
            isLoading = state.isLoading,
            error = state.error?.asString(),
            onRetry = { onEvent(RatingState.Event.RetrySelected) },
        ) {
            LazyColumn(
                modifier = Modifier
                    .mobileContentMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    MobileRatingOverview(
                        ratingSummary = state.ratingSummary,
                        selectedUserRating = state.selectedUserRating
                            ?: state.ratingSummary.userRating,
                    )
                }
                item {
                    MobileRatingPicker(
                        selectedRating = state.selectedUserRating ?: state.ratingSummary.userRating,
                        onRatingSelected = { rating ->
                            onEvent(
                                RatingState.Event.RatingSelected(
                                    rating
                                )
                            )
                        },
                    )
                }
                if (state.selectedUserRating != null || state.ratingSummary.userRating != null) {
                    item {
                        Button(
                            onClick = { onEvent(RatingState.Event.RatingDeleted) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(Res.string.details_rating_delete))
                        }
                    }
                }
                item {
                    MobileRatingDistribution(distribution = state.ratingSummary.distribution)
                }
                item {
                    MobileListStats(listStats = state.listStats)
                }
            }
        }
    }
}
