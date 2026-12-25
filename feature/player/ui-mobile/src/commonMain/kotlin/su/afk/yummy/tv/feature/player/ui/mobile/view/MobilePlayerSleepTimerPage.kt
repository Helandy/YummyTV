package su.afk.yummy.tv.feature.player.ui.mobile.view

import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_sleep_hour
import su.afk.yummy.tv.feature.player.resources.player_sleep_minutes
import su.afk.yummy.tv.feature.player.resources.player_sleep_off
import su.afk.yummy.tv.feature.player.resources.player_sleep_title

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import su.afk.yummy.tv.feature.player.ui.common.android.PlayerSleepTimerOptions

/** Страница «Автовыключение»: «Отключено» и список интервалов; активный — отмечен галочкой. */
@Composable
internal fun MobilePlayerSleepTimerPage(
    selectedMinutes: Int,
    onSelected: (Int) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        MobilePlayerMenuPageHeader(title = stringResource(Res.string.player_sleep_title), onBack = onBack)
        MobilePlayerMenuRow(
            label = stringResource(Res.string.player_sleep_off),
            trailing = MobilePlayerMenuRowTrailing.Choice(selectedMinutes == 0),
            onClick = {
                onSelected(0)
                onBack()
            },
        )
        PlayerSleepTimerOptions.minutes.forEach { minutes ->
            MobilePlayerMenuRow(
                label = sleepTimerLabel(minutes),
                trailing = MobilePlayerMenuRowTrailing.Choice(selectedMinutes == minutes),
                onClick = {
                    onSelected(minutes)
                    onBack()
                },
            )
        }
    }
}

@Composable
internal fun sleepTimerLabel(minutes: Int): String =
    if (minutes == 60) {
        stringResource(Res.string.player_sleep_hour)
    } else {
        stringResource(Res.string.player_sleep_minutes, minutes)
    }
