package su.afk.yummy.tv.core.preferences.interfacemode

import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceModePreferences

internal class IosAppInterfaceModePreferences(
    private val userDefaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : AppInterfaceModePreferences {

    override val selectedMode: AppInterfaceMode
        get() = userDefaults.stringForKey(SELECTED_MODE_KEY)?.let { value ->
            runCatching { AppInterfaceMode.valueOf(value) }.getOrNull()
        } ?: AppInterfaceMode.MOBILE

    override fun select(mode: AppInterfaceMode) {
        userDefaults.setObject(mode.name, forKey = SELECTED_MODE_KEY)
    }

    override fun consumePlayerSetupPending(): Boolean {
        if (userDefaults.boolForKey(PLAYER_SETUP_SHOWN_KEY)) return false
        userDefaults.setBool(true, forKey = PLAYER_SETUP_SHOWN_KEY)
        return true
    }

    private companion object {
        const val SELECTED_MODE_KEY = "app_interface_mode_selected_mode"
        const val PLAYER_SETUP_SHOWN_KEY = "app_interface_mode_player_setup_shown"
    }
}
