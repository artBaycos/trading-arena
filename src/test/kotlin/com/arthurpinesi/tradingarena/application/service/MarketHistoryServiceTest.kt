package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.AssetRepository
import com.arthurpinesi.tradingarena.application.port.out.MarketHistoryProvider
import com.arthurpinesi.tradingarena.domain.Asset
import com.arthurpinesi.tradingarena.domain.MarketCandle
import com.arthurpinesi.tradingarena.domain.MarketHistory
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.*

class MarketHistoryServiceTest {

    private val assetRepository =
        mock(AssetRepository::class.java)

    private val provider =
        mock(MarketHistoryProvider::class.java)

    private val asset = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val clock = MutableClock(
        Instant.parse("2026-12-27T12:10:00Z")
    )

    private val service = MarketHistoryService(
        assetRepository,
        provider,
        clock
    )

    @BeforeEach
    fun setup() {
        `when`(assetRepository.findByTicker("BTC"))
            .thenReturn(asset)
    }

    private fun history(hours: Int): MarketHistory {

        val end = Instant.parse(
            "2026-12-27T12:00:00Z"
        )

        val candles = (hours downTo 1).map { offset ->

            val openTime = end.minusSeconds(
                offset * 3600L
            )

            MarketCandle(
                assetId = asset.id,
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
        }

        return MarketHistory(asset.id, candles)
    }

    @Test
    fun `should load market history`() {

        val expected = history(24)

        `when`(provider.getHistory(asset.id, 24))
            .thenReturn(expected)

        val result = service.getHistory("BTC", 24)

        assertNotNull(result)
        assertEquals(24, result.candles.size)
        assertEquals(asset.id, result.assetId)

        verify(provider, times(1))
            .getHistory(asset.id, 24)
    }

    @Test
    fun `should normalize ticker`() {

        `when`(provider.getHistory(asset.id, 24))
            .thenReturn(history(24))

        assertNotNull(
            service.getHistory(" btc ", 24)
        )
    }

    @Test
    fun `should reuse cached history`() {

        `when`(provider.getHistory(asset.id, 24))
            .thenReturn(history(24))

        val first = service.getHistory("BTC", 24)
        val second = service.getHistory("BTC", 24)

        assertNotNull(first)
        assertSame(first, second)

        verify(provider, times(1))
            .getHistory(asset.id, 24)
    }

    @Test
    fun `should refresh expired cache`() {

        `when`(provider.getHistory(asset.id, 24))
            .thenReturn(history(24))

        service.getHistory("BTC", 24)

        clock.advanceSeconds(301)

        service.getHistory("BTC", 24)

        verify(provider, times(2))
            .getHistory(asset.id, 24)
    }

    @Test
    fun `should cache different periods separately`() {

        `when`(provider.getHistory(asset.id, 24))
            .thenReturn(history(24))

        `when`(provider.getHistory(asset.id, 48))
            .thenReturn(history(48))

        assertEquals(
            24,
            service.getHistory("BTC", 24)?.candles?.size
        )

        assertEquals(
            48,
            service.getHistory("BTC", 48)?.candles?.size
        )

        verify(provider).getHistory(asset.id, 24)
        verify(provider).getHistory(asset.id, 48)
    }

    @Test
    fun `should reject invalid hours`() {

        for (hours in listOf(-1, 0, 169)) {
            assertFailsWith<IllegalArgumentException> {
                service.getHistory("BTC", hours)
            }
        }

        verifyNoInteractions(provider)
    }

    @Test
    fun `should reject unknown asset`() {

        assertFailsWith<NoSuchElementException> {
            service.getHistory("INVALID", 24)
        }

        verifyNoInteractions(provider)
    }

    @Test
    fun `should not cache unavailable history`() {

        `when`(provider.getHistory(asset.id, 24))
            .thenReturn(null)
            .thenReturn(history(24))

        assertNull(service.getHistory("BTC", 24))
        assertNotNull(service.getHistory("BTC", 24))

        verify(provider, times(2))
            .getHistory(asset.id, 24)
    }

    private class MutableClock(
        private var current: Instant
    ) : Clock() {

        override fun instant(): Instant = current

        override fun getZone(): ZoneId =
            ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock =
            Clock.fixed(current, zone)

        fun advanceSeconds(seconds: Long) {
            current = current.plusSeconds(seconds)
        }
    }
}