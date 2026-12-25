package su.afk.yummy.tv.feature.home.ui.tv.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource as androidStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.R as CoreR
import su.afk.yummy.tv.core.designsystem.tv.TvStateMessage
import su.afk.yummy.tv.feature.home.resources.Res
import su.afk.yummy.tv.feature.home.resources.home_error_status_hint
import su.afk.yummy.tv.feature.home.resources.home_error_status_url
import su.afk.yummy.tv.feature.home.resources.home_error_title
@Composable
internal fun HomeError(
    message: String,
    onRetry: () -> Unit,
    retryFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TvStateMessage(
            title = stringResource(Res.string.home_error_title),
            description = message,
            icon = Icons.Filled.Warning,
            retryLabel = androidStringResource(CoreR.string.common_retry),
            onRetry = onRetry,
            retryFocusRequester = retryFocusRequester,
            fillMaxSize = false,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                Res.string.home_error_status_hint,
                stringResource(Res.string.home_error_status_url),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
