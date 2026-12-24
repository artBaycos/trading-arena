package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.command.TradeCommand
import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import com.arthurpinesi.tradingarena.domain.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.*

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class TradeServiceConcurrencyTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var agentRepository: AgentRepository

    @Autowired
    private lateinit var assetRepository: AssetRepository

    @Autowired
    private lateinit var portfolioRepository: PortfolioRepository

    @Autowired
    private lateinit var positionRepository: PositionRepository

    @Autowired
    private lateinit var tradeRepository: TradeRepository

    @Autowired
    private lateinit var transactionExecutor: TransactionExecutor

    private lateinit var portfolio: Portfolio
    private lateinit var asset: Asset

    private lateinit var firstService: TradeService
    private lateinit var secondService: TradeService

    @BeforeTest
    fun setup() {

        transactionExecutor.execute {

            val agent = agentRepository.save(
                Agent(name = "Concurrency Agent ${UUID.randomUUID()}")
            )

            portfolio = portfolioRepository.save(
                Portfolio(
                    agentId = agent.id,
                    initialBalance = BigDecimal("1000")
                )
            )

            asset = assetRepository.save(
                Asset(
                    name = "Concurrency Asset",
                    ticker = UUID.randomUUID().toString().take(12)
                )
            )
        }

        val provider = object : MarketDataProvider {

            override fun getQuote(assetId: UUID): MarketQuote? {

                if (assetId != asset.id) return null

                return MarketQuote(
                    assetId = asset.id,
                    price = BigDecimal("100"),
                    high = BigDecimal("100"),
                    low = BigDecimal("100"),
                    timestamp = Instant.now()
                )
            }
        }

        firstService = createService(provider)
        secondService = createService(provider)
    }

    private fun createService(
        provider: MarketDataProvider
    ): TradeService {

        return TradeService(
            assetRepository,
            portfolioRepository,
            positionRepository,
            tradeRepository,
            provider,
            transactionExecutor
        )
    }

    private fun command(quantity: String): TradeCommand {

        return TradeCommand(
            portfolioId = portfolio.id,
            assetId = asset.id,
            quantity = BigDecimal(quantity)
        )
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

    private fun executeConcurrently(
        first: () -> Trade,
        second: () -> Trade
    ): List<Result<Trade>> {

        val executor = Executors.newFixedThreadPool(2)

        val ready = CountDownLatch(2)
        val start = CountDownLatch(1)

        try {

            val firstFuture = executor.submit<Result<Trade>> {

                ready.countDown()

                check(start.await(10, TimeUnit.SECONDS))

                runCatching { first() }
            }

            val secondFuture = executor.submit<Result<Trade>> {

                ready.countDown()

                check(start.await(10, TimeUnit.SECONDS))

                runCatching { second() }
            }

            assertTrue(
                ready.await(10, TimeUnit.SECONDS)
            )

            start.countDown()

            return listOf(
                firstFuture.get(30, TimeUnit.SECONDS),
                secondFuture.get(30, TimeUnit.SECONDS)
            )

        } finally {

            start.countDown()
            executor.shutdownNow()
        }
    }

    @Test
    fun `should prevent concurrent purchases exceeding balance`() {

        val results = executeConcurrently(
            first = { firstService.buy(command("7")) },
            second = { secondService.buy(command("7")) }
        )

        assertEquals(
            1,
            results.count { it.isSuccess }
        )

        val failure = results
            .single { it.isFailure }
            .exceptionOrNull()

        assertIs<IllegalArgumentException>(failure)

        assertEquals(
            "Insufficient balance",
            failure.message
        )

        val savedPortfolio = assertNotNull(
            portfolioRepository.findById(portfolio.id)
        )

        assertDecimal("300", savedPortfolio.balance)

        val position = assertNotNull(
            positionRepository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )

        assertDecimal("7", position.quantity)
        assertDecimal("700", position.totalCost())

        assertEquals(
            1,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }

    @Test
    fun `should preserve both concurrent valid purchases`() {

        val results = executeConcurrently(
            first = { firstService.buy(command("3")) },
            second = { secondService.buy(command("4")) }
        )

        assertTrue(
            results.all { it.isSuccess },
            results.toString()
        )

        val savedPortfolio = assertNotNull(
            portfolioRepository.findById(portfolio.id)
        )

        assertDecimal("300", savedPortfolio.balance)

        val position = assertNotNull(
            positionRepository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )

        assertDecimal("7", position.quantity)
        assertDecimal("700", position.totalCost())

        assertEquals(
            2,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }

    @Test
    fun `should prevent concurrent sales exceeding position`() {

        firstService.buy(command("5"))

        val results = executeConcurrently(
            first = { firstService.sell(command("4")) },
            second = { secondService.sell(command("4")) }
        )

        assertEquals(
            1,
            results.count { it.isSuccess }
        )

        val failure = results
            .single { it.isFailure }
            .exceptionOrNull()

        assertIs<IllegalArgumentException>(failure)

        assertEquals(
            "Insufficient quantity",
            failure.message
        )

        val savedPortfolio = assertNotNull(
            portfolioRepository.findById(portfolio.id)
        )

        assertDecimal("900", savedPortfolio.balance)

        val position = assertNotNull(
            positionRepository.findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
        )

        assertDecimal("1", position.quantity)
        assertDecimal("100", position.totalCost())

        assertEquals(
            2,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }
}