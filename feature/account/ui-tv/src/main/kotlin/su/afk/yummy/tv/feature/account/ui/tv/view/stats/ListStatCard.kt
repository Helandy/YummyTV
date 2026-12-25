package su.afk.yummy.tv.feature.account.ui.tv.view.stats

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.domain.account.model.UserListWatchStat
import su.afk.yummy.tv.feature.account.ui.common.android.utils.toDurationLabel
import su.afk.yummy.tv.feature.account.ui.tv.view.common.SurfacePanel

@Composable
internal fun ListStatCard(stat: UserListWatchStat) {
    SurfacePanel(modifier = Modifier.width(220.dp)) {
        Text(
            text = stat.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stat.seconds.toDurationLabel(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
