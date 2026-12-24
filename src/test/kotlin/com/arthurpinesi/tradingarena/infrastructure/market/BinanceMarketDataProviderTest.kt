package com.arthurpinesi.tradingarena.infrastructure.market.binance

import com.arthurpinesi.tradingarena.domain.Asset
import com.arthurpinesi.tradingarena.infrastructure.persistence.memory.InMemoryAssetRepository
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.*
import org.springframework.web.client.RestClient
import java.math.BigDecimal
import java.time.*
import java.util.UUID
import kotlin.test.*

class BinanceMarketDataProviderTest {

    private lateinit var repository:
            InMemoryAssetRepository

    private lateinit var provider:
            BinanceMarketDataProvider

    private lateinit var server:
            MockRestServiceServer

    private lateinit var registry:
            SimpleMeterRegistry

    private lateinit var bitcoin: Asset

    private val now =
        Instant.parse("2026-12-23T20:00:00Z")

    private val clock =
        Clock.fixed(now, ZoneOffset.UTC)

    private val endpoint =
        "https://api.binance.com/api/v3/ticker/24hr?symbol=BTCUSDT"

    @BeforeEach
    fun setup() {

        repository = InMemoryAssetRepository()

        bitcoin = repository.save(
            Asset(
                name = "Bitcoin",
                ticker = "BTC"
            )
        )

        registry = SimpleMeterRegistry()

        val builder = RestClient.builder()
            .baseUrl("https://api.binance.com")

        server = MockRestServiceServer
            .bindTo(builder)
            .build()

        provider = BinanceMarketDataProvider(
            restClient = builder.build(),
            assetRepository = repository,
            meterRegistry = registry,
            maxQuoteAge = Duration.ofSeconds(90),
            clock = clock
        )
    }

    private fun response(
        price: String = "90000.12345678",
        timestamp: Instant = now,
        symbol: String = "BTCUSDT"
    ): String =
        """
        {
            "symbol": "$symbol",
            "lastPrice": "$price",
            "highPrice": "95000.00",
            "lowPrice": "85000.00",
            "closeTime": ${timestamp.toEpochMilli()}
        }
        """.trimIndent()

    private fun expectSuccess(
        body: String = response()
    ) {
        server.expect(requestTo(endpoint))
            .andRespond(
                withSuccess(
                    body,
                    MediaType.APPLICATION_JSON
                )
            )
    }

    @Test
    fun `should retrieve market quote`() {

        expectSuccess()

        provider.refreshQuotes()

        val quote = assertNotNull(
            provider.getQuote(bitcoin.id)
        )

        assertEquals(bitcoin.id, quote.assetId)

        assertEquals(
            BigDecimal("90000.12345678"),
            quote.price
        )

        server.verify()
    }

    @Test
    fun `should preserve market precision`() {

        expectSuccess(
            response(price = "90000.123456789")
        )

        provider.refreshQuotes()

        val quote = assertNotNull(
            provider.getQuote(bitcoin.id)
        )

        assertEquals(9, quote.price.scale())
    }

    @Test
    fun `should return null for unknown asset`() {

        assertNull(
            provider.getQuote(UUID.randomUUID())
        )
    }

    @Test
    fun `should return null before first refresh`() {

        assertNull(
            provider.getQuote(bitcoin.id)
        )
    }

    @Test
    fun `should reject expired quote`() {

        expectSuccess(
            response(
                timestamp = now.minusSeconds(91)
            )
        )

        provider.refreshQuotes()

        assertNull(
            provider.getQuote(bitcoin.id)
        )
    }

    @Test
    fun `should reject future quote`() {

        expectSuccess(
            response(
                timestamp = now.plusSeconds(60)
            )
        )

        provider.refreshQuotes()

        assertNull(
            provider.getQuote(bitcoin.id)
        )
    }

    @Test
    fun `should reject unexpected symbol`() {

        expectSuccess(
            response(symbol = "ETHUSDT")
        )

        provider.refreshQuotes()

        assertNull(
            provider.getQuote(bitcoin.id)
        )
    }

    @Test
    fun `should handle unavailable market`() {

        server.expect(requestTo(endpoint))
            .andRespond(withServerError())

        provider.refreshQuotes()

        assertNull(
            provider.getQuote(bitcoin.id)
        )
    }

    @Test
    fun `should preserve cached quote on failure`() {

        expectSuccess()

        server.expect(requestTo(endpoint))
            .andRespond(withServerError())

        provider.refreshQuotes()

        val previous =
            provider.getQuote(bitcoin.id)

        provider.refreshQuotes()

        assertNotNull(previous)

        assertEquals(
            previous,
            provider.getQuote(bitcoin.id)
        )

        server.verify()
    }

    @Test
    fun `should update existing quote`() {

        expectSuccess()

        expectSuccess(
            response(price = "91000.00")
        )

        provider.refreshQuotes()
        provider.refreshQuotes()

        val quote = assertNotNull(
            provider.getQuote(bitcoin.id)
        )

        assertEquals(
            BigDecimal("91000.00"),
            quote.price
        )
    }

    @Test
    fun `should register successful refresh metric`() {

        expectSuccess()

        provider.refreshQuotes()

        val counter = registry.get(
            "arena.market.refresh.success"
        ).tag("asset", "BTC").counter()

        assertEquals(1.0, counter.count())
    }

    @Test
    fun `should register failure metric`() {

        server.expect(requestTo(endpoint))
            .andRespond(withServerError())

        provider.refreshQuotes()

        val counter = registry.get(
            "arena.market.refresh.failure"
        ).tag("asset", "BTC").counter()

        assertEquals(1.0, counter.count())
    }

    @Test
    fun `should register latency metric`() {

        expectSuccess()

        provider.refreshQuotes()

        val timer = registry.get(
            "arena.market.refresh.duration"
        ).tag("asset", "BTC").timer()

        assertEquals(1L, timer.count())
    }
}