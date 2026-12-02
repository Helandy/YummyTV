package su.afk.yummy.tv.data.account.repository

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.common.coroutines.KeyedMutex
import su.afk.yummy.tv.core.testing.BaseUnitTest

class KeyedMutexTest : BaseUnitTest() {

    @Test
    fun `entries are removed after all waiters finish or fail`() = runBlocking {
        val keyedMutex = KeyedMutex<Int>()
        val gate = CompletableDeferred<Unit>()

        val first = async {
            keyedMutex.withLock(1) {
                gate.await()
                "a"
            }
        }
        val second = async {
            keyedMutex.withLock(1) { "b" }
        }
        gate.complete(Unit)
        assertEquals(listOf("a", "b"), awaitAll(first, second))
        assertEquals(0, keyedMutex.activeKeyCount)

        val failed = runCatching {
            keyedMutex.withLock(2) { error("boom") }
        }
        assertTrue(failed.isFailure)
        assertEquals(0, keyedMutex.activeKeyCount)
    }

    @Test
    fun `different keys do not block each other`() = runBlocking {
        val keyedMutex = KeyedMutex<Int>()
        val firstEntered = CompletableDeferred<Unit>()
        val secondDone = CompletableDeferred<Unit>()

        val first = async {
            keyedMutex.withLock(1) {
                firstEntered.complete(Unit)
                secondDone.await()
            }
        }
        firstEntered.await()
        keyedMutex.withLock(2) {
            secondDone.complete(Unit)
        }
        first.await()

        assertEquals(0, keyedMutex.activeKeyCount)
    }
}
