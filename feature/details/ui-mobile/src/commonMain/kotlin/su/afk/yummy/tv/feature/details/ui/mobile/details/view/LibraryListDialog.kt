package su.afk.yummy.tv.feature.details.ui.mobile.details.view

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.feature.details.ui.mobile.details.model.MobilePickerItem
import su.afk.yummy.tv.feature.details.ui.mobile.details.utils.label
import su.afk.yummy.tv.feature.details.resources.Res
import su.afk.yummy.tv.feature.details.resources.details_library_picker_title
import su.afk.yummy.tv.feature.details.utils.statusColor
import su.afk.yummy.tv.feature.details.utils.statusIcon

@Composable
internal fun LibraryListDialog(
    onSelected: (UserAnimeList) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(
        UserAnimeList.WATCHING,
        UserAnimeList.PLANNED,
        UserAnimeList.COMPLETED,
        UserAnimeList.POSTPONED,
        UserAnimeList.DROPPED,
    )
    MobilePickerBottomSheet(
        title = stringResource(Res.string.details_library_picker_title),
        onDismiss = onDismiss,
    ) {
        MobilePickerItems(
            animateCloseOnClick = true,
            items = options.map { option ->
                MobilePickerItem(
                    key = option.name,
                    title = option.label(),
                    color = option.statusColor(),
                    icon = option.statusIcon(),
                    onClick = { onSelected(option) },
                )
            },
        )
    }
}
