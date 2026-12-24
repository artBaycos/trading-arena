package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.command.TradeCommand
import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.TradeService
import com.arthurpinesi.tradingarena.domain.*
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class TradeServiceRollbackTest : PostgresIntegrationTest() {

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

    @Autowired
    private lateinit var entityManager: EntityManager

    private lateinit var portfolio: Portfolio
    private lateinit var asset: Asset

    private lateinit var service: TradeService
    private lateinit var failingService: TradeService

    @BeforeTest
    fun setup() {

        transactionExecutor.execute {

            val agent = agentRepository.save(
                Agent(name = "Rollback Agent ${UUID.randomUUID()}")
            )

            portfolio = portfolioRepository.save(
                Portfolio(
                    agentId = agent.id,
                    initialBalance = BigDecimal("1000")
                )
            )

            asset = assetRepository.save(
                Asset(
                    name = "Rollback Asset",
                    ticker = UUID.randomUUID().toString().take(12)
                )
            )
        }

        val marketDataProvider = object : MarketDataProvider {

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

        val failingRepository = object :
            TradeRepository by tradeRepository {

            override fun save(trade: Trade): Trade {

                tradeRepository.save(trade)

                entityManager.flush()

                throw IllegalStateException(
                    "Simulated financial failure"
                )
            }
        }

        service = TradeService(
            assetRepository,
            portfolioRepository,
            positionRepository,
            tradeRepository,
            marketDataProvider,
            transactionExecutor
        )

        failingService = TradeService(
            assetRepository,
            portfolioRepository,
            positionRepository,
            failingRepository,
            marketDataProvider,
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

    private fun currentPortfolio(): Portfolio {

        return assertNotNull(
            portfolioRepository.findById(portfolio.id)
        )
    }

    private fun currentPosition(): Position? {

        return positionRepository.findByPortfolioIdAndAssetId(
            portfolio.id,
            asset.id
        )
    }

    @Test
    fun `should commit successful buy operation`() {

        service.buy(command("2"))

        assertDecimal("800", currentPortfolio().balance)

        val position = assertNotNull(currentPosition())

        assertDecimal("2", position.quantity)
        assertDecimal("200", position.totalCost())

        assertEquals(
            1,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }

    @Test
    fun `should rollback buy when trade persistence fails`() {

        val exception = assertFailsWith<IllegalStateException> {

            failingService.buy(command("2"))
        }

        assertEquals(
            "Simulated financial failure",
            exception.message
        )

        assertDecimal("1000", currentPortfolio().balance)

        assertNull(currentPosition())

        assertTrue(
            tradeRepository.findAllByPortfolioId(portfolio.id)
                .isEmpty()
        )
    }

    @Test
    fun `should rollback buy on existing position`() {

        service.buy(command("2"))

        assertFailsWith<IllegalStateException> {

            failingService.buy(command("3"))
        }

        assertDecimal("800", currentPortfolio().balance)

        val position = assertNotNull(currentPosition())

        assertDecimal("2", position.quantity)
        assertDecimal("100", position.averagePrice)
        assertDecimal("200", position.totalCost())

        assertEquals(
            1,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }

    @Test
    fun `should rollback sell when trade persistence fails`() {

        service.buy(command("5"))

        assertFailsWith<IllegalStateException> {

            failingService.sell(command("2"))
        }

        assertDecimal("500", currentPortfolio().balance)

        val position = assertNotNull(currentPosition())

        assertDecimal("5", position.quantity)
        assertDecimal("100", position.averagePrice)
        assertDecimal("500", position.totalCost())
        assertDecimal("0", position.realizedProfit)

        assertEquals(
            1,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }

    @Test
    fun `should rollback complete position liquidation`() {

        service.buy(command("5"))

        assertFailsWith<IllegalStateException> {

            failingService.sell(command("5"))
        }

        assertDecimal("500", currentPortfolio().balance)

        val position = assertNotNull(currentPosition())

        assertFalse(position.isClosed())

        assertDecimal("5", position.quantity)
        assertDecimal("500", position.totalCost())

        assertEquals(
            1,
            tradeRepository.findAllByPortfolioId(portfolio.id).size
        )
    }
}