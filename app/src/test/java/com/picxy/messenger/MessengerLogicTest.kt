package com.picxy.messenger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessengerLogicTest {

    private fun msg(addr: String, body: String, date: Long, outgoing: Boolean = false) =
        SmsMsg(addr, body, date, outgoing)

    @Test
    fun normalizeAddress_keepsLastTenDigits() {
        assertEquals("9123456789", MessengerLogic.normalizeAddress("+98 912 345 6789"))
        assertEquals("9123456789", MessengerLogic.normalizeAddress("(912) 345-6789"))
        assertEquals("", MessengerLogic.normalizeAddress("abc"))
        assertEquals("12", MessengerLogic.normalizeAddress("+1 2"))
    }

    @Test
    fun groupConversations_sortsByLatestAndCountsMessages() {
        val messages = listOf(
            msg("+98 912 111 2233", "old", date = 1_000),
            msg("9121112233", "newest", date = 3_000),
            msg("+98 912 111 2233", "middle", date = 2_000),
            msg("+1 555 000 1111", "other", date = 1_500),
            msg("???", "broken", date = 9_999)
        )
        val conversations = MessengerLogic.groupConversations(messages)
        assertEquals(2, conversations.size)
        // first = conversation with newest message
        assertEquals("9121112233", MessengerLogic.normalizeAddress(conversations[0].address))
        assertEquals("newest", conversations[0].snippet)
        assertEquals(3, conversations[0].count)
        assertEquals(1, conversations[1].count)
        // blank-address message was dropped, not counted anywhere
        assertTrue(conversations.none { it.snippet == "broken" })
    }

    @Test
    fun belongsToThread_matchesAcrossAddressFormats() {
        assertTrue(MessengerLogic.belongsToThread("+98 912 345 6789", "09123456789"))
        assertFalse(MessengerLogic.belongsToThread("912 345 6789", "912 345 6780"))
        assertFalse(MessengerLogic.belongsToThread("", ""))
    }

    @Test
    fun groupConversations_unreadCountsIncomingAfterLastSeen() {
        val messages = listOf(
            msg("+98 912 111 2233", "old seen", date = 1_000),
            msg("+98 912 111 2233", "new incoming", date = 5_000, outgoing = false),
            msg("9121112233", "my reply", date = 4_000, outgoing = true)
        )
        val withSeen = MessengerLogic.groupConversations(messages, mapOf("9121112233" to 2_000L))
        assertEquals(1, withSeen[0].unread)
        val allSeen = MessengerLogic.groupConversations(messages, mapOf("9121112233" to 9_000L))
        assertEquals(0, allSeen[0].unread)
        val noneSeen = MessengerLogic.groupConversations(messages)
        assertEquals(2, noneSeen[0].unread)
    }

    @Test
    fun conversations_areImmutableValueTypes() {
        val c = Conversation("123", "hi", 42L, 1)
        assertEquals("hi", c.snippet)
        assertEquals(42L, c.date)
    }
}
