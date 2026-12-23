package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MarketQuoteTest {

    private val assetId = UUID.randomUUID()
    private val timestamp = Instant.parse("2026-12-23T10:00:00Z")

    private fun createQuote(
        price: String = "100.00",
        high: String = "111.90",
        low: String = "90.00"
    ): MarketQuote {
        return MarketQuote(
            assetId = assetId,
            price = BigDecimal(price),
            high = BigDecimal(high),
            low = BigDecimal(low),
            timestamp = timestamp
        )
    }

    @Test
    fun `should create a valid market quote`() {
        val quote = createQuote()

        assertEquals(assetId, quote.assetId)
        assertEquals(BigDecimal("100.00"), quote.price)
        assertEquals(BigDecimal("111.90"), quote.high)
        assertEquals(BigDecimal("90.00"), quote.low)
        assertEquals(timestamp, quote.timestamp)
    }

    @Test
    fun `should reject negative price`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(price = "-100.00")
        }
    }

    @Test
    fun `should reject zero price`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(price = "0")
        }
    }

    @Test
    fun `should reject negative low price`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(low = "-90.00")
        }
    }

    @Test
    fun `should reject zero low price`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(low = "0")
        }
    }

    @Test
    fun `should reject high lower than low`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(high = "80.00")
        }
    }

    @Test
    fun `should reject price above high`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(price = "120.00")
        }
    }

    @Test
    fun `should reject price below low`() {
        assertFailsWith<IllegalArgumentException> {
            createQuote(price = "80.00")
        }
    }

    @Test
    fun `should allow price equal to high`() {
        val quote = createQuote(price = "111.90")

        assertEquals(0, quote.price.compareTo(quote.high))
    }

    @Test
    fun `should allow price equal to low`() {
        val quote = createQuote(price = "90.00")

        assertEquals(0, quote.price.compareTo(quote.low))
    }

    @Test
    fun `should allow identical price high and low`() {
        val quote = createQuote(
            price = "100.00",
            high = "100.00",
            low = "100.00"
        )

        assertEquals(0, quote.price.compareTo(quote.high))
        assertEquals(0, quote.price.compareTo(quote.low))
    }

    @Test
    fun `should preserve market decimal precision`() {
        val quote = createQuote(
            price = "0.00001234",
            high = "0.00001500",
            low = "0.00001000"
        )

        assertEquals(BigDecimal("0.00001234"), quote.price)
        assertEquals(8, quote.price.scale())
    }

    @Test
    fun `should allow equivalent prices with different scales`() {
        val quote = createQuote(
            price = "90",
            high = "90.0",
            low = "90.00"
        )

        assertEquals(0, quote.price.compareTo(quote.high))
        assertEquals(0, quote.price.compareTo(quote.low))
    }
}