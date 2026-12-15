package su.afk.yummy.tv.feature.settings.model

import su.afk.yummy.tv.feature.settings.presentation.R

enum class UpdateCheckStatus(val hint: Int) {
    Idle(R.string.settings_update_hint),
    Checking(R.string.settings_update_checking),
    Current(R.string.settings_update_current),
    Error(R.string.settings_update_failed),
}
