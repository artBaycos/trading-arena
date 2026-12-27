package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class MarketSnapshotTest {

    private val btcId = UUID.randomUUID()
    private val ethId = UUID.randomUUID()

    private val timestamp = Instant.parse("2026-12-26T20:00:00Z")

    private fun createQuote(
        assetId: UUID = btcId,
        price: String = "90000.00"
    ): MarketQuote {
        val value = BigDecimal(price)

        return MarketQuote(
            assetId = assetId,
            price = value,
            high = value,
            low = value,
            timestamp = timestamp
        )
    }

    @Test
    fun `should create snapshot with multiple assets`() {
        val snapshot = MarketSnapshot(
            quotes = listOf(
                createQuote(btcId),
                createQuote(ethId, "3500.00")
            )
        )

        assertEquals(2, snapshot.size())
    }

    @Test
    fun `should reject empty snapshot`() {
        assertFailsWith<IllegalArgumentException> {
            MarketSnapshot(emptyList())
        }
    }

    @Test
    fun `should reject duplicated assets`() {
        assertFailsWith<IllegalArgumentException> {
            MarketSnapshot(
                listOf(
                    createQuote(btcId, "90000.00"),
                    createQuote(btcId, "91000.00")
                )
            )
        }
    }

    @Test
    fun `should retrieve quote by asset id`() {
        val quote = createQuote()
        val snapshot = MarketSnapshot(listOf(quote))

        assertEquals(quote, snapshot.getQuote(btcId))
    }

    @Test
    fun `should return null for unknown asset`() {
        val snapshot = MarketSnapshot(listOf(createQuote()))

        assertNull(snapshot.getQuote(UUID.randomUUID()))
    }

    @Test
    fun `should return all quotes`() {
        val btc = createQuote(btcId)
        val eth = createQuote(ethId, "3500.00")

        val snapshot = MarketSnapshot(listOf(btc, eth))

        assertEquals(
            setOf(btc, eth),
            snapshot.getQuotes().toSet()
        )
    }

    @Test
    fun `should identify existing asset`() {
        val snapshot = MarketSnapshot(listOf(createQuote()))

        assertTrue(snapshot.containsAsset(btcId))
    }

    @Test
    fun `should identify missing asset`() {
        val snapshot = MarketSnapshot(listOf(createQuote()))

        assertFalse(snapshot.containsAsset(ethId))
    }

    @Test
    fun `should preserve round id`() {
        val roundId = UUID.randomUUID()

        val snapshot = MarketSnapshot(
            quotes = listOf(createQuote()),
            roundId = roundId
        )

        assertEquals(roundId, snapshot.roundId)
    }

    @Test
    fun `should generate unique round ids`() {
        val first = MarketSnapshot(listOf(createQuote()))
        val second = MarketSnapshot(listOf(createQuote()))

        assertNotEquals(first.roundId, second.roundId)
    }

    @Test
    fun `should preserve snapshot timestamp`() {
        val snapshot = MarketSnapshot(
            quotes = listOf(createQuote()),
            timestamp = timestamp
        )

        assertEquals(timestamp, snapshot.timestamp)
    }

    @Test
    fun `should preserve market quote timestamp`() {
        val snapshot = MarketSnapshot(
            quotes = listOf(createQuote()),
            timestamp = timestamp.plusSeconds(10)
        )

        assertEquals(
            timestamp,
            snapshot.getQuote(btcId)?.timestamp
        )
    }

    @Test
    fun `should preserve decimal precision`() {
        val price = BigDecimal("47150.123456789")

        val snapshot = MarketSnapshot(
            listOf(createQuote(btcId, price.toPlainString()))
        )

        assertEquals(price, snapshot.getQuote(btcId)?.price)
    }

    @Test
    fun `should not be affected by changes to original list`() {
        val quotes = mutableListOf(createQuote(btcId))

        val snapshot = MarketSnapshot(quotes)

        quotes.clear()
        quotes.add(createQuote(ethId, "3500.00"))

        assertEquals(1, snapshot.size())
        assertTrue(snapshot.containsAsset(btcId))
        assertFalse(snapshot.containsAsset(ethId))
    }

    @Test
    fun `should not expose internal quote collection`() {
        val snapshot = MarketSnapshot(
            listOf(
                createQuote(btcId),
                createQuote(ethId, "3500.00")
            )
        )

        val returnedQuotes = snapshot.getQuotes()

        if (returnedQuotes is MutableList<MarketQuote>) {
            returnedQuotes.clear()
        }

        assertEquals(2, snapshot.size())
        assertTrue(snapshot.containsAsset(btcId))
        assertTrue(snapshot.containsAsset(ethId))
    }
}