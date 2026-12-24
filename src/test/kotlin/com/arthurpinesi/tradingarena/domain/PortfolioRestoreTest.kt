package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

class PortfolioRestoreTest {

    @Test
    fun `should restore portfolio state`() {
        val id = UUID.randomUUID()
        val agentId = UUID.randomUUID()

        val portfolio = Portfolio.restore(
            id = id,
            agentId = agentId,
            balance = BigDecimal("725.50")
        )

        assertEquals(id, portfolio.id)
        assertEquals(agentId, portfolio.agentId)
        assertEquals(BigDecimal("725.50"), portfolio.balance)
    }

    @Test
    fun `should restore portfolio with zero balance`() {
        val portfolio = Portfolio.restore(
            UUID.randomUUID(),
            UUID.randomUUID(),
            BigDecimal.ZERO
        )

        assertEquals(0, portfolio.balance.signum())
    }

    @Test
    fun `should reject negative restored balance`() {
        assertFailsWith<IllegalArgumentException> {
            Portfolio.restore(
                UUID.randomUUID(),
                UUID.randomUUID(),
                BigDecimal("-100")
            )
        }
    }

    @Test
    fun `should debit restored portfolio`() {
        val portfolio = Portfolio.restore(
            UUID.randomUUID(),
            UUID.randomUUID(),
            BigDecimal("750.00")
        )

        portfolio.debit(BigDecimal("250.00"))

        assertEquals(BigDecimal("500.00"), portfolio.balance)
    }

    @Test
    fun `should credit restored portfolio`() {
        val portfolio = Portfolio.restore(
            UUID.randomUUID(),
            UUID.randomUUID(),
            BigDecimal("750.00")
        )

        portfolio.credit(BigDecimal("100.00"))

        assertEquals(BigDecimal("850.00"), portfolio.balance)
    }
}