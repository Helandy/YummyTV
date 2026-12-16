package su.afk.yummy.tv.feature.settings.model

import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.feature.settings.resources.Res
import su.afk.yummy.tv.feature.settings.resources.settings_update_checking
import su.afk.yummy.tv.feature.settings.resources.settings_update_current
import su.afk.yummy.tv.feature.settings.resources.settings_update_failed
import su.afk.yummy.tv.feature.settings.resources.settings_update_hint

val UpdateCheckStatus.hint: StringResource
    get() = when (this) {
        UpdateCheckStatus.Idle -> Res.string.settings_update_hint
        UpdateCheckStatus.Checking -> Res.string.settings_update_checking
        UpdateCheckStatus.Current -> Res.string.settings_update_current
        UpdateCheckStatus.Error -> Res.string.settings_update_failed
    }
