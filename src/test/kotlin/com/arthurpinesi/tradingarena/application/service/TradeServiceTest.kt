package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.command.TradeCommand
import com.arthurpinesi.tradingarena.domain.*
import com.arthurpinesi.tradingarena.infrastructure.persistence.memory.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.*

class TradeServiceTest {

    private val assetRepository = InMemoryAssetRepository()
    private val portfolioRepository = InMemoryPortfolioRepository()
    private val positionRepository = InMemoryPositionRepository()
    private val tradeRepository = InMemoryTradeRepository()
    private val marketDataProvider = FakeMarketDataProvider()

    private val service = TradeService(
        assetRepository,
        portfolioRepository,
        positionRepository,
        tradeRepository,
        marketDataProvider
    )

    private val asset = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val portfolio = Portfolio(
        agentId = UUID.randomUUID()
    )

    @BeforeTest
    fun setup() {
        assetRepository.save(asset)
        portfolioRepository.save(portfolio)
        setPrice("100")
    }

    private fun setPrice(price: String) {
        val amount = BigDecimal(price)

        marketDataProvider.setQuote(
            MarketQuote(
                assetId = asset.id,
                price = amount,
                high = amount,
                low = amount,
                timestamp = Instant.now()
            )
        )
    }

    private fun command(
        quantity: String
    ): TradeCommand {
        return TradeCommand(
            portfolioId = portfolio.id,
            assetId = asset.id,
            quantity = BigDecimal(quantity)
        )
    }

    private fun assertAmount(
        expected: String,
        actual: BigDecimal
    ) {
        assertEquals(
            0,
            BigDecimal(expected).compareTo(actual),
            "Expected $expected but was $actual"
        )
    }

    private fun getPosition(): Position {
        return assertNotNull(
            positionRepository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )
    }

    // BUY

    @Test
    fun `should execute buy successfully`() {
        val trade = service.buy(command("5"))

        assertEquals(TradeSide.BUY, trade.side)

        assertAmount("500", portfolio.balance)
        assertAmount("5", getPosition().quantity)
        assertAmount("100", getPosition().averagePrice)
        assertAmount("500", trade.totalAmount)

        assertEquals(1, tradeRepository.findAll().size)
    }

    @Test
    fun `should reject buy with insufficient balance`() {
        assertFailsWith<IllegalArgumentException> {
            service.buy(command("11"))
        }

        assertAmount("1000", portfolio.balance)

        assertTrue(
            positionRepository
                .findAllByPortfolioId(portfolio.id)
                .isEmpty()
        )

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should allow spending entire balance`() {
        service.buy(command("10"))

        assertAmount("0", portfolio.balance)
        assertAmount("10", getPosition().quantity)
    }

    @Test
    fun `should reuse existing position`() {
        service.buy(command("2"))
        service.buy(command("3"))

        assertAmount("5", getPosition().quantity)
        assertAmount("500", portfolio.balance)

        assertEquals(
            1,
            positionRepository
                .findAllByPortfolioId(portfolio.id)
                .size
        )

        assertEquals(2, tradeRepository.findAll().size)
    }

    @Test
    fun `should recalculate average price after buy`() {
        service.buy(command("2"))

        setPrice("150")

        service.buy(command("2"))

        assertAmount("4", getPosition().quantity)
        assertAmount("125", getPosition().averagePrice)
        assertAmount("500", portfolio.balance)
    }

    // SELL

    @Test
    fun `should execute sell with profit`() {
        service.buy(command("5"))

        setPrice("120")

        val trade = service.sell(command("2"))

        assertEquals(TradeSide.SELL, trade.side)

        assertAmount("740", portfolio.balance)
        assertAmount("3", getPosition().quantity)
        assertAmount("40", trade.realizedProfit)
        assertAmount("40", getPosition().realizedProfit)

        assertEquals(2, tradeRepository.findAll().size)
    }

    @Test
    fun `should execute sell with loss`() {
        service.buy(command("5"))

        setPrice("80")

        val trade = service.sell(command("2"))

        assertAmount("660", portfolio.balance)
        assertAmount("-40", trade.realizedProfit)
        assertAmount("3", getPosition().quantity)
    }

    @Test
    fun `should reject sell without position`() {
        assertFailsWith<IllegalArgumentException> {
            service.sell(command("1"))
        }

        assertAmount("1000", portfolio.balance)
        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject sell with insufficient quantity`() {
        service.buy(command("2"))

        assertFailsWith<IllegalArgumentException> {
            service.sell(command("3"))
        }

        assertAmount("2", getPosition().quantity)
        assertAmount("800", portfolio.balance)

        assertEquals(1, tradeRepository.findAll().size)
    }

    @Test
    fun `should close position after selling everything`() {
        service.buy(command("5"))

        setPrice("120")

        service.sell(command("5"))

        assertTrue(getPosition().isClosed())
        assertAmount("1100", portfolio.balance)
        assertAmount("100", getPosition().realizedProfit)
    }

    // VALIDATION

    @Test
    fun `should reject unknown portfolio`() {
        val invalidCommand = TradeCommand(
            portfolioId = UUID.randomUUID(),
            assetId = asset.id,
            quantity = BigDecimal.ONE
        )

        assertFailsWith<IllegalArgumentException> {
            service.buy(invalidCommand)
        }

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject unknown asset`() {
        val invalidCommand = TradeCommand(
            portfolioId = portfolio.id,
            assetId = UUID.randomUUID(),
            quantity = BigDecimal.ONE
        )

        assertFailsWith<IllegalArgumentException> {
            service.buy(invalidCommand)
        }

        assertAmount("1000", portfolio.balance)
        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject unavailable market quote`() {
        val otherAsset = Asset(
            name = "Ethereum",
            ticker = "ETH"
        )

        assetRepository.save(otherAsset)

        val invalidCommand = TradeCommand(
            portfolioId = portfolio.id,
            assetId = otherAsset.id,
            quantity = BigDecimal.ONE
        )

        assertFailsWith<IllegalArgumentException> {
            service.buy(invalidCommand)
        }

        assertAmount("1000", portfolio.balance)
        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject zero quantity`() {
        assertFailsWith<IllegalArgumentException> {
            command("0")
        }
    }

    @Test
    fun `should reject negative quantity`() {
        assertFailsWith<IllegalArgumentException> {
            command("-1")
        }
    }

    // CONCURRENCY

    @Test
    fun `should prevent concurrent overspending`() {
        val executor = Executors.newFixedThreadPool(2)

        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)

        try {
            val futures = (1..2).map {
                executor.submit<Boolean> {
                    ready.countDown()

                    check(start.await(5, TimeUnit.SECONDS))

                    try {
                        service.buy(command("7"))
                        true
                    } catch (e: IllegalArgumentException) {
                        false
                    }
                }
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS))

            start.countDown()

            val results = futures.map {
                it.get(5, TimeUnit.SECONDS)
            }

            assertEquals(1, results.count { it })
            assertEquals(1, results.count { !it })

            assertAmount("300", portfolio.balance)
            assertAmount("7", getPosition().quantity)

            assertEquals(1, tradeRepository.findAll().size)

            assertEquals(
                1,
                positionRepository
                    .findAllByPortfolioId(portfolio.id)
                    .size
            )

        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }
}