package com.arthurpinesi.tradingarena.infrastructure.scheduler

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.application.service.*
import com.arthurpinesi.tradingarena.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.*

class TradingSchedulerTest {

    private lateinit var agentRepository: AgentRepository
    private lateinit var snapshotService: MarketSnapshotService
    private lateinit var agentEngine: AgentEngine
    private lateinit var agentStrategy: AgentStrategy
    private lateinit var scheduler: TradingScheduler

    private val kaori = Agent(name = "Kaori")
    private val yuki = Agent(name = "Yuki")
    private val suzuka = Agent(name = "Suzuka")

    private val btc = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private lateinit var snapshot: MarketSnapshot

    @BeforeEach
    fun setup() {

        agentRepository = mock(AgentRepository::class.java)
        snapshotService = mock(MarketSnapshotService::class.java)
        agentEngine = mock(AgentEngine::class.java)
        agentStrategy = mock(AgentStrategy::class.java)

        scheduler = TradingScheduler(
            agentRepository,
            snapshotService,
            agentEngine,
            agentStrategy
        )

        snapshot = MarketSnapshot(
            quotes = listOf(
                MarketQuote(
                    assetId = btc.id,
                    price = BigDecimal("50000"),
                    high = BigDecimal("52000"),
                    low = BigDecimal("48000"),
                    timestamp = Instant.now()
                )
            )
        )

        `when`(snapshotService.capture())
            .thenReturn(snapshot)

        `when`(agentRepository.findAll())
            .thenReturn(listOf(kaori, yuki, suzuka))

        listOf(kaori, yuki, suzuka).forEach { agent ->

            `when`(
                agentEngine.execute(
                    agent.id,
                    snapshot,
                    agentStrategy
                )
            ).thenReturn(heldDecision(agent))
        }
    }

    private fun heldDecision(agent: Agent): DecisionResult {

        return DecisionResult(
            decision = AgentDecision(
                agentId = agent.id,
                roundId = snapshot.roundId,
                action = AgentAction.HOLD,
                confidence = BigDecimal("0.85"),
                reasoning = "Scheduler test decision"
            ),
            status = DecisionStatus.HELD
        )
    }

    @Test
    fun `should execute all agents`() {

        scheduler.executeRound()

        verify(agentEngine).execute(
            kaori.id,
            snapshot,
            agentStrategy
        )

        verify(agentEngine).execute(
            yuki.id,
            snapshot,
            agentStrategy
        )

        verify(agentEngine).execute(
            suzuka.id,
            snapshot,
            agentStrategy
        )

        verifyNoMoreInteractions(agentEngine)
    }

    @Test
    fun `should capture market snapshot only once per round`() {

        scheduler.executeRound()

        verify(snapshotService, times(1)).capture()
    }

    @Test
    fun `should execute agents in alphabetical order`() {

        scheduler.executeRound()

        val order = inOrder(agentEngine)

        order.verify(agentEngine).execute(
            kaori.id,
            snapshot,
            agentStrategy
        )

        order.verify(agentEngine).execute(
            suzuka.id,
            snapshot,
            agentStrategy
        )

        order.verify(agentEngine).execute(
            yuki.id,
            snapshot,
            agentStrategy
        )
    }

    @Test
    fun `should continue round when first agent fails`() {

        `when`(
            agentEngine.execute(
                kaori.id,
                snapshot,
                agentStrategy
            )
        ).thenThrow(
            IllegalStateException("OpenAI unavailable")
        )

        scheduler.executeRound()

        verify(agentEngine).execute(
            kaori.id,
            snapshot,
            agentStrategy
        )

        verify(agentEngine).execute(
            suzuka.id,
            snapshot,
            agentStrategy
        )

        verify(agentEngine).execute(
            yuki.id,
            snapshot,
            agentStrategy
        )
    }

    @Test
    fun `should continue round when middle agent fails`() {

        `when`(
            agentEngine.execute(
                suzuka.id,
                snapshot,
                agentStrategy
            )
        ).thenThrow(
            IllegalStateException("xAI unavailable")
        )

        scheduler.executeRound()

        verify(agentEngine).execute(
            yuki.id,
            snapshot,
            agentStrategy
        )
    }

    @Test
    fun `should handle failure of all agents`() {

        listOf(kaori, yuki, suzuka).forEach { agent ->

            `when`(
                agentEngine.execute(
                    agent.id,
                    snapshot,
                    agentStrategy
                )
            ).thenThrow(
                IllegalStateException("Provider unavailable")
            )
        }

        scheduler.executeRound()

        listOf(kaori, yuki, suzuka).forEach { agent ->

            verify(agentEngine).execute(
                agent.id,
                snapshot,
                agentStrategy
            )
        }
    }

    @Test
    fun `should skip agents when market snapshot fails`() {

        `when`(snapshotService.capture())
            .thenThrow(
                IllegalStateException("Binance unavailable")
            )

        scheduler.executeRound()

        verifyNoInteractions(agentEngine)
    }

    @Test
    fun `should handle empty agent list`() {

        `when`(agentRepository.findAll())
            .thenReturn(emptyList())

        scheduler.executeRound()

        verifyNoInteractions(agentEngine)
    }

    @Test
    fun `should handle agent repository failure`() {

        `when`(agentRepository.findAll())
            .thenThrow(
                IllegalStateException("Database unavailable")
            )

        scheduler.executeRound()

        verifyNoInteractions(agentEngine)
    }

    @Test
    fun `should allow next round after market failure`() {

        `when`(snapshotService.capture())
            .thenThrow(
                IllegalStateException("Temporary market failure")
            )
            .thenReturn(snapshot)

        scheduler.executeRound()
        scheduler.executeRound()

        verify(snapshotService, times(2)).capture()

        listOf(kaori, yuki, suzuka).forEach { agent ->

            verify(agentEngine, times(1)).execute(
                agent.id,
                snapshot,
                agentStrategy
            )
        }
    }
}