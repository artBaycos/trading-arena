package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceException
import org.springframework.beans.factory.annotation.Autowired
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.test.*

class PostgresTradeRepositoryTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var repository: TradeRepository

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Autowired
    private lateinit var portfolioRepository: PortfolioRepository

    @Autowired
    private lateinit var assetRepository: AssetRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private lateinit var portfolio: Portfolio
    private lateinit var asset: Asset

    @BeforeTest
    fun setup() {

        portfolio = createPortfolio()

        asset = assetRepository.save(
            Asset(
                name = "Test Bitcoin",
                ticker = UUID.randomUUID().toString().take(12)
            )
        )

        flushAndClear()
    }

    private fun createPortfolio(): Portfolio {

        val agent = agentRepository.save(
            Agent(name = "Test Agent ${UUID.randomUUID()}")
        )

        return portfolioRepository.save(
            Portfolio(agentId = agent.id)
        )
    }

    private fun createTrade(
        portfolioId: UUID = portfolio.id,
        side: TradeSide = TradeSide.BUY,
        quantity: String = "2",
        price: String = "100",
        profit: String = "0",
        timestamp: Instant = Instant.now()
            .truncatedTo(ChronoUnit.MICROS)
    ): Trade {

        return Trade(
            portfolioId = portfolioId,
            assetId = asset.id,
            side = side,
            quantity = BigDecimal(quantity),
            price = BigDecimal(price),
            realizedProfit = BigDecimal(profit),
            timestamp = timestamp
        )
    }

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    private fun assertDecimal(
        expected: String,
        actual: BigDecimal
    ) {
        assertEquals(
            0,
            BigDecimal(expected).compareTo(actual)
        )
    }

    @Test
    fun `should persist buy trade`() {

        val trade = repository.save(createTrade())

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(trade.id)
        )

        assertEquals(trade.id, saved.id)
        assertEquals(portfolio.id, saved.portfolioId)
        assertEquals(asset.id, saved.assetId)
        assertEquals(TradeSide.BUY, saved.side)
        assertEquals(trade.timestamp, saved.timestamp)

        assertDecimal("2", saved.quantity)
        assertDecimal("100", saved.price)
        assertDecimal("200", saved.totalAmount)
        assertDecimal("0", saved.realizedProfit)
    }

    @Test
    fun `should persist sell trade with profit`() {

        val trade = repository.save(
            createTrade(
                side = TradeSide.SELL,
                price = "150",
                profit = "100"
            )
        )

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(trade.id)
        )

        assertEquals(TradeSide.SELL, saved.side)
        assertDecimal("300", saved.totalAmount)
        assertDecimal("100", saved.realizedProfit)
    }

    @Test
    fun `should persist sell trade with loss`() {

        val trade = repository.save(
            createTrade(
                side = TradeSide.SELL,
                price = "80",
                profit = "-40"
            )
        )

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(trade.id)
        )

        assertDecimal("-40", saved.realizedProfit)
    }

    @Test
    fun `should return null when trade does not exist`() {

        assertNull(
            repository.findById(UUID.randomUUID())
        )
    }

    @Test
    fun `should preserve decimal precision`() {

        val trade = repository.save(
            createTrade(
                quantity = "0.000123456789",
                price = "47150.12345678"
            )
        )

        flushAndClear()

        val saved = assertNotNull(
            repository.findById(trade.id)
        )

        assertDecimal(
            "0.000123456789",
            saved.quantity
        )

        assertDecimal(
            "47150.12345678",
            saved.price
        )

        assertEquals(
            0,
            trade.totalAmount.compareTo(saved.totalAmount)
        )
    }

    @Test
    fun `should find trades by portfolio`() {

        val anotherPortfolio = createPortfolio()

        val first = repository.save(createTrade())
        val second = repository.save(createTrade())

        repository.save(
            createTrade(
                portfolioId = anotherPortfolio.id
            )
        )

        flushAndClear()

        val trades = repository.findAllByPortfolioId(
            portfolio.id
        )

        assertEquals(2, trades.size)

        assertEquals(
            setOf(first.id, second.id),
            trades.map { it.id }.toSet()
        )
    }

    @Test
    fun `should return empty list for portfolio without trades`() {

        assertTrue(
            repository.findAllByPortfolioId(
                portfolio.id
            ).isEmpty()
        )
    }

    @Test
    fun `should return trades in chronological order`() {

        val now = Instant.now()
            .truncatedTo(ChronoUnit.MICROS)

        val latest = repository.save(
            createTrade(timestamp = now)
        )

        val oldest = repository.save(
            createTrade(timestamp = now.minusSeconds(60))
        )

        flushAndClear()

        val trades = repository.findAllByPortfolioId(
            portfolio.id
        )

        assertEquals(
            listOf(oldest.id, latest.id),
            trades.map { it.id }
        )
    }

    @Test
    fun `should find all trades`() {

        val first = repository.save(createTrade())
        val second = repository.save(createTrade())

        flushAndClear()

        val trades = repository.findAll()

        assertTrue(trades.any { it.id == first.id })
        assertTrue(trades.any { it.id == second.id })
    }

    @Test
    fun `should reject duplicate trade id`() {

        val trade = repository.save(createTrade())

        flushAndClear()

        assertFailsWith<PersistenceException> {

            repository.save(trade)

            entityManager.flush()
        }
    }
}