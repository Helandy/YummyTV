package su.afk.yummy.tv.feature.posts.ui.tv.details

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.error.asString
import su.afk.yummy.tv.core.designsystem.mvi.collectAsEffect
import su.afk.yummy.tv.core.designsystem.tv.TvLoadingScreen
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.posts.details.PostDetailsState
import su.afk.yummy.tv.feature.posts.resources.Res
import su.afk.yummy.tv.feature.posts.resources.posts_error
import su.afk.yummy.tv.feature.posts.ui.tv.details.view.PostDetailsTvBody

@Composable
fun PostDetailsTvScreen(
    state: PostDetailsState.State,
    effect: Flow<PostDetailsState.Effect>,
    onEvent: (PostDetailsState.Event) -> Unit,
) {
    val context = LocalContext.current
    effect.collectAsEffect {
        if (it is PostDetailsState.Effect.ShowToast) {
            Toast.makeText(context, it.message.effectText(), Toast.LENGTH_LONG).show()
        }
    }
    when {
        state.loading -> TvLoadingScreen()

        state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TvStateMessage(
                title = state.error?.asString()?.takeIf { it.isNotBlank() }
                    ?: stringResource(Res.string.posts_error),
                icon = Icons.Filled.Warning,
                onRetry = { onEvent(PostDetailsState.Event.RetrySelected) },
            )
        }

        state.details != null -> PostDetailsTvBody(
            details = state.details ?: return,
            voting = state.voting,
            onEvent = onEvent,
        )
    }
}
