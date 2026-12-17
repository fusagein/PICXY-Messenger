package com.picxy.messenger

/**
 * Pure SMS grouping & address logic — no Android dependencies (unit-testable on JVM).
 */
object MessengerLogic {

    /**
     * Normalize any address to its last-10-digit core so +98-prefixed and
     * 0-prefixed formats of the same number group together.
     */
    fun normalizeAddress(addr: String): String =
        addr.filter { it.isDigit() }.takeLast(10)

    /**
     * Group a flat message list into conversations (latest-first), each with the
     * newest snippet and a message count. Empty/blank addresses are dropped.
     */
    fun groupConversations(messages: List<SmsMsg>, lastSeen: Map<String, Long> = emptyMap()): List<Conversation> {
        val grouped = LinkedHashMap<String, MutableList<SmsMsg>>()
        for (m in messages) {
            val key = normalizeAddress(m.address)
            if (key.isEmpty()) continue
            grouped.getOrPut(key) { mutableListOf() }.add(m)
        }
        return grouped.values.map { list ->
            val latest = list.maxByOrNull { it.date }!!
            val key = normalizeAddress(latest.address)
            val seen = lastSeen[key] ?: 0L
            val unread = list.count { !it.outgoing && it.date > seen }
            Conversation(latest.address, latest.body, latest.date, list.size, unread)
        }.sortedByDescending { it.date }
    }

    /** Thread filter: does a stored message belong to the open address? */
    fun belongsToThread(messageAddress: String, threadAddress: String): Boolean {
        val a = normalizeAddress(messageAddress)
        val b = normalizeAddress(threadAddress)
        return a.isNotEmpty() && a == b
    }
}
