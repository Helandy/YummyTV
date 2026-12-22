package su.afk.yummy.tv.feature.posts.ui.mobile.details

import android.widget.Toast
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.baseScreen.BaseScreen
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mobile.bar.MobileTopBar
import su.afk.yummy.tv.core.designsystem.mobile.layout.isInListDetailPane
import su.afk.yummy.tv.core.designsystem.mobile.state.MobileStateContent
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.posts.details.PostDetailsState
import su.afk.yummy.tv.feature.posts.ui.mobile.view.PostDetailsBody
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_empty
import su.afk.yummy.tv.feature.posts.resources.posts_error
import su.afk.yummy.tv.feature.posts.resources.posts_publication

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailsMobileScreen(
    state: PostDetailsState.State,
    effect: Flow<PostDetailsState.Effect>,
    onEvent: (PostDetailsState.Event) -> Unit,
) {
    val context = LocalContext.current
    effect.collectAsEffect {
        if (it is PostDetailsState.Effect.ShowToast) {
            Toast.makeText(
                context,
                it.message.effectText(),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    BaseScreen(
        contentModifier = Modifier.navigationBarsPadding(),
        isScroll = false,
        customTopBar = {
            MobileTopBar(
                title = stringResource(Res.string.posts_publication),
                onBack = { onEvent(PostDetailsState.Event.BackSelected) }.takeUnless { isInListDetailPane() },
            )
        },
    ) {
        MobileStateContent(
            isLoading = state.loading,
            error = state.error?.asString()?.takeIf { it.isNotBlank() }
                ?: if (state.error != null) stringResource(Res.string.posts_error) else null,
            onRetry = { onEvent(PostDetailsState.Event.RetrySelected) },
            empty = !state.loading && state.error == null && state.details == null,
            emptyText = stringResource(Res.string.posts_empty),
        ) {
            PostDetailsBody(
                details = requireNotNull(state.details),
                voting = state.voting,
                onEvent = onEvent,
                onImageClick = { onEvent(PostDetailsState.Event.ImageSelected(it)) },
            )
        }
    }
}
