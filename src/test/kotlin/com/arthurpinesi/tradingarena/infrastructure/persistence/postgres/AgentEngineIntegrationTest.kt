package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.*
import com.arthurpinesi.tradingarena.domain.*
import com.arthurpinesi.tradingarena.infrastructure.market.SimulatedMarketDataProvider
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AgentEngineIntegrationTest : PostgresIntegrationTest() {

    @Autowired
    lateinit var agentEngine: AgentEngine

    @Autowired
    lateinit var contextService: AgentContextService

    @Autowired
    lateinit var riskValidator: RiskValidator

    @Autowired
    lateinit var tradeService: TradeService

    @Autowired
    lateinit var transactionExecutor: TransactionExecutor

    @Autowired
    lateinit var agentRepository: AgentRepository

    @Autowired
    lateinit var assetRepository: AssetRepository

    @Autowired
    lateinit var portfolioRepository: PortfolioRepository

    @Autowired
    lateinit var positionRepository: PositionRepository

    @Autowired
    lateinit var tradeRepository: TradeRepository

    @Autowired
    lateinit var decisionRepository: DecisionRepository

    @Autowired
    lateinit var marketDataProvider: MarketDataProvider

    private lateinit var agent: Agent
    private lateinit var asset: Asset
    private lateinit var portfolio: Portfolio

    @BeforeEach
    fun setup() {
        agent = agentRepository.save(
            Agent(name = "Test-${UUID.randomUUID()}")
        )

        asset = requireNotNull(
            assetRepository.findByTicker("BTC")
        )

        portfolio = portfolioRepository.save(
            Portfolio(
                agentId = agent.id,
                initialBalance = BigDecimal("1000")
            )
        )

        setPrice("100")
    }

    private fun setPrice(price: String) {
        val provider =
            marketDataProvider as SimulatedMarketDataProvider

        provider.updatePrice(
            asset.id,
            BigDecimal(price)
        )
    }

    private fun snapshot(): MarketSnapshot {
        val quotes = assetRepository.findAll().map {
            requireNotNull(
                marketDataProvider.getQuote(it.id)
            )
        }

        return MarketSnapshot(quotes)
    }

    private fun strategy(
        action: AgentAction,
        quantity: String = "0"
    ): AgentStrategy {

        return object : AgentStrategy {

            override fun decide(
                context: AgentContext
            ): AgentDecision {

                return AgentDecision(
                    agentId = context.agentId,
                    roundId = context.roundId,
                    action = action,
                    assetId = if (action == AgentAction.HOLD)
                        null else asset.id,
                    quantity = BigDecimal(quantity),
                    confidence = BigDecimal("0.90"),
                    reasoning = "Integration test decision"
                )
            }
        }
    }

    private fun assertDecimal(
        expected: String,
        actual: BigDecimal
    ) {
        assertEquals(
            0,
            BigDecimal(expected).compareTo(actual),
            "Expected $expected but received $actual"
        )
    }

    private fun balance(): BigDecimal {
        return requireNotNull(
            portfolioRepository.findById(portfolio.id)
        ).balance
    }

    private fun position(): Position? {
        return positionRepository
            .findByPortfolioIdAndAssetId(
                portfolio.id,
                asset.id
            )
    }

    private fun trades(): List<Trade> {
        return tradeRepository
            .findAllByPortfolioId(portfolio.id)
    }

    @Test
    fun `should execute buy and persist decision`() {

        val market = snapshot()

        val result = agentEngine.execute(
            agent.id,
            market,
            strategy(AgentAction.BUY, "3")
        )

        assertEquals(
            DecisionStatus.EXECUTED,
            result.status
        )

        assertNotNull(result.tradeId)

        assertDecimal("700", balance())

        val position = assertNotNull(position())

        assertDecimal("3", position.quantity)
        assertDecimal("100", position.averagePrice)

        assertEquals(1, trades().size)
        assertEquals(TradeSide.BUY, trades().single().side)

        val persisted = assertNotNull(
            decisionRepository.findByAgentIdAndRoundId(
                agent.id,
                market.roundId
            )
        )

        assertEquals(
            DecisionStatus.EXECUTED,
            persisted.status
        )

        assertEquals(result.tradeId, persisted.tradeId)
    }

    @Test
    fun `should execute sell and calculate profit`() {

        agentEngine.execute(
            agent.id,
            snapshot(),
            strategy(AgentAction.BUY, "3")
        )

        setPrice("150")

        val result = agentEngine.execute(
            agent.id,
            snapshot(),
            strategy(AgentAction.SELL, "2")
        )

        assertEquals(
            DecisionStatus.EXECUTED,
            result.status
        )

        assertDecimal("1000", balance())

        val position = assertNotNull(position())

        assertDecimal("1", position.quantity)
        assertDecimal("100", position.realizedProfit)

        assertEquals(2, trades().size)

        val trade = assertNotNull(
            tradeRepository.findById(
                requireNotNull(result.tradeId)
            )
        )

        assertEquals(TradeSide.SELL, trade.side)
        assertDecimal("100", trade.realizedProfit)
    }

    @Test
    fun `should persist hold without creating trade`() {

        val market = snapshot()

        val result = agentEngine.execute(
            agent.id,
            market,
            strategy(AgentAction.HOLD)
        )

        assertEquals(DecisionStatus.HELD, result.status)
        assertNull(result.tradeId)

        assertDecimal("1000", balance())
        assertNull(position())
        assertTrue(trades().isEmpty())

        val persisted = assertNotNull(
            decisionRepository.findByAgentIdAndRoundId(
                agent.id,
                market.roundId
            )
        )

        assertEquals(DecisionStatus.HELD, persisted.status)
    }

    @Test
    fun `should reject buy with insufficient balance`() {

        val result = agentEngine.execute(
            agent.id,
            snapshot(),
            strategy(AgentAction.BUY, "11")
        )

        assertEquals(
            DecisionStatus.REJECTED,
            result.status
        )

        assertNotNull(result.executionError)
        assertNull(result.tradeId)

        assertDecimal("1000", balance())
        assertNull(position())
        assertTrue(trades().isEmpty())
    }

    @Test
    fun `should reject sell without position`() {

        val result = agentEngine.execute(
            agent.id,
            snapshot(),
            strategy(AgentAction.SELL, "1")
        )

        assertEquals(
            DecisionStatus.REJECTED,
            result.status
        )

        assertNotNull(result.executionError)
        assertDecimal("1000", balance())
        assertTrue(trades().isEmpty())
    }

    @Test
    fun `should reject sell above available quantity`() {

        agentEngine.execute(
            agent.id,
            snapshot(),
            strategy(AgentAction.BUY, "3")
        )

        val result = agentEngine.execute(
            agent.id,
            snapshot(),
            strategy(AgentAction.SELL, "4")
        )

        assertEquals(
            DecisionStatus.REJECTED,
            result.status
        )

        assertDecimal("700", balance())

        assertDecimal(
            "3",
            assertNotNull(position()).quantity
        )

        assertEquals(1, trades().size)
    }

    @Test
    fun `should not execute same round twice`() {

        val market = snapshot()

        val first = agentEngine.execute(
            agent.id,
            market,
            strategy(AgentAction.BUY, "3")
        )

        val second = agentEngine.execute(
            agent.id,
            market,
            strategy(AgentAction.BUY, "5")
        )

        assertEquals(
            DecisionStatus.EXECUTED,
            first.status
        )

        assertEquals(first.decision.id, second.decision.id)
        assertEquals(first.tradeId, second.tradeId)

        assertDecimal("700", balance())
        assertEquals(1, trades().size)

        assertEquals(
            1,
            decisionRepository.findAllByRoundId(
                market.roundId
            ).size
        )
    }

    @Test
    fun `should rollback trade when decision persistence fails`() {

        val failingRepository =
            object : DecisionRepository by decisionRepository {

                override fun save(
                    result: DecisionResult
                ): DecisionResult {

                    val saved = decisionRepository.save(result)

                    if (result.status == DecisionStatus.EXECUTED) {
                        throw IllegalStateException(
                            "Simulated persistence failure"
                        )
                    }

                    return saved
                }
            }

        val failingEngine = AgentEngine(
            contextService,
            riskValidator,
            tradeService,
            failingRepository,
            transactionExecutor
        )

        val market = snapshot()

        val result = failingEngine.execute(
            agent.id,
            market,
            strategy(AgentAction.BUY, "3")
        )

        assertEquals(
            DecisionStatus.FAILED,
            result.status
        )

        assertNull(result.tradeId)
        assertNotNull(result.executionError)

        assertDecimal("1000", balance())
        assertNull(position())
        assertTrue(trades().isEmpty())

        val persisted = assertNotNull(
            decisionRepository.findByAgentIdAndRoundId(
                agent.id,
                market.roundId
            )
        )

        assertEquals(
            DecisionStatus.FAILED,
            persisted.status
        )

        assertNull(persisted.tradeId)
    }
}