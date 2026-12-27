package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.MarketDataProvider
import com.arthurpinesi.tradingarena.domain.Asset
import com.arthurpinesi.tradingarena.domain.MarketQuote
import com.arthurpinesi.tradingarena.infrastructure.persistence.memory.InMemoryAssetRepository
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlin.test.*

class MarketSnapshotServiceTest {

    private val assetRepository = InMemoryAssetRepository()
    private val marketDataProvider = FakeMarketDataProvider()

    private val now = Instant.parse("2026-12-26T20:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

    private val service = MarketSnapshotService(
        assetRepository,
        marketDataProvider,
        clock
    )

    private val btc = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val eth = Asset(
        name = "Ethereum",
        ticker = "ETH"
    )

    private fun createQuote(
        asset: Asset,
        price: String = "90000.00",
        timestamp: Instant = now
    ): MarketQuote {

        val value = BigDecimal(price)

        return MarketQuote(
            assetId = asset.id,
            price = value,
            high = value,
            low = value,
            timestamp = timestamp
        )
    }

    private fun registerAsset(
        asset: Asset,
        price: String = "90000.00"
    ) {
        assetRepository.save(asset)
        marketDataProvider.setQuote(
            createQuote(asset, price)
        )
    }

    @Test
    fun `should capture snapshot with one asset`() {

        registerAsset(btc)

        val snapshot = service.capture()

        assertEquals(1, snapshot.size())
        assertTrue(snapshot.containsAsset(btc.id))
    }

    @Test
    fun `should capture snapshot with multiple assets`() {

        registerAsset(btc)
        registerAsset(eth, "3500.00")

        val snapshot = service.capture()

        assertEquals(2, snapshot.size())
        assertTrue(snapshot.containsAsset(btc.id))
        assertTrue(snapshot.containsAsset(eth.id))
    }

    @Test
    fun `should reject snapshot without registered assets`() {

        val exception = assertFailsWith<IllegalStateException> {
            service.capture()
        }

        assertEquals(
            "No assets available for market snapshot",
            exception.message
        )
    }

    @Test
    fun `should reject snapshot without market quote`() {

        assetRepository.save(btc)

        val exception = assertFailsWith<IllegalStateException> {
            service.capture()
        }

        assertEquals(
            "Market quote unavailable for BTC",
            exception.message
        )
    }

    @Test
    fun `should reject partially available market data`() {

        registerAsset(btc)
        assetRepository.save(eth)

        val exception = assertFailsWith<IllegalStateException> {
            service.capture()
        }

        assertEquals(
            "Market quote unavailable for ETH",
            exception.message
        )
    }

    @Test
    fun `should reject quote belonging to another asset`() {

        assetRepository.save(btc)

        val invalidProvider = object : MarketDataProvider {

            override fun getQuote(assetId: UUID): MarketQuote {
                return createQuote(eth)
            }
        }

        val invalidService = MarketSnapshotService(
            assetRepository,
            invalidProvider,
            clock
        )

        val exception = assertFailsWith<IllegalStateException> {
            invalidService.capture()
        }

        assertEquals(
            "Invalid market quote for BTC",
            exception.message
        )
    }

    @Test
    fun `should preserve market price precision`() {

        val price = "47150.123456789"

        registerAsset(btc, price)

        val snapshot = service.capture()

        assertEquals(
            BigDecimal(price),
            snapshot.getQuote(btc.id)?.price
        )
    }

    @Test
    fun `should use injected clock for snapshot timestamp`() {

        registerAsset(btc)

        val snapshot = service.capture()

        assertEquals(now, snapshot.timestamp)
    }

    @Test
    fun `should preserve original market quote timestamp`() {

        val quoteTimestamp = now.minusSeconds(10)

        assetRepository.save(btc)

        marketDataProvider.setQuote(
            createQuote(
                asset = btc,
                timestamp = quoteTimestamp
            )
        )

        val snapshot = service.capture()

        assertEquals(
            quoteTimestamp,
            snapshot.getQuote(btc.id)?.timestamp
        )

        assertEquals(now, snapshot.timestamp)
    }

    @Test
    fun `should generate unique round id for each capture`() {

        registerAsset(btc)

        val first = service.capture()
        val second = service.capture()

        assertNotEquals(first.roundId, second.roundId)
    }

    @Test
    fun `should not modify previous snapshot when price changes`() {

        registerAsset(btc, "90000.00")

        val first = service.capture()

        marketDataProvider.setQuote(
            createQuote(btc, "91000.00")
        )

        val second = service.capture()

        assertEquals(
            BigDecimal("90000.00"),
            first.getQuote(btc.id)?.price
        )

        assertEquals(
            BigDecimal("91000.00"),
            second.getQuote(btc.id)?.price
        )
    }

    @Test
    fun `should capture assets in ticker order`() {

        registerAsset(eth, "3500.00")
        registerAsset(btc)

        val snapshot = service.capture()

        assertEquals(
            listOf(btc.id, eth.id),
            snapshot.getQuotes().map { it.assetId }
        )
    }

    @Test
    fun `should request each asset quote exactly once`() {

        assetRepository.save(btc)
        assetRepository.save(eth)

        val requests = mutableListOf<UUID>()

        val provider = object : MarketDataProvider {

            override fun getQuote(assetId: UUID): MarketQuote? {

                requests.add(assetId)

                return when (assetId) {
                    btc.id -> createQuote(btc)
                    eth.id -> createQuote(eth, "3500.00")
                    else -> null
                }
            }
        }

        val snapshotService = MarketSnapshotService(
            assetRepository,
            provider,
            clock
        )

        snapshotService.capture()

        assertEquals(
            listOf(btc.id, eth.id),
            requests
        )
    }
}