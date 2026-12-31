package su.afk.yummy.tv.feature.player.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

class QualityAdaptationPolicyTest : BaseUnitTest() {

    @Test
    fun `adaptive playback limits stalled master before watchdog and restores one step at a time`() {
        val abr = QualityAdaptationPolicy(master = true)
        val variants = listOf("480p", "720p", "1080p")
        fun evaluate(
            label: String,
            ms: Long,
            buffer: Long = 0L,
        ) = abr.evaluate(label, variants, buffer, ms)
        abr.syncBuffering(true, 0)
        assertEquals(QualityAdaptationDecision.Keep, evaluate("1080p", 7999))
        assertEquals(QualityAdaptationDecision.Switch("720p", true), evaluate("1080p", 8000))
        abr.onQualityChanged(8000)
        assertEquals(QualityAdaptationDecision.Switch("480p", true), evaluate("720p", 16000))
        abr.onQualityChanged(16000)
        abr.syncBuffering(false, 17000)
        abr.onBandwidth(30_000_000L)
        assertEquals(QualityAdaptationDecision.Keep, evaluate("480p", 47000, 30000))
        assertEquals(QualityAdaptationDecision.Switch("720p", false), evaluate("480p", 56000, 30000))
        abr.onQualityChanged(56000)
        abr.onBandwidth(30_000_000L)
        assertEquals(QualityAdaptationDecision.Keep, evaluate("720p", 57000, 30000))
        assertEquals(QualityAdaptationDecision.Switch("1080p", false), evaluate("720p", 73000, 30000))
    }

    private val policy = QualityAdaptationPolicy()
    private val levels = listOf("360p", "480p", "720p", "1080p")

    private fun decide(
        current: String,
        now: Long,
        buffered: Long = 30_000L,
    ) = policy.evaluate(current, levels, buffered, now)

    /** Сеть с заданной полосой: оценка приходит один раз, дальше политика опрашивается раз в 5 с. */
    private fun network(
        bps: Long,
        current: String,
        from: Long,
        to: Long,
        target: QualityAdaptationPolicy = policy,
        available: List<String> = levels,
    ) {
        var t = from
        while (t <= to) {
            target.onBandwidth(bps)
            target.evaluate(current, available, 30_000L, t)
            t += 5_000L
        }
    }

    /** Одна оценка и дальше тишина: полный буфер почти не качает, оценка протухает. */
    private fun staleNetwork(
        bps: Long,
        current: String,
        from: Long,
        to: Long,
    ) {
        policy.onBandwidth(bps)
        var t = from
        while (t <= to) {
            policy.evaluate(current, levels, 30_000L, t)
            t += 5_000L
        }
    }

    private fun goodNetwork(
        current: String,
        from: Long,
        to: Long,
    ) = network(50_000_000L, current, from, to)

