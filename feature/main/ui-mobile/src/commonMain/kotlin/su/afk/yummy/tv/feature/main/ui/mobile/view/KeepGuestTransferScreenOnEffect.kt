package su.afk.yummy.tv.feature.main.ui.mobile.view

import androidx.compose.runtime.Composable

/** Удерживает экран включённым во время активного переноса гостевых данных. */
@Composable
internal expect fun KeepGuestTransferScreenOnEffect(keepScreenOn: Boolean)
