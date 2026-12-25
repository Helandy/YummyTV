package su.afk.yummy.tv.core.preferences.interfacemode

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import su.afk.yummy.tv.core.preferences.interface_mode.AppInterfaceMode

class IosAppInterfaceModePreferencesTest {

    @Test
    fun consumePlayerSetupPendingReturnsTrueOnlyOnceAndPersistsAcrossInstances() {
        val suiteName = "IosAppInterfaceModePreferencesTest.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        try {
            val firstInstance = IosAppInterfaceModePreferences(defaults)
            assertTrue(firstInstance.consumePlayerSetupPending())
            assertFalse(firstInstance.consumePlayerSetupPending())

            val secondInstance = IosAppInterfaceModePreferences(defaults)
            assertFalse(secondInstance.consumePlayerSetupPending())
        } finally {
            defaults.removePersistentDomainForName(suiteName)
        }
    }

    @Test
    fun selectedModeDefaultsToMobileAndPersistsSelection() {
        val suiteName = "IosAppInterfaceModePreferencesTest.${NSUUID().UUIDString}"
        val defaults = NSUserDefaults(suiteName = suiteName)
        try {
            val prefs = IosAppInterfaceModePreferences(defaults)
            assertEquals(AppInterfaceMode.MOBILE, prefs.selectedMode)

            prefs.select(AppInterfaceMode.TV)
            assertEquals(AppInterfaceMode.TV, IosAppInterfaceModePreferences(defaults).selectedMode)
        } finally {
            defaults.removePersistentDomainForName(suiteName)
        }
    }
}
