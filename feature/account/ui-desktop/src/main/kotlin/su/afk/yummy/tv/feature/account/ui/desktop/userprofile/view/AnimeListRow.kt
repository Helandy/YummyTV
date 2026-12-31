package su.afk.yummy.tv.feature.account.ui.desktop.userprofile.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import su.afk.yummy.tv.domain.account.model.UserAnimeListItem

@Composable
internal fun AnimeListRow(
    item: UserAnimeListItem,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item.posterUrl?.let {
            AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(58.dp, 82.dp))
        }
        Column {
            Text(item.title, style = MaterialTheme.typography.titleMedium)
            Text(
                listOfNotNull(
                    item.year?.toString(),
                    item.rating?.let {
                        "★ $it"
                    },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
