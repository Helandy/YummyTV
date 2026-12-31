package su.afk.yummy.tv.feature.schedule.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.focus.TvStatePlaceholder
import su.afk.yummy.tv.core.designsystem.focus.rememberTvStateFocusHandoff
import su.afk.yummy.tv.core.designsystem.focus.tvFocusablePlaceholder
import su.afk.yummy.tv.core.designsystem.focus.tvStateFocusTracking
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.text.UiText
import su.afk.yummy.tv.feature.schedule.ScheduleState
import su.afk.yummy.tv.feature.schedule.resources.Res
import su.afk.yummy.tv.feature.schedule.resources.schedule_empty
import su.afk.yummy.tv.feature.schedule.ui.tv.view.ScheduleLoadingState
import su.afk.yummy.tv.feature.schedule.ui.tv.view.ScheduleTimeline
import java.io.IOException

@Preview(
    name = "Default",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun ScheduleTvScreenDefaultPreview() = ScreenPreviewTheme {
    ScheduleTvScreen(ScheduleState.State(isLoading = false), emptyFlow()) {}
}

@Composable
@Preview(
    name = "Loading",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
private fun ScheduleTvScreenLoadingPreview() = ScreenPreviewTheme {
    ScheduleTvScreen(ScheduleState.State(isLoading = true), emptyFlow()) {}
}

@Preview(
    name = "Error",
    device = "spec:width=1920dp,height=1080dp,dpi=160",
    uiMode = android.content.res.Configuration.UI_MODE_TYPE_TELEVISION,
    showBackground = true,
)
@Composable
private fun ScheduleTvScreenErrorPreview() = ScreenPreviewTheme {
    ScheduleTvScreen(
        ScheduleState.State(
            isLoading = false,
            error = UiText.Failure(IOException()),
        ),
        emptyFlow(),
    ) {}
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ScheduleTvScreen(
    state: ScheduleState.State,
    effect: Flow<ScheduleState.Effect>,
    onEvent: (ScheduleState.Event) -> Unit,
) {
    val focusHandoff = rememberTvStateFocusHandoff(
        placeholder = when {
            state.isLoading -> TvStatePlaceholder.Loading
            state.error != null -> TvStatePlaceholder.Error
            else -> null
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.isLoading -> ScheduleLoadingState(
                modifier = Modifier.tvFocusablePlaceholder(focusHandoff),
            )

            state.error != null -> TvStateMessage(
                title = state.error?.asString().orEmpty(),
                modifier = Modifier.tvStateFocusTracking(focusHandoff, TvStatePlaceholder.Error),
                icon = Icons.Filled.Warning,
                onRetry = { onEvent(ScheduleState.Event.RetrySelected) },
                retryFocusRequester = focusHandoff.placeholderFocusRequester,
            )

            !state.onlyInLibrary && state.tvSchedule.dayGroups.isEmpty() -> TvStateMessage(
                title = stringResource(Res.string.schedule_empty),
                icon = Icons.Filled.DateRange,
            )

            else -> ScheduleTimeline(
                schedule = state.tvSchedule,
                onlyInLibrary = state.onlyInLibrary,
                requestInitialFocus = focusHandoff.shouldFocusContent,
                onInitialFocusHandled = focusHandoff::onContentFocused,
                onEvent = onEvent,
            )
        }
    }
}
