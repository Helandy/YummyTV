package su.afk.yummy.tv.core.featuretoggle

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import su.afk.yummy.tv.core.featuretoggle.api.FeatureFlag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DelegatingFeatureToggleProviderTest {

    private val boolFlag = FeatureFlag.BooleanFlag(key = "bool_key", defaultValue = false)
    private val stringFlag = FeatureFlag.StringFlag(key = "str_key", defaultValue = "default")

    @Test
    fun returnsDefaultsUntilInitialized() {
        val state = FeatureToggleState()
        val backend = FakeFeatureToggleBackend(
            booleans = mapOf("bool_key" to true),
            strings = mapOf("str_key" to "remote"),
        )
        val provider = DelegatingFeatureToggleProvider(backend, state)

        assertFalse(provider.isEnabled(boolFlag))
        assertEquals("default", provider.getString(stringFlag))

        state.markInitialized()
        assertTrue(provider.isEnabled(boolFlag))
        assertEquals("remote", provider.getString(stringFlag))
    }

    @Test
    fun fallsBackToDefaultWhenBackendThrows() {
        val state = FeatureToggleState().apply { markInitialized() }
        val backend = object : FeatureToggleBackend {
            override fun getBoolean(
                key: String,
                defaultValue: Boolean,
            ): Boolean = error("boom")
            override fun getString(
                key: String,
                defaultValue: String,
            ): String = error("boom")
        }
        val provider = DelegatingFeatureToggleProvider(backend, state)

        assertFalse(provider.isEnabled(boolFlag))
        assertEquals("default", provider.getString(stringFlag))
    }

    @Test
    fun notifiesObserverOnConfigActivation() = runTest {
        val state = FeatureToggleState()
        assertEquals(0L, state.currentActivationId)

        state.notifyConfigActivated()
        assertEquals(1L, state.currentActivationId)
        assertEquals(1L, state.updates.first())
    }

    private class FakeFeatureToggleBackend(
        private val booleans: Map<String, Boolean> = emptyMap(),
        private val strings: Map<String, String> = emptyMap(),
    ) : FeatureToggleBackend {
        override fun getBoolean(
            key: String,
            defaultValue: Boolean,
        ): Boolean = booleans[key] ?: defaultValue

        override fun getString(
            key: String,
            defaultValue: String,
        ): String = strings[key] ?: defaultValue
    }
}
