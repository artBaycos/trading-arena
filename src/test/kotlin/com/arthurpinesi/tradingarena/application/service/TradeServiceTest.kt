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
        assetRepository = assetRepository,
        portfolioRepository = portfolioRepository,
        positionRepository = positionRepository,
        tradeRepository = tradeRepository,
        marketDataProvider = marketDataProvider,
        transactionExecutor = InMemoryTransactionExecutor()
    )

    private val asset = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val portfolio = Portfolio(
        agentId = UUID.randomUUID(),
        initialBalance = BigDecimal("1000.00")
    )

    @BeforeTest
    fun setup() {
        assetRepository.save(asset)
        portfolioRepository.save(portfolio)

        updatePrice("100.00")
    }

    private fun updatePrice(price: String) {

        val value = BigDecimal(price)

        marketDataProvider.setQuote(
            MarketQuote(
                assetId = asset.id,
                price = value,
                high = value,
                low = value,
                timestamp = Instant.now()
            )
        )
    }

    private fun command(quantity: String): TradeCommand {
        return TradeCommand(
            portfolioId = portfolio.id,
            assetId = asset.id,
            quantity = BigDecimal(quantity)
        )
    }

    private fun currentPortfolio(): Portfolio {
        return assertNotNull(
            portfolioRepository.findById(portfolio.id)
        )
    }

    private fun currentPosition(): Position {
        return assertNotNull(
            positionRepository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )
    }

    private fun assertDecimal(
        expected: String,
        actual: BigDecimal
    ) {
        assertEquals(
            0,
            BigDecimal(expected).compareTo(actual),
            "Expected $expected but was $actual"
        )
    }

    @Test
    fun `should execute buy order`() {

        val trade = service.buy(command("2"))

        assertEquals(TradeSide.BUY, trade.side)

        assertDecimal("2", trade.quantity)
        assertDecimal("100", trade.price)
        assertDecimal("200", trade.totalAmount)
        assertDecimal("800", currentPortfolio().balance)
        assertDecimal("2", currentPosition().quantity)
        assertDecimal("100", currentPosition().averagePrice)
        assertDecimal("0", trade.realizedProfit)

        assertEquals(1, tradeRepository.findAll().size)
    }

    @Test
    fun `should reject buy with insufficient balance`() {

        val exception = assertFailsWith<IllegalArgumentException> {
            service.buy(command("11"))
        }

        assertEquals(
            "Insufficient balance",
            exception.message
        )

        assertDecimal("1000", currentPortfolio().balance)

        assertNull(
            positionRepository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should allow buy using entire balance`() {

        service.buy(command("10"))

        assertDecimal("0", currentPortfolio().balance)
        assertDecimal("10", currentPosition().quantity)

        assertEquals(1, tradeRepository.findAll().size)
    }

    @Test
    fun `should reuse existing position`() {

        service.buy(command("2"))

        val originalPositionId = currentPosition().id

        service.buy(command("3"))

        val position = currentPosition()

        assertEquals(originalPositionId, position.id)

        assertDecimal("5", position.quantity)
        assertDecimal("500", currentPortfolio().balance)

        assertEquals(
            1,
            positionRepository.findAllByPortfolioId(
                portfolio.id
            ).size
        )

        assertEquals(2, tradeRepository.findAll().size)
    }

    @Test
    fun `should calculate weighted average price`() {

        service.buy(command("2"))

        updatePrice("200")

        service.buy(command("2"))

        val position = currentPosition()

        assertDecimal("4", position.quantity)
        assertDecimal("150", position.averagePrice)
        assertDecimal("600", position.totalCost())
        assertDecimal("400", currentPortfolio().balance)
    }

    @Test
    fun `should execute sell order with profit`() {

        service.buy(command("5"))

        updatePrice("150")

        val trade = service.sell(command("2"))

        assertEquals(TradeSide.SELL, trade.side)

        assertDecimal("2", trade.quantity)
        assertDecimal("150", trade.price)
        assertDecimal("300", trade.totalAmount)
        assertDecimal("100", trade.realizedProfit)

        assertDecimal("800", currentPortfolio().balance)
        assertDecimal("3", currentPosition().quantity)
        assertDecimal("100", currentPosition().averagePrice)
        assertDecimal("100", currentPosition().realizedProfit)

        assertEquals(2, tradeRepository.findAll().size)
    }

    @Test
    fun `should execute sell order with loss`() {

        service.buy(command("5"))

        updatePrice("80")

        val trade = service.sell(command("2"))

        assertEquals(TradeSide.SELL, trade.side)

        assertDecimal("-40", trade.realizedProfit)
        assertDecimal("660", currentPortfolio().balance)
        assertDecimal("3", currentPosition().quantity)
        assertDecimal("-40", currentPosition().realizedProfit)
    }

    @Test
    fun `should reject sell without position`() {

        val exception = assertFailsWith<IllegalArgumentException> {
            service.sell(command("1"))
        }

        assertEquals("Position not found", exception.message)

        assertDecimal("1000", currentPortfolio().balance)

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject sell with insufficient quantity`() {

        service.buy(command("2"))

        val exception = assertFailsWith<IllegalArgumentException> {
            service.sell(command("3"))
        }

        assertEquals("Insufficient quantity", exception.message)

        assertDecimal("800", currentPortfolio().balance)
        assertDecimal("2", currentPosition().quantity)

        assertEquals(1, tradeRepository.findAll().size)
    }

    @Test
    fun `should close position when selling entire quantity`() {

        service.buy(command("5"))

        updatePrice("120")

        val trade = service.sell(command("5"))

        val position = currentPosition()

        assertTrue(position.isClosed())

        assertDecimal("0", position.quantity)
        assertDecimal("0", position.averagePrice)
        assertDecimal("0", position.totalCost())
        assertDecimal("100", position.realizedProfit)
        assertDecimal("100", trade.realizedProfit)
        assertDecimal("1100", currentPortfolio().balance)
    }

    @Test
    fun `should reject unknown portfolio`() {

        val exception = assertFailsWith<IllegalArgumentException> {

            service.buy(
                TradeCommand(
                    portfolioId = UUID.randomUUID(),
                    assetId = asset.id,
                    quantity = BigDecimal.ONE
                )
            )
        }

        assertEquals("Portfolio not found", exception.message)

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject unknown asset`() {

        val exception = assertFailsWith<IllegalArgumentException> {

            service.buy(
                TradeCommand(
                    portfolioId = portfolio.id,
                    assetId = UUID.randomUUID(),
                    quantity = BigDecimal.ONE
                )
            )
        }

        assertEquals("Asset not found", exception.message)

        assertDecimal("1000", currentPortfolio().balance)

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject trade without market quote`() {

        val anotherAsset = Asset(
            name = "Ethereum",
            ticker = "ETH"
        )

        assetRepository.save(anotherAsset)

        val exception = assertFailsWith<IllegalArgumentException> {

            service.buy(
                TradeCommand(
                    portfolioId = portfolio.id,
                    assetId = anotherAsset.id,
                    quantity = BigDecimal.ONE
                )
            )
        }

        assertEquals(
            "Market quote not available",
            exception.message
        )

        assertDecimal("1000", currentPortfolio().balance)

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject zero quantity`() {

        assertFailsWith<IllegalArgumentException> {
            command("0")
        }

        assertDecimal("1000", currentPortfolio().balance)

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should reject negative quantity`() {

        assertFailsWith<IllegalArgumentException> {
            command("-1")
        }

        assertDecimal("1000", currentPortfolio().balance)

        assertTrue(tradeRepository.findAll().isEmpty())
    }

    @Test
    fun `should prevent concurrent buys from overdrawing balance`() {

        val executor = Executors.newFixedThreadPool(2)

        val readyLatch = CountDownLatch(2)
        val startLatch = CountDownLatch(1)

        try {

            val futures = (1..2).map {

                executor.submit<Boolean> {

                    readyLatch.countDown()

                    check(
                        startLatch.await(5, TimeUnit.SECONDS)
                    )

                    try {

                        service.buy(command("7"))

                        true

                    } catch (exception: IllegalArgumentException) {

                        assertEquals(
                            "Insufficient balance",
                            exception.message
                        )

                        false
                    }
                }
            }

            assertTrue(
                readyLatch.await(5, TimeUnit.SECONDS)
            )

            startLatch.countDown()

            val results = futures.map {
                it.get(5, TimeUnit.SECONDS)
            }

            assertEquals(1, results.count { it })
            assertEquals(1, results.count { !it })

            assertDecimal("300", currentPortfolio().balance)
            assertDecimal("7", currentPosition().quantity)

            assertEquals(
                1,
                tradeRepository.findAll().size
            )

        } finally {

            startLatch.countDown()

            executor.shutdownNow()
        }
    }
}