    @Test
    fun `healthy playback keeps the quality`() {
        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 1_000L))
    }

    @Test
    fun `two stalls in a minute step down one level`() {
        policy.onStallStarted(10_000L)
        policy.onStallStarted(30_000L)

        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 31_000L),
        )
    }

    @Test
    fun `one long stall steps down without waiting for a second`() {
        policy.onStallStarted(10_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 15_000L))
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 19_000L),
        )
    }

    @Test
    fun `slow startup steps down only after the startup timeout`() {
        policy.onStallStarted(0L, startup = true)

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 9_999L))
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 10_000L),
        )
    }

    @Test
    fun `long buffering after a seek on a weak network steps down but short one does not`() {
        policy.onBandwidth(2_000_000L)
        policy.onStallStarted(0L, afterSeek = true)

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 4_000L))
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 5_000L),
        )
    }

    @Test
    fun `seek buffering without a bandwidth estimate waits like a regular stall`() {
        policy.onStallStarted(0L, afterSeek = true)

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 7_000L))
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 8_000L),
        )
    }

    @Test
    fun `seek buffering on a healthy network keeps the quality for longer`() {
        policy.onBandwidth(50_000_000L)
        policy.onStallStarted(0L, afterSeek = true)

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 6_000L))
        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 9_000L))
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 10_000L),
        )
    }

    @Test
    fun `seek buffering right after a switch keeps the new stream grace period`() {
        policy.onQualityChanged(10_000L)
        policy.onStallStarted(11_000L, afterSeek = true)

        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 20_999L))
        assertEquals(
            QualityAdaptationDecision.Switch("480p", isDowngrade = true),
            decide("720p", now = 21_000L),
        )
    }

    @Test
    fun `seek buffering is not counted as a repeated stall`() {
        policy.onStallStarted(0L, afterSeek = true)
        policy.onStallEnded()
        policy.onStallStarted(20_000L)
        policy.onStallEnded()

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 25_000L))
    }

    @Test
    fun `startup buffering is not counted as a repeated stall`() {
        policy.onStallStarted(0L, startup = true)
        policy.onStallEnded()
        policy.onStallStarted(20_000L)
        policy.onStallEnded()

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 25_000L))
    }

    @Test
    fun `new stream after a switch gets time to load before the next downgrade`() {
        policy.onStallStarted(0L)
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 10_000L),
        )
        policy.onQualityChanged(10_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 19_999L))
        assertEquals(
            QualityAdaptationDecision.Switch("480p", isDowngrade = true),
            decide("720p", now = 20_000L),
        )
    }

    @Test
    fun `a short stall that ended does not downgrade`() {
        policy.onStallStarted(10_000L)
        policy.onStallEnded()

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 30_000L))
    }

    @Test
    fun `stalls spread over more than a minute do not downgrade`() {
        policy.onStallStarted(0L)
        policy.onStallStarted(70_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("1080p", now = 71_000L))
    }

    @Test
    fun `dropped frames step down and stay down`() {
        policy.onDroppedFrames(40, nowMs = 5_000L)

        val down = decide("1080p", now = 6_000L)
        assertEquals(QualityAdaptationDecision.Switch("720p", isDowngrade = true), down)

        policy.onQualityChanged(6_000L)
        goodNetwork("720p", from = 7_000L, to = 150_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 150_000L))
    }

    @Test
    fun `lowest level has nowhere to go`() {
        policy.onStallStarted(1_000L)
        policy.onStallStarted(2_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("360p", now = 3_000L))
    }

    @Test
    fun `recovered network goes back up after the stable period`() {
        policy.onStallStarted(1_000L)
        policy.onStallStarted(2_000L)
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            decide("1080p", now = 3_000L),
        )
        policy.onQualityChanged(3_000L)
        policy.onStallEnded()

        // 1080p забанен на 30 с после падения по сети.
        goodNetwork("720p", from = 4_000L, to = 30_000L)
        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 30_000L))

        goodNetwork("720p", from = 35_000L, to = 60_000L)
        assertEquals(
            QualityAdaptationDecision.Switch("1080p", isDowngrade = false),
            decide("720p", now = 60_000L),
        )
    }

    @Test
    fun `upgrade waits for the minimum interval since the last switch`() {
        policy.onQualityChanged(0L)
        goodNetwork("480p", from = 1_000L, to = 14_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("480p", now = 9_999L))

        goodNetwork("480p", from = 15_000L, to = 25_000L)
        assertEquals(
            QualityAdaptationDecision.Switch("1080p", isDowngrade = false),
            decide("480p", now = 25_000L),
        )
    }

    @Test
    fun `upgrade jumps straight to the highest level the bandwidth covers`() {
        policy.onQualityChanged(0L)
        // 1080p требует ~5 Мбит/с × 1.5 = 7.5; 8 Мбит/с хватает на 1080p, но не на 4K.
        network(8_000_000L, "360p", from = 1_000L, to = 30_000L)

        assertEquals(
            QualityAdaptationDecision.Switch("1080p", isDowngrade = false),
            decide("360p", now = 30_000L),
        )
    }

    @Test
    fun `upgrade needs a bandwidth margin and a buffer`() {
        policy.onQualityChanged(0L)
        // 720p требует ~2.5 Мбит/с × 1.5; 3 Мбит/с — недостаточно.
        network(3_000_000L, "480p", from = 1_000L, to = 100_000L)
        assertEquals(QualityAdaptationDecision.Keep, decide("480p", now = 100_000L))

        goodNetwork("480p", from = 101_000L, to = 140_000L)
        assertEquals(QualityAdaptationDecision.Keep, decide("480p", now = 140_000L, buffered = 2_000L))
    }

    @Test
    fun `never climbs above the ceiling`() {
        val capped = QualityAdaptationPolicy(ceilingHeight = 720)
        capped.onQualityChanged(0L)
        network(50_000_000L, "720p", from = 1_000L, to = 100_000L, target = capped)

        assertEquals(
            QualityAdaptationDecision.Keep,
            capped.evaluate("720p", levels, 30_000L, 100_000L),
        )
    }

    @Test
    fun `climbs to 4K only with enough bandwidth`() {
        val withUhd = listOf("720p", "1080p", "2160p")
        policy.onQualityChanged(0L)
        // 4K требует ~16 Мбит/с × 1.5; 20 Мбит/с — недостаточно.
        network(20_000_000L, "1080p", from = 1_000L, to = 100_000L, available = withUhd)
        assertEquals(
            QualityAdaptationDecision.Keep,
            policy.evaluate("1080p", withUhd, 30_000L, 100_000L),
        )

        network(50_000_000L, "1080p", from = 105_000L, to = 140_000L, available = withUhd)
        assertEquals(
            QualityAdaptationDecision.Switch("2160p", isDowngrade = false),
            policy.evaluate("1080p", withUhd, 30_000L, 140_000L),
        )
    }

    @Test
    fun `one good estimate is enough when no new ones arrive`() {
        policy.onQualityChanged(0L)
        policy.onBandwidth(50_000_000L)

        var decision: QualityAdaptationDecision = QualityAdaptationDecision.Keep
        var t = 5_000L
        while (t <= 70_000L && decision == QualityAdaptationDecision.Keep) {
            decision = decide("720p", now = t)
            t += 5_000L
        }

        assertEquals(QualityAdaptationDecision.Switch("1080p", isDowngrade = false), decision)
    }

    @Test
    fun `fresh low estimates keep blocking the upgrade`() {
        policy.onQualityChanged(0L)
        network(50_000_000L, "720p", from = 5_000L, to = 10_000L)
        network(3_000_000L, "720p", from = 15_000L, to = 200_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 200_000L))
    }

    @Test
    fun `stale low estimate with a full buffer probes one level up`() {
        policy.onQualityChanged(0L)
        staleNetwork(1_000_000L, "480p", from = 5_000L, to = 19_000L)

        // Оценка протухла (15 с), буфер полный, 20 с без остановок: пробуем ступень выше, не максимум.
        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = false),
            decide("480p", now = 24_000L),
        )
    }

    @Test
    fun `probe needs a big buffer`() {
        policy.onQualityChanged(0L)
        staleNetwork(1_000_000L, "480p", from = 5_000L, to = 19_000L)

        assertEquals(QualityAdaptationDecision.Keep, decide("480p", now = 60_000L, buffered = 15_000L))
    }

    @Test
    fun `repeated failures from the same height lengthen its ban`() {
        policy.onStallStarted(0L)
        decide("1080p", now = 10_000L) // падение по сети: бан 30 с
        policy.onQualityChanged(10_000L)
        policy.onStallEnded()
        policy.onStallStarted(100_000L)
        decide("1080p", now = 110_000L) // второе падение: бан 60 с
        policy.onQualityChanged(110_000L)
        policy.onStallEnded()

        goodNetwork("720p", from = 115_000L, to = 165_000L)
        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 165_000L))

        goodNetwork("720p", from = 170_000L, to = 180_000L)
        assertEquals(
            QualityAdaptationDecision.Switch("1080p", isDowngrade = false),
            decide("720p", now = 180_000L),
        )
    }

    @Test
    fun `device limit expires`() {
        policy.onDroppedFrames(40, nowMs = 5_000L)
        decide("1080p", now = 6_000L)
        policy.onQualityChanged(6_000L)

        goodNetwork("720p", from = 7_000L, to = 150_000L)
        assertEquals(QualityAdaptationDecision.Keep, decide("720p", now = 150_000L))

        goodNetwork("720p", from = 155_000L, to = 200_000L)
        assertEquals(
            QualityAdaptationDecision.Switch("1080p", isDowngrade = false),
            decide("720p", now = 200_000L),
        )
    }

    private val masterPolicy = QualityAdaptationPolicy(master = true)

    @Test
    fun `master mode ignores short stalls and leaves the network to the player`() {
        masterPolicy.onStallStarted(1_000L)
        masterPolicy.onStallStarted(2_000L)
        masterPolicy.onStallStarted(3_000L)

        assertEquals(
            QualityAdaptationDecision.Keep,
            masterPolicy.evaluate("1080p", levels, 30_000L, 9_000L),
        )
    }

    @Test
    fun `master mode steps down on dropped frames`() {
        masterPolicy.onDroppedFrames(40, nowMs = 5_000L)

        assertEquals(
            QualityAdaptationDecision.Switch("720p", isDowngrade = true),
            masterPolicy.evaluate("1080p", levels, 30_000L, 6_000L),
        )
    }

    @Test
    fun `master mode keeps the lowered ceiling while the device limit lasts`() {
        masterPolicy.onDroppedFrames(40, nowMs = 5_000L)
        masterPolicy.evaluate("1080p", levels, 30_000L, 6_000L)
        masterPolicy.onQualityChanged(6_000L)

        assertEquals(
            QualityAdaptationDecision.Keep,
            masterPolicy.evaluate("720p", levels, 30_000L, 120_000L),
        )
    }

    @Test
    fun `master mode returns the ceiling at once after the device limit expires`() {
        masterPolicy.onDroppedFrames(40, nowMs = 5_000L)
        masterPolicy.evaluate("1080p", levels, 30_000L, 6_000L)
        masterPolicy.onQualityChanged(6_000L)

        // Лимит устройства 3 минуты: без ожидания полосы и буфера потолок возвращается к максимуму.
        assertEquals(
            QualityAdaptationDecision.Switch("1080p", isDowngrade = false),
            masterPolicy.evaluate("720p", levels, 0L, 190_000L),
        )
    }

    @Test
    fun `master mode does not climb on its own when nothing lowered the ceiling`() {
        assertEquals(
            QualityAdaptationDecision.Keep,
            masterPolicy.evaluate("480p", levels, 30_000L, 100_000L),
        )
    }

    @Test
    fun `single quality source is never switched`() {
        policy.onStallStarted(1_000L)
        policy.onStallStarted(2_000L)

        assertEquals(
            QualityAdaptationDecision.Keep,
            policy.evaluate("auto", listOf("auto"), 30_000L, 3_000L),
        )
    }
}
