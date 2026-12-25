package su.afk.yummy.tv.core.designsystem.platform

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

@OptIn(ExperimentalComposeUiApi::class)
actual fun Modifier.platformTestTagsAsResourceId(): Modifier =
    semantics { testTagsAsResourceId = true }
