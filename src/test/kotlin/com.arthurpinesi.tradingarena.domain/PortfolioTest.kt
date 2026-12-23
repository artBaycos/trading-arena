package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class PortfolioTest {

    @Test
    fun `should create portfolio with default balance`() {

        // Arrange
        val agentId = UUID.randomUUID()

        // Act
        val portfolio = Portfolio(agentId)

        // Assert
        assertEquals(
            BigDecimal("1000.00"),
            portfolio.balance
        )
    }
}