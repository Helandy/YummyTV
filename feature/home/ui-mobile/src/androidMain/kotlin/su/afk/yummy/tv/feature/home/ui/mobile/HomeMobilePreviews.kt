package su.afk.yummy.tv.feature.home.ui.mobile

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.emptyFlow
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.home.HomeState
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_load_error
import su.afk.yummy.tv.feature.home.ui.mobile.view.HomeQuickActionsSection

@Preview(name = "Default", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun HomeMobileScreenDefaultPreview() =
    ScreenPreviewTheme {
        HomeMobileScreen(
            HomeState.State(isLoading = false, isContinueWatchingLoaded = true),
            emptyFlow(),
        ) {}
    }

@Composable
@Preview(name = "Loading", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
private fun HomeMobileScreenLoadingPreview() = ScreenPreviewTheme {
    HomeMobileScreen(HomeState.State(isLoading = true), emptyFlow()) {}
}

@Preview(name = "Error", device = "spec:width=412dp,height=915dp,dpi=420", showBackground = true)
@Composable
private fun HomeMobileScreenErrorPreview() = ScreenPreviewTheme {
    HomeMobileScreen(
        HomeState.State(
            isLoading = false,
            isContinueWatchingLoaded = true,
            error = UiText.ComposeRes(Res.string.home_load_error),
        ),
        emptyFlow(),
    ) {}
}

@Preview(name = "Schedule and reviews", showBackground = true)
@Composable
private fun HomeQuickActionsSectionPreview() = ScreenPreviewTheme {
    HomeQuickActionsSection(
        title = "Ещё",
        scheduleTitle = "Расписание",
        reviewsTitle = "Рецензии",
        onScheduleClick = {},
        onReviewsClick = {},
    )
}
