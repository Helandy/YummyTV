package su.afk.yummy.tv.feature.account.common.chooser

import androidx.compose.runtime.staticCompositionLocalOf

/** Открывает экран или шторку выбора и переключения сохранённых аккаунтов. */
val LocalOpenAccountChooser = staticCompositionLocalOf<(() -> Unit)?> { null }
