package su.afk.yummy.tv.core.designsystem.skeleton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

@Composable
actual fun rememberPowerSaveMode(): State<Boolean> = remember { mutableStateOf(false) }
