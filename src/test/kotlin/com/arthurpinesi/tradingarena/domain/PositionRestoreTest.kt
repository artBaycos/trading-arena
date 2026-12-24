package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.math.MathContext
import java.util.UUID
import kotlin.test.*

class PositionRestoreTest {

    private fun restore(
        quantity: String = "2",
        averagePrice: String = "100",
        acquisitionCost: String = "200",
        realizedProfit: String = "0"
    ): Position {
        return Position.restore(
            id = UUID.randomUUID(),
            portfolioId = UUID.randomUUID(),
            assetId = UUID.randomUUID(),
            quantity = BigDecimal(quantity),
            averagePrice = BigDecimal(averagePrice),
            acquisitionCost = BigDecimal(acquisitionCost),
            realizedProfit = BigDecimal(realizedProfit)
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

    @Test
    fun `should restore position state`() {
        val id = UUID.randomUUID()
        val portfolioId = UUID.randomUUID()
        val assetId = UUID.randomUUID()

        val position = Position.restore(
            id = id,
            portfolioId = portfolioId,
            assetId = assetId,
            quantity = BigDecimal("2"),
            averagePrice = BigDecimal("100"),
            acquisitionCost = BigDecimal("200"),
            realizedProfit = BigDecimal("25")
        )

        assertEquals(id, position.id)
        assertEquals(portfolioId, position.portfolioId)
        assertEquals(assetId, position.assetId)

        assertDecimal("2", position.quantity)
        assertDecimal("100", position.averagePrice)
        assertDecimal("200", position.totalCost())
        assertDecimal("25", position.realizedProfit)
    }

    @Test
    fun `should restore closed position`() {
        val position = restore(
            quantity = "0",
            averagePrice = "0",
            acquisitionCost = "0",
            realizedProfit = "50"
        )

        assertTrue(position.isClosed())
        assertDecimal("50", position.realizedProfit)
    }

    @Test
    fun `should restore negative realized profit`() {
        val position = restore(
            realizedProfit = "-50"
        )

        assertDecimal("-50", position.realizedProfit)
    }

    @Test
    fun `should reject negative quantity`() {
        assertFailsWith<IllegalArgumentException> {
            restore(quantity = "-1")
        }
    }

    @Test
    fun `should reject negative average price`() {
        assertFailsWith<IllegalArgumentException> {
            restore(averagePrice = "-100")
        }
    }

    @Test
    fun `should reject negative acquisition cost`() {
        assertFailsWith<IllegalArgumentException> {
            restore(acquisitionCost = "-200")
        }
    }

    @Test
    fun `should reject closed position with average price`() {
        assertFailsWith<IllegalArgumentException> {
            restore(
                quantity = "0",
                averagePrice = "100",
                acquisitionCost = "0"
            )
        }
    }

    @Test
    fun `should reject closed position with acquisition cost`() {
        assertFailsWith<IllegalArgumentException> {
            restore(
                quantity = "0",
                averagePrice = "0",
                acquisitionCost = "200"
            )
        }
    }

    @Test
    fun `should reject open position without acquisition cost`() {
        assertFailsWith<IllegalArgumentException> {
            restore(
                quantity = "2",
                averagePrice = "0",
                acquisitionCost = "0"
            )
        }
    }

    @Test
    fun `should reject inconsistent average price`() {
        assertFailsWith<IllegalArgumentException> {
            restore(
                quantity = "2",
                averagePrice = "90",
                acquisitionCost = "200"
            )
        }
    }

    @Test
    fun `should buy after restoring position`() {
        val position = restore()

        position.buy(
            BigDecimal("2"),
            BigDecimal("200")
        )

        assertDecimal("4", position.quantity)
        assertDecimal("150", position.averagePrice)
        assertDecimal("600", position.totalCost())
    }

    @Test
    fun `should sell after restoring position`() {
        val position = restore(
            realizedProfit = "25"
        )

        val profit = position.sell(
            BigDecimal("1"),
            BigDecimal("150")
        )

        assertDecimal("50", profit)
        assertDecimal("75", position.realizedProfit)
        assertDecimal("1", position.quantity)
        assertDecimal("100", position.totalCost())
    }

    @Test
    fun `should preserve acquisition cost precision`() {
        val cost = BigDecimal("100")
        val quantity = BigDecimal("3")

        val average = cost.divide(
            quantity,
            MathContext.DECIMAL128
        )

        val position = restore(
            quantity = quantity.toPlainString(),
            averagePrice = average.toPlainString(),
            acquisitionCost = cost.toPlainString()
        )

        assertDecimal("100", position.totalCost())
        assertEquals(average, position.averagePrice)
    }

    @Test
    fun `should close restored position without residual cost`() {
        val position = restore(
            quantity = "3",
            averagePrice = BigDecimal("100")
                .divide(
                    BigDecimal("3"),
                    MathContext.DECIMAL128
                ).toPlainString(),
            acquisitionCost = "100"
        )

        val profit = position.sell(
            BigDecimal("3"),
            BigDecimal("40")
        )

        assertDecimal("20", profit)
        assertDecimal("0", position.totalCost())
        assertDecimal("0", position.averagePrice)
        assertDecimal("0", position.quantity)

        assertTrue(position.isClosed())
    }
}