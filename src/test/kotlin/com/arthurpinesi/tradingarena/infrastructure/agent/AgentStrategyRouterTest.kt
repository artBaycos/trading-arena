package com.arthurpinesi.tradingarena.infrastructure.agent

import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class AgentStrategyRouterTest {

    private lateinit var kaori: AgentStrategy
    private lateinit var yuki: AgentStrategy
    private lateinit var suzuka: AgentStrategy
    private lateinit var router: AgentStrategyRouter

    @BeforeEach
    fun setup() {

        kaori = mock(AgentStrategy::class.java)
        yuki = mock(AgentStrategy::class.java)
        suzuka = mock(AgentStrategy::class.java)

        router = AgentStrategyRouter(
            mapOf(
                "Kaori" to kaori,
                "Yuki" to yuki,
                "Suzuka" to suzuka
            )
        )
    }

    private fun context(name: String): AgentContext {

        val agentId = UUID.randomUUID()

        val asset = Asset(
            name = "Bitcoin",
            ticker = "BTC"
        )

        val price = BigDecimal("50000")

        val snapshot = MarketSnapshot(
            quotes = listOf(
                MarketQuote(
                    assetId = asset.id,
                    price = price,
                    high = price,
                    low = price,
                    timestamp = Instant.now()
                )
            )
        )

        return AgentContext(
            agentId = agentId,
            agentName = name,
            marketSnapshot = snapshot,
            portfolio = PortfolioSnapshot(
                portfolioId = UUID.randomUUID(),
                agentId = agentId,
                balance = BigDecimal("1000"),
                positions = emptyList()
            ),
            assets = listOf(asset)
        )
    }

    private fun decision(
        context: AgentContext
    ): AgentDecision {

        return AgentDecision(
            agentId = context.agentId,
            roundId = context.roundId,
            action = AgentAction.HOLD,
            confidence = BigDecimal("0.85"),
            reasoning = "Router test decision"
        )
    }

    @Test
    fun `should route Kaori to OpenAI strategy`() {

        val context = context("Kaori")
        val expected = decision(context)

        `when`(kaori.decide(context))
            .thenReturn(expected)

        assertEquals(expected, router.decide(context))

        verify(kaori).decide(context)
        verifyNoInteractions(yuki, suzuka)
    }

    @Test
    fun `should route Yuki to Meta strategy`() {

        val context = context("Yuki")
        val expected = decision(context)

        `when`(yuki.decide(context))
            .thenReturn(expected)

        assertEquals(expected, router.decide(context))

        verify(yuki).decide(context)
        verifyNoInteractions(kaori, suzuka)
    }

    @Test
    fun `should route Suzuka to xAI strategy`() {

        val context = context("Suzuka")
        val expected = decision(context)

        `when`(suzuka.decide(context))
            .thenReturn(expected)

        assertEquals(expected, router.decide(context))

        verify(suzuka).decide(context)
        verifyNoInteractions(kaori, yuki)
    }

    @Test
    fun `should reject unknown agent`() {

        val context = context("Unknown")

        assertFailsWith<IllegalArgumentException> {
            router.decide(context)
        }

        verifyNoInteractions(kaori, yuki, suzuka)
    }

    @Test
    fun `should propagate strategy failure without fallback`() {

        val context = context("Kaori")

        `when`(kaori.decide(context))
            .thenThrow(
                IllegalStateException("Provider unavailable")
            )

        val exception =
            assertFailsWith<IllegalStateException> {
                router.decide(context)
            }

        assertEquals(
            "Provider unavailable",
            exception.message
        )

        verify(kaori).decide(context)
        verifyNoInteractions(yuki, suzuka)
    }

    @Test
    fun `should reject agent with incorrect casing`() {

        val context = context("kaori")

        assertFailsWith<IllegalArgumentException> {
            router.decide(context)
        }

        verifyNoInteractions(kaori, yuki, suzuka)
    }
}