package su.afk.yummy.tv.core.designsystem.skeleton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

/** Включён ли системный режим энергосбережения (Battery Saver / Low Power Mode). */
@Composable
expect fun rememberPowerSaveMode(): State<Boolean>
