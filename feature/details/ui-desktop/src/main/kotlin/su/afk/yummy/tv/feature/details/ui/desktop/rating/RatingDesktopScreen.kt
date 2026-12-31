package su.afk.yummy.tv.feature.details.ui.desktop.rating

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.core.designsystem.desktop.BaseDesktopScreen
import su.afk.yummy.tv.core.designsystem.desktop.DesktopIcons
import su.afk.yummy.tv.core.designsystem.desktop.desktop_back
import su.afk.yummy.tv.core.designsystem.desktop.desktop_error
import su.afk.yummy.tv.core.designsystem.desktop.rating_count
import su.afk.yummy.tv.core.designsystem.desktop.rating_personal
import su.afk.yummy.tv.core.model.text.effectText
import su.afk.yummy.tv.feature.details.rating.RatingState
import su.afk.yummy.tv.feature.details.resources.details_rating_button
import su.afk.yummy.tv.feature.details.resources.details_rating_delete
import su.afk.yummy.tv.core.designsystem.desktop.Res as DesktopRes

@Composable
fun RatingDesktopScreen(
    state: RatingState.State,
    effect: Flow<RatingState.Effect>,
    onEvent: (RatingState.Event) -> Unit,
) {
    var notice by androidx.compose.runtime.remember { mutableStateOf<String?>(null) }
    LaunchedEffect(effect) {
        effect.collect { action ->
            when (action) {
                is RatingState.Effect.ShowToast -> notice = action.message.effectText()
            }
        }
    }
    BaseDesktopScreen(
        isLoading = state.isLoading,
        isEmpty = false,
        error = if (state.error != null) stringResource(DesktopRes.string.desktop_error) else null,
        onRetry = { onEvent(RatingState.Event.RetrySelected) },
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = {
                    onEvent(RatingState.Event.BackSelected)
                }, modifier = Modifier.testTag("ratingBack")) {
                    androidx.compose.material3.Icon(DesktopIcons.Back, contentDescription = null)
                    Text(stringResource(DesktopRes.string.desktop_back))
                }
                Column {
                    Text(
                        stringResource(su.afk.yummy.tv.feature.details.resources.Res.string.details_rating_button),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    notice?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("ratingNotice"))
                    }
                }
            }
        },
    ) {
        if (state.isLoading) {
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            val average = state.ratingSummary.distribution
                .sumOf { it.rating.toDouble() * it.count } /
                state.ratingSummary.distribution.sumOf { it.count }.coerceAtLeast(1)
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "%.2f / 10".format(average),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(
                        DesktopRes.string.rating_count,
                        state.ratingSummary.distribution.sumOf {
                            it.count
                        },
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (rating in 1..10) {
                        val onClick = { onEvent(RatingState.Event.RatingSelected(rating)) }
                        if (state.selectedUserRating == rating) {
                            Button(onClick = onClick, modifier = Modifier.testTag("rating_$rating")) { Text("$rating") }
                        } else {
                            OutlinedButton(onClick = onClick, modifier = Modifier.testTag("rating_$rating")) {
                                Text("$rating")
                            }
                        }
                    }
                }
                Text(
                    stringResource(DesktopRes.string.rating_personal, state.selectedUserRating?.toString() ?: "—"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.selectedUserRating != null) {
                    TextButton(onClick = {
                        onEvent(RatingState.Event.RatingDeleted)
                    }, modifier = Modifier.testTag("deleteRating")) {
                        Text(stringResource(su.afk.yummy.tv.feature.details.resources.Res.string.details_rating_delete))
                    }
                }
                state.ratingSummary.distribution.sortedBy { it.rating }.forEach { bucket ->
                    Text("${bucket.rating}: ${bucket.count}")
                }
            }
        }
    }
}
