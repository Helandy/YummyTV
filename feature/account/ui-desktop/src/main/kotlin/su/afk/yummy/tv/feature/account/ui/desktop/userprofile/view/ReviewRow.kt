package su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserReviewSummary
import su.afk.yummy.tv.feature.account.resources.Res
import su.afk.yummy.tv.feature.account.resources.user_profile_review

@Composable
internal fun ReviewRow(
    item: UserReviewSummary,
    onClick: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(item.animeTitle, style = MaterialTheme.typography.titleMedium)
        Text(item.textPreview, maxLines = 3)
        Text(
            "${stringResource(Res.string.user_profile_review)} · ${item.likes} / ${item.dislikes}",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
