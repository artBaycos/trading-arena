package com.arthurpinesi.tradingarena.infrastructure.web.controller

import com.arthurpinesi.tradingarena.application.service.MarketHistoryService
import com.arthurpinesi.tradingarena.domain.MarketCandle
import com.arthurpinesi.tradingarena.domain.MarketHistory
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import org.springframework.beans.factory.ObjectProvider
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class MarketControllerTest {

    private val service =
        mock(MarketHistoryService::class.java)

    @Suppress("UNCHECKED_CAST")
    private val provider =
        mock(ObjectProvider::class.java)
                as ObjectProvider<MarketHistoryService>

    private val controller = MarketController(provider)

    @Test
    fun `should return candle response`() {

        val assetId = UUID.randomUUID()

        val openTime = Instant.parse(
            "2026-12-27T11:00:00Z"
        )

        val candle = MarketCandle(
            assetId = assetId,
            openTime = openTime,
            closeTime = openTime
                .plusSeconds(3600)
                .minusMillis(1),
            open = BigDecimal("50000"),
            high = BigDecimal("51000"),
            low = BigDecimal("49000"),
            close = BigDecimal("50500"),
            volume = BigDecimal("100")
        )

        val history = MarketHistory(
            assetId,
            listOf(candle)
        )

        `when`(provider.getIfAvailable())
            .thenReturn(service)

        `when`(service.getHistory("BTC", 1))
            .thenReturn(history)

        val response = controller.getCandles("BTC", 1)

        assertEquals("BTC", response.ticker)
        assertEquals("1h", response.interval)
        assertEquals(1, response.hours)
        assertEquals(assetId, response.assetId)
        assertEquals(1, response.candles.size)
        assertEquals(
            BigDecimal("50500"),
            response.candles.first().close
        )
        assertEquals(
            BigDecimal("1.0000"),
            response.change1h
        )
        assertNull(response.change24h)
    }

    @Test
    fun `should return bad request for invalid hours`() {

        val exception =
            assertFailsWith<ResponseStatusException> {
                controller.getCandles("BTC", 0)
            }

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.statusCode
        )
    }

    @Test
    fun `should return not found for unknown asset`() {

        `when`(provider.getIfAvailable())
            .thenReturn(service)

        `when`(service.getHistory("INVALID", 24))
            .thenThrow(
                NoSuchElementException("Asset not found")
            )

        val exception =
            assertFailsWith<ResponseStatusException> {
                controller.getCandles("INVALID", 24)
            }

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.statusCode
        )
    }

    @Test
    fun `should return unavailable without provider`() {

        val exception =
            assertFailsWith<ResponseStatusException> {
                controller.getCandles("BTC", 24)
            }

        assertEquals(
            HttpStatus.SERVICE_UNAVAILABLE,
            exception.statusCode
        )
    }

    @Test
    fun `should return unavailable without history`() {

        `when`(provider.getIfAvailable())
            .thenReturn(service)

        `when`(service.getHistory("BTC", 24))
            .thenReturn(null)

        val exception =
            assertFailsWith<ResponseStatusException> {
                controller.getCandles("BTC", 24)
            }

        assertEquals(
            HttpStatus.SERVICE_UNAVAILABLE,
            exception.statusCode
        )
    }
}