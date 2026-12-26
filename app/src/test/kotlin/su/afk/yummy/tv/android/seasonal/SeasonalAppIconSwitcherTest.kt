package su.afk.yummy.tv.android.seasonal

import android.content.Context
import android.content.pm.PackageManager
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.common.coroutines.AppClock
import su.afk.yummy.tv.core.model.seasonal.SeasonalTheme
import su.afk.yummy.tv.core.preferences.settings.SettingsStore

class SeasonalAppIconSwitcherTest {

    private fun createSwitcher(
        initialStates: MutableMap<String, Int>,
        recordedCalls: MutableList<Pair<String, Int>>,
    ): SeasonalAppIconSwitcher = SeasonalAppIconSwitcher(
        context = mockk<Context>(relaxed = true),
        settingsStore = mockk<SettingsStore>(relaxed = true),
        appClock = mockk<AppClock>(relaxed = true),
        scope = CoroutineScope(Dispatchers.Unconfined),
        getComponentState = { alias ->
            initialStates[alias] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        },
        setComponentState = { alias, state ->
            recordedCalls += alias to state
            initialStates[alias] = state
        },
    )

    @Test
    fun switchFromDefaultToNewYear_enablesNewYearBeforeDisablingDefault() {
        val states = mutableMapOf<String, Int>()
        val calls = mutableListOf<Pair<String, Int>>()
        val switcher = createSwitcher(states, calls)

        switcher.apply(SeasonalTheme.NEW_YEAR)

        assertEquals(
            listOf(
                SeasonalAppIconSwitcher.NEW_YEAR_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                SeasonalAppIconSwitcher.DEFAULT_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            ),
            calls,
        )
    }

    @Test
    fun switchFromNewYearToDefault_enablesDefaultBeforeDisablingNewYear() {
        val states = mutableMapOf(
            SeasonalAppIconSwitcher.DEFAULT_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            SeasonalAppIconSwitcher.NEW_YEAR_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        )
        val calls = mutableListOf<Pair<String, Int>>()
        val switcher = createSwitcher(states, calls)

        switcher.apply(SeasonalTheme.NONE)

        assertEquals(
            listOf(
                SeasonalAppIconSwitcher.DEFAULT_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                SeasonalAppIconSwitcher.NEW_YEAR_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            ),
            calls,
        )
    }

    @Test
    fun switchFromHalloweenToNewYear_enablesNewYearBeforeDisablingHalloween() {
        val states = mutableMapOf(
            SeasonalAppIconSwitcher.DEFAULT_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            SeasonalAppIconSwitcher.HALLOWEEN_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        )
        val calls = mutableListOf<Pair<String, Int>>()
        val switcher = createSwitcher(states, calls)

        switcher.apply(SeasonalTheme.NEW_YEAR)

        assertEquals(
            listOf(
                SeasonalAppIconSwitcher.NEW_YEAR_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                SeasonalAppIconSwitcher.HALLOWEEN_ALIAS to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            ),
            calls,
        )
    }

    @Test
    fun applyWhenAlreadyMatchingManifestDefault_makesNoPackageManagerCalls() {
        val states = mutableMapOf<String, Int>()
        val calls = mutableListOf<Pair<String, Int>>()
        val switcher = createSwitcher(states, calls)

        switcher.apply(SeasonalTheme.NONE)

        assertTrue(calls.isEmpty())
    }
}
