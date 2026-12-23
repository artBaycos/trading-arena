package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PortfolioTest {

    @Test
    fun `should create portfolio with default balance`() {
        val portfolio = Portfolio(UUID.randomUUID())

        assertEquals(BigDecimal("1000.00"), portfolio.balance)
    }

    @Test
    fun `should create portfolio with custom balance`() {
        val portfolio = Portfolio(
            UUID.randomUUID(),
            BigDecimal("500.00")
        )

        assertEquals(BigDecimal("500.00"), portfolio.balance)
    }

    @Test
    fun `should reject negative initial balance`() {
        assertFailsWith<IllegalArgumentException> {
            Portfolio(UUID.randomUUID(), BigDecimal("-100.00"))
        }
    }

    @Test
    fun `should debit balance`() {
        val portfolio = Portfolio(UUID.randomUUID())

        portfolio.debit(BigDecimal("250.00"))

        assertEquals(BigDecimal("750.00"), portfolio.balance)
    }

    @Test
    fun `should credit balance`() {
        val portfolio = Portfolio(UUID.randomUUID())

        portfolio.credit(BigDecimal("250.00"))

        assertEquals(BigDecimal("1250.00"), portfolio.balance)
    }

    @Test
    fun `should reject insufficient funds`() {
        val portfolio = Portfolio(UUID.randomUUID())

        assertFailsWith<IllegalArgumentException> {
            portfolio.debit(BigDecimal("1500.00"))
        }

        assertEquals(BigDecimal("1000.00"), portfolio.balance)
    }

    @Test
    fun `should reject negative debit`() {
        val portfolio = Portfolio(UUID.randomUUID())

        assertFailsWith<IllegalArgumentException> {
            portfolio.debit(BigDecimal("-100.00"))
        }

        assertEquals(BigDecimal("1000.00"), portfolio.balance)
    }

    @Test
    fun `should reject zero debit`() {
        val portfolio = Portfolio(UUID.randomUUID())

        assertFailsWith<IllegalArgumentException> {
            portfolio.debit(BigDecimal.ZERO)
        }
    }

    @Test
    fun `should reject negative credit`() {
        val portfolio = Portfolio(UUID.randomUUID())

        assertFailsWith<IllegalArgumentException> {
            portfolio.credit(BigDecimal("-100.00"))
        }

        assertEquals(BigDecimal("1000.00"), portfolio.balance)
    }

    @Test
    fun `should reject zero credit`() {
        val portfolio = Portfolio(UUID.randomUUID())

        assertFailsWith<IllegalArgumentException> {
            portfolio.credit(BigDecimal.ZERO)
        }
    }

    @Test
    fun `should allow debit of entire balance`() {
        val portfolio = Portfolio(UUID.randomUUID())

        portfolio.debit(BigDecimal("1000.00"))

        assertEquals(BigDecimal("0.00"), portfolio.balance)
    }
}