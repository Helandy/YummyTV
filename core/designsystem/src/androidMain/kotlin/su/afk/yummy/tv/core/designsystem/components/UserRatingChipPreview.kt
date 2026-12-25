package su.afk.yummy.tv.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import su.afk.yummy.tv.core.designsystem.preview.ScreenPreviewTheme

@Preview(showBackground = true, backgroundColor = 0xFF8A3B4A)
@Composable
private fun UserRatingChipPreview() {
    ScreenPreviewTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UserRatingChip(rating = 3, textStyle = MaterialTheme.typography.titleMedium)
            UserRatingChip(rating = 7, textStyle = MaterialTheme.typography.titleMedium)
            UserRatingChip(rating = 10, textStyle = MaterialTheme.typography.titleMedium)
        }
    }
}
