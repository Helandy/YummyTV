package su.afk.yummy.tv.data.messages.mapper

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.network.yani.YaniApiJson
import su.afk.yummy.tv.core.network.yani.realtime.YaniSocketFrame
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.messages.model.MessageRealtimeEvent

class MessageSocketMapperTest : BaseUnitTest() {

    private fun frame(
        event: String,
        rawJson: String,
    ): YaniSocketFrame = YaniSocketFrame(
        event = event,
        payload = YaniApiJson.parseToJsonElement(rawJson).jsonObject,
    )

    @Test
    fun `parses new-message edited and deleted frames`() {
        val raw = """
            {
              "event": "new-message",
              "message": {
                "id": 101,
                "text": "hello",
                "date": 1700000000,
                "from_id": 10,
                "to_id": 20,
                "nickname": "alice",
                "read": false,
                "deleted": false,
                "edited": true
              }
            }
        """.trimIndent()

        val received = frame("new-message", raw).toMessageRealtimeEvent() as MessageRealtimeEvent.MessageReceived
        assertEquals(101, received.message.id)
        assertEquals("hello", received.message.text)
        assertEquals(10, received.message.fromUserId)
        assertEquals(20, received.message.toUserId)
        assertTrue(received.message.isEdited)

        val edited = frame("message-edited", raw).toMessageRealtimeEvent()
        assertTrue(edited is MessageRealtimeEvent.MessageEdited)

        val deleted = frame("message-deleted", raw).toMessageRealtimeEvent()
        assertTrue(deleted is MessageRealtimeEvent.MessageDeleted)
    }

    @Test
    fun `parses message-read frame`() {
        val raw = """{"event":"message-read","user_id":55,"is_owner":true}"""

        val event = frame("message-read", raw).toMessageRealtimeEvent()

        assertEquals(MessageRealtimeEvent.MessagesRead(peerUserId = 55, isOwner = true), event)
    }

    @Test
    fun `ignores unknown or invalid frames`() {
        assertNull(frame("notification", """{"event":"notification"}""").toMessageRealtimeEvent())
        assertNull(frame("new-message", """{"event":"new-message","message":{"id":0}}""").toMessageRealtimeEvent())
        assertNull(frame("message-read", """{"event":"message-read","user_id":0}""").toMessageRealtimeEvent())
        assertNull(YaniSocketFrame("new-message", JsonObject(emptyMap())).toMessageRealtimeEvent())
    }
}
