package com.arthurpinesi.tradingarena.domain

import com.arthurpinesi.tradingarena.com.arthurpinesi.tradingarena.domain.AgentAction
import com.arthurpinesi.tradingarena.com.arthurpinesi.tradingarena.domain.AgentDecision
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

class AgentDecisionTest {

    private val agentId = UUID.randomUUID()
    private val roundId = UUID.randomUUID()
    private val assetId = UUID.randomUUID()

    private fun decision(
        action: AgentAction = AgentAction.BUY,
        assetId: UUID? = this.assetId,
        quantity: String = "0.002",
        confidence: String = "0.80",
        reasoning: String = "Market opportunity identified"
    ): AgentDecision {

        return AgentDecision(
            agentId = agentId,
            roundId = roundId,
            action = action,
            assetId = assetId,
            quantity = BigDecimal(quantity),
            confidence = BigDecimal(confidence),
            reasoning = reasoning
        )
    }

    @Test
    fun `should create buy decision`() {

        val result = decision()

        assertEquals(AgentAction.BUY, result.action)
        assertEquals(agentId, result.agentId)
        assertEquals(roundId, result.roundId)
        assertEquals(assetId, result.assetId)
        assertTrue(result.requiresExecution())
    }

    @Test
    fun `should create sell decision`() {

        val result = decision(action = AgentAction.SELL)

        assertEquals(AgentAction.SELL, result.action)
        assertTrue(result.requiresExecution())
    }

    @Test
    fun `should create hold decision without asset`() {

        val result = decision(
            action = AgentAction.HOLD,
            assetId = null,
            quantity = "0"
        )

        assertEquals(AgentAction.HOLD, result.action)
        assertNull(result.assetId)
        assertFalse(result.requiresExecution())
    }

    @Test
    fun `should allow hold decision for specific asset`() {

        val result = decision(
            action = AgentAction.HOLD,
            quantity = "0"
        )

        assertEquals(assetId, result.assetId)
        assertFalse(result.requiresExecution())
    }

    @Test
    fun `should reject buy without asset`() {

        assertFailsWith<IllegalArgumentException> {
            decision(assetId = null)
        }
    }

    @Test
    fun `should reject sell without asset`() {

        assertFailsWith<IllegalArgumentException> {
            decision(
                action = AgentAction.SELL,
                assetId = null
            )
        }
    }

    @Test
    fun `should reject buy with zero quantity`() {

        assertFailsWith<IllegalArgumentException> {
            decision(quantity = "0")
        }
    }

    @Test
    fun `should reject sell with negative quantity`() {

        assertFailsWith<IllegalArgumentException> {
            decision(
                action = AgentAction.SELL,
                quantity = "-1"
            )
        }
    }

    @Test
    fun `should reject hold with positive quantity`() {

        assertFailsWith<IllegalArgumentException> {
            decision(
                action = AgentAction.HOLD,
                quantity = "1"
            )
        }
    }

    @Test
    fun `should reject hold with negative quantity`() {

        assertFailsWith<IllegalArgumentException> {
            decision(
                action = AgentAction.HOLD,
                quantity = "-1"
            )
        }
    }

    @Test
    fun `should reject negative confidence`() {

        assertFailsWith<IllegalArgumentException> {
            decision(confidence = "-0.01")
        }
    }

    @Test
    fun `should reject confidence above one`() {

        assertFailsWith<IllegalArgumentException> {
            decision(confidence = "1.01")
        }
    }

    @Test
    fun `should accept minimum confidence`() {

        val result = decision(confidence = "0")

        assertEquals(
            0,
            result.confidence.compareTo(BigDecimal.ZERO)
        )
    }

    @Test
    fun `should accept maximum confidence`() {

        val result = decision(confidence = "1")

        assertEquals(
            0,
            result.confidence.compareTo(BigDecimal.ONE)
        )
    }

    @Test
    fun `should reject blank reasoning`() {

        assertFailsWith<IllegalArgumentException> {
            decision(reasoning = "   ")
        }
    }

    @Test
    fun `should generate unique decision identifiers`() {

        assertNotEquals(
            decision().id,
            decision().id
        )
    }

    @Test
    fun `should preserve quantity precision`() {

        val result = decision(
            quantity = "0.000123456789"
        )

        assertEquals(
            BigDecimal("0.000123456789"),
            result.quantity
        )
    }
}