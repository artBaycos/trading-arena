package com.arthurpinesi.tradingarena.infrastructure.scheduler

import com.arthurpinesi.tradingarena.application.service.CapturedHistory
import com.arthurpinesi.tradingarena.application.service.CapturedMarketSnapshot
import com.arthurpinesi.tradingarena.domain.MarketCandle
import com.arthurpinesi.tradingarena.domain.MarketQuote
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.KotlinModule
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class RoundPayloadTest {
    @Test
    fun `should preserve round identity market decimals and original participants`() {
        val mapper = ObjectMapper()
            .registerModule(KotlinModule.Builder().build())
            .registerModule(JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        val id = UUID.randomUUID()
        val assetId = UUID.randomUUID()
        val at = Instant.parse("2026-12-27T04:00:00Z")
        val quote = MarketQuote(assetId = assetId, price = BigDecimal("49295.48000000"),
            high = BigDecimal("49700"), low = BigDecimal("48600"), timestamp = at)
        val candle = MarketCandle(assetId = assetId, openTime = at.minusSeconds(3600),
            closeTime = at.minusMillis(1), open = BigDecimal("49000"),
            high = BigDecimal("49700"), low = BigDecimal("48600"),
            close = BigDecimal("49200"), volume = BigDecimal("100.12345678"))
        val original = RoundPayload(
            CapturedMarketSnapshot(id, listOf(quote), at, listOf(CapturedHistory(assetId, listOf(candle)))),
            listOf(RoundParticipant(UUID.randomUUID(), "Kaori"))
        )
        val restored = mapper.readValue(mapper.writeValueAsString(original), RoundPayload::class.java)
        assertEquals(original, restored)
        assertEquals(id, restored.market.toSnapshot().roundId)
        assertEquals(quote, restored.market.toSnapshot().getQuotes().single())
    }
}
