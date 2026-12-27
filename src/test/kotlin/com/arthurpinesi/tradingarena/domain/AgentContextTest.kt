package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class AgentContextTest {

    private val agentId = UUID.randomUUID()
    private val portfolioId = UUID.randomUUID()
    private val roundId = UUID.randomUUID()

    private val now =
        Instant.parse("2026-12-26T20:00:00Z")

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
        price: String
    ): MarketQuote {

        val value = BigDecimal(price)

        return MarketQuote(
            assetId = asset.id,
            price = value,
            high = value,
            low = value,
            timestamp = now
        )
    }

    private fun createMarketSnapshot(): MarketSnapshot {

        return MarketSnapshot(
            quotes = listOf(
                createQuote(btc, "95000"),
                createQuote(eth, "4000")
            ),
            timestamp = now,
            roundId = roundId
        )
    }

    private fun createPosition(): PositionSnapshot {

        return PositionSnapshot(
            assetId = btc.id,
            ticker = "BTC",
            quantity = BigDecimal("0.005"),
            averagePrice = BigDecimal("90000"),
            acquisitionCost = BigDecimal("450"),
            currentPrice = BigDecimal("95000"),
            realizedProfit = BigDecimal.ZERO
        )
    }

    private fun createPortfolio(
        ownerId: UUID = agentId,
        positions: List<PositionSnapshot> =
            listOf(createPosition())
    ): PortfolioSnapshot {

        return PortfolioSnapshot(
            portfolioId = portfolioId,
            agentId = ownerId,
            balance = BigDecimal("550"),
            positions = positions
        )
    }

    private fun createContext(
        name: String = "Kaori",
        ownerId: UUID = agentId,
        market: MarketSnapshot =
            createMarketSnapshot(),
        portfolio: PortfolioSnapshot =
            createPortfolio(),
        assets: List<Asset> = listOf(btc, eth)
    ): AgentContext {

        return AgentContext(
            agentId = ownerId,
            agentName = name,
            marketSnapshot = market,
            portfolio = portfolio,
            assets = assets
        )
    }

    @Test
    fun `should create valid agent context`() {

        val context = createContext()

        assertEquals(agentId, context.agentId)
        assertEquals("Kaori", context.agentName)
        assertEquals(portfolioId, context.portfolio.portfolioId)
        assertEquals(2, context.getAssets().size)
    }

    @Test
    fun `should preserve market snapshot reference`() {

        val market = createMarketSnapshot()

        val context = createContext(
            market = market
        )

        assertSame(market, context.marketSnapshot)
    }

    @Test
    fun `should expose market round id`() {

        val context = createContext()

        assertEquals(roundId, context.roundId)
    }

    @Test
    fun `should expose portfolio snapshot`() {

        val portfolio = createPortfolio()

        val context = createContext(
            portfolio = portfolio
        )

        assertSame(portfolio, context.portfolio)
    }

    @Test
    fun `should reject blank agent name`() {

        assertFailsWith<IllegalArgumentException> {
            createContext(name = " ")
        }
    }

    @Test
    fun `should reject portfolio from another agent`() {

        val foreignPortfolio = createPortfolio(
            ownerId = UUID.randomUUID()
        )

        val exception =
            assertFailsWith<IllegalArgumentException> {
                createContext(
                    portfolio = foreignPortfolio
                )
            }

        assertEquals(
            "Portfolio does not belong to agent",
            exception.message
        )
    }

    @Test
    fun `should reject duplicated assets`() {

        assertFailsWith<IllegalArgumentException> {
            createContext(
                assets = listOf(btc, btc, eth)
            )
        }
    }

    @Test
    fun `should reject asset missing from context`() {

        assertFailsWith<IllegalArgumentException> {
            createContext(
                assets = listOf(btc)
            )
        }
    }

    @Test
    fun `should reject asset missing from market snapshot`() {

        val sol = Asset(
            name = "Solana",
            ticker = "SOL"
        )

        assertFailsWith<IllegalArgumentException> {
            createContext(
                assets = listOf(btc, eth, sol)
            )
        }
    }

    @Test
    fun `should reject position with unknown asset`() {

        val position = createPosition().copy(
            assetId = UUID.randomUUID()
        )

        assertFailsWith<IllegalArgumentException> {
            createContext(
                portfolio = createPortfolio(
                    positions = listOf(position)
                )
            )
        }
    }

    @Test
    fun `should reject position with incorrect ticker`() {

        val position = createPosition().copy(
            ticker = "ETH"
        )

        assertFailsWith<IllegalArgumentException> {
            createContext(
                portfolio = createPortfolio(
                    positions = listOf(position)
                )
            )
        }
    }

    @Test
    fun `should reject position with inconsistent market price`() {

        val position = createPosition().copy(
            currentPrice = BigDecimal("96000")
        )

        assertFailsWith<IllegalArgumentException> {
            createContext(
                portfolio = createPortfolio(
                    positions = listOf(position)
                )
            )
        }
    }

    @Test
    fun `should accept equivalent prices with different scales`() {

        val position = createPosition().copy(
            currentPrice = BigDecimal("95000.0000")
        )

        val context = createContext(
            portfolio = createPortfolio(
                positions = listOf(position)
            )
        )

        assertNotNull(
            context.portfolio.getPosition(btc.id)
        )
    }

    @Test
    fun `should support agent without open positions`() {

        val context = createContext(
            portfolio = createPortfolio(
                positions = emptyList()
            )
        )

        assertTrue(
            context.portfolio.getPositions().isEmpty()
        )
    }

    @Test
    fun `should find asset by id`() {

        val context = createContext()

        assertEquals(btc, context.getAsset(btc.id))
    }

    @Test
    fun `should return null for unknown asset id`() {

        val context = createContext()

        assertNull(
            context.getAsset(UUID.randomUUID())
        )
    }

    @Test
    fun `should find asset by ticker`() {

        val context = createContext()

        assertEquals(
            btc,
            context.getAssetByTicker("BTC")
        )
    }

    @Test
    fun `should find asset by ticker ignoring case`() {

        val context = createContext()

        assertEquals(
            eth,
            context.getAssetByTicker("eth")
        )
    }

    @Test
    fun `should return null for unknown ticker`() {

        val context = createContext()

        assertNull(
            context.getAssetByTicker("SOL")
        )
    }

    @Test
    fun `should return all available assets`() {

        val context = createContext()

        assertEquals(
            setOf(btc, eth),
            context.getAssets().toSet()
        )
    }

    @Test
    fun `should protect context from original asset list changes`() {

        val assets = mutableListOf(btc, eth)

        val context = createContext(
            assets = assets
        )

        assets.clear()

        assertEquals(2, context.getAssets().size)
        assertEquals(btc, context.getAsset(btc.id))
    }

    @Test
    fun `should protect context from returned asset list changes`() {

        val context = createContext()

        val assets = context.getAssets()

        if (assets is MutableList<Asset>) {
            assets.clear()
        }

        assertEquals(2, context.getAssets().size)
    }

    @Test
    fun `should share market snapshot between agents`() {

        val market = createMarketSnapshot()
        val yukiId = UUID.randomUUID()

        val kaori = createContext(
            market = market
        )

        val yuki = createContext(
            name = "Yuki",
            ownerId = yukiId,
            market = market,
            portfolio = PortfolioSnapshot(
                portfolioId = UUID.randomUUID(),
                agentId = yukiId,
                balance = BigDecimal("1000"),
                positions = emptyList()
            )
        )

        assertSame(
            kaori.marketSnapshot,
            yuki.marketSnapshot
        )

        assertEquals(kaori.roundId, yuki.roundId)

        assertNotEquals(
            kaori.portfolio.portfolioId,
            yuki.portfolio.portfolioId
        )

        assertNotEquals(
            kaori.agentId,
            yuki.agentId
        )

        assertEquals(
            1,
            kaori.portfolio.getPositions().size
        )

        assertTrue(
            yuki.portfolio.getPositions().isEmpty()
        )
    }
}