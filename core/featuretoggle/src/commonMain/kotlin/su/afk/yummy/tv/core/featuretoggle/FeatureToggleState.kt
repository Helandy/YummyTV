package su.afk.yummy.tv.core.featuretoggle

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import su.afk.yummy.tv.core.featuretoggle.api.FeatureToggleUpdateObserver
import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

@OptIn(ExperimentalAtomicApi::class)
internal class FeatureToggleState : FeatureToggleUpdateObserver {

    @Volatile
    private var initialized: Boolean = false
    private val activationId = AtomicLong(0L)
    private val updateEvents = MutableSharedFlow<Long>(
        replay = 1,
        extraBufferCapacity = 1,
    )

    val isInitialized: Boolean
        get() = initialized

    override val currentActivationId: Long
        get() = activationId.load()

    override val updates: Flow<Long> = updateEvents.asSharedFlow()

    fun markInitialized() {
        initialized = true
    }

    fun markNotInitialized() {
        initialized = false
    }

    fun notifyConfigActivated() {
        updateEvents.tryEmit(activationId.incrementAndFetch())
    }
}
