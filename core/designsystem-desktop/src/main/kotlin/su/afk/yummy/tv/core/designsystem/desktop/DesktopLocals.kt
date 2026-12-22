package su.afk.yummy.tv.core.designsystem.desktop

import androidx.compose.runtime.compositionLocalOf

/** Ширина постера карточки на экранах Desktop (в `dp`). */
val LocalDesktopCardSize = compositionLocalOf { 156 }

/** Признак широкого окна Desktop для адаптивной двухколоночной вёрстки экранов. */
val LocalDesktopWideWindow = compositionLocalOf { true }
