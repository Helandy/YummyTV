package su.afk.yummy.tv.feature.library.utils

import androidx.compose.runtime.Composable

/** Удерживает экран включённым на время долгого импорта или экспорта списка аниме. */
@Composable
expect fun KeepTransferScreenOnEffect(keepScreenOn: Boolean)
