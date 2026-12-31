package su.afk.yummy.tv.core.analytics.backend

import su.afk.yummy.tv.core.analytics.api.DiagnosticLogSink
import su.afk.yummy.tv.core.analytics.api.PersistedLogTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportingAnalyticsTrackerTest {

    @Test
    fun ignoresEventsBeforeActivationAndBlankNames() {
        val backend = FakeAnalyticsBackend()
        val state = AnalyticsActivationState()
        val tracker = ReportingAnalyticsTracker(
            backend = backend,
            diagnosticLogSink = FakeDiagnosticLogSink(),
            activationState = state,
        )

        tracker.track("app_open", mapOf("a" to "1"))
        assertTrue(backend.events.isEmpty())

        state.markActivated()
        tracker.track("   ", mapOf("a" to "1"))
        assertTrue(backend.events.isEmpty())

        tracker.track("  app_open  ", mapOf("a" to "1"))
        assertEquals(listOf("app_open" to mapOf("a" to "1")), backend.events)
    }

    @Test
    fun reportsErrorsAndFlushesBufferWhenActivated() {
        val backend = FakeAnalyticsBackend()
        val state = AnalyticsActivationState().apply { markActivated() }
        val tracker = ReportingAnalyticsTracker(
            backend = backend,
            diagnosticLogSink = FakeDiagnosticLogSink(),
            activationState = state,
        )

        val error = IllegalStateException("boom")
        tracker.reportError("  failed  ", error, "  player  ")

        assertEquals(1, backend.errors.size)
        assertEquals("failed", backend.errors.single().message)
        assertEquals("player", backend.errors.single().groupIdentifier)
        assertEquals(1, backend.flushCount)
    }

    @Test
    fun logForwardsOnlyPersistedTags() {
        val sink = FakeDiagnosticLogSink()
        val tracker = ReportingAnalyticsTracker(
            backend = FakeAnalyticsBackend(),
            diagnosticLogSink = sink,
            activationState = AnalyticsActivationState(),
        )

        tracker.log("UnrelatedTag") { "ignored" }
        assertTrue(sink.entries.isEmpty())

        val persistedTag = PersistedLogTags.persisted.firstOrNull() ?: return
        tracker.log(persistedTag) { "kept" }
        assertEquals(listOf(persistedTag to "kept"), sink.entries)
    }

    private data class ReportedError(
        val message: String,
        val groupIdentifier: String?,
        val throwable: Throwable,
    )

    private class FakeAnalyticsBackend : AnalyticsBackend {
        val events = mutableListOf<Pair<String, Map<String, String>>>()
        val errors = mutableListOf<ReportedError>()
        var flushCount = 0

        override fun reportEvent(
            name: String,
            params: Map<String, String>,
        ) {
            events += name to params
        }

        override fun reportError(
            message: String,
            throwable: Throwable,
            groupIdentifier: String?,
        ) {
            errors += ReportedError(message, groupIdentifier, throwable)
        }

        override fun sendEventsBuffer() {
            flushCount++
        }
    }

    private class FakeDiagnosticLogSink : DiagnosticLogSink {
        val entries = mutableListOf<Pair<String, String>>()

        override fun write(
            tag: String,
            throwable: Throwable?,
            message: String,
        ) {
            entries += tag to message
        }
    }
}
