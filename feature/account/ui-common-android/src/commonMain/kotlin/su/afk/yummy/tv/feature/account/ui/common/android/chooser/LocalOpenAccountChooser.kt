package su.afk.yummy.tv.feature.account.ui.common.android.chooser

import androidx.compose.runtime.staticCompositionLocalOf

/** Открывает экран или шторку выбора и переключения сохранённых аккаунтов. */
val LocalOpenAccountChooser = staticCompositionLocalOf<(() -> Unit)?> { null }
