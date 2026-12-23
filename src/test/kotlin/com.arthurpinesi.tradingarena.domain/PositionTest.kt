package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class PositionTest {

    private val portfolioId = UUID.randomUUID()
    private val assetId = UUID.randomUUID()

    private fun createPosition(): Position {
        return Position(
            portfolioId = portfolioId,
            assetId = assetId
        )
    }

    private fun assertAmountEquals(
        expected: String,
        actual: BigDecimal
    ) {
        assertEquals(
            0,
            BigDecimal(expected).compareTo(actual),
            "Expected $expected but was $actual"
        )
    }

    // Creation

    @Test
    fun `should create an empty position`() {
        val position = createPosition()

        assertEquals(portfolioId, position.portfolioId)
        assertEquals(assetId, position.assetId)

        assertAmountEquals("0", position.quantity)
        assertAmountEquals("0", position.averagePrice)
        assertAmountEquals("0", position.realizedProfit)
        assertAmountEquals("0", position.totalCost())

        assertTrue(position.isClosed())
    }

    // Buy operations

    @Test
    fun `should buy an asset`() {
        val position = createPosition()

        position.buy(
            BigDecimal("10"),
            BigDecimal("30")
        )

        assertAmountEquals("10", position.quantity)
        assertAmountEquals("30", position.averagePrice)
        assertAmountEquals("300", position.totalCost())

        assertFalse(position.isClosed())
    }

    @Test
    fun `should calculate weighted average price`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))
        position.buy(BigDecimal("5"), BigDecimal("36"))

        assertAmountEquals("15", position.quantity)
        assertAmountEquals("32", position.averagePrice)
        assertAmountEquals("480", position.totalCost())
    }

    @Test
    fun `should reject buy with negative quantity`() {
        val position = createPosition()

        assertFailsWith<IllegalArgumentException> {
            position.buy(
                BigDecimal("-10"),
                BigDecimal("30")
            )
        }
    }

    @Test
    fun `should reject buy with zero quantity`() {
        val position = createPosition()

        assertFailsWith<IllegalArgumentException> {
            position.buy(
                BigDecimal.ZERO,
                BigDecimal("30")
            )
        }
    }

    @Test
    fun `should reject buy with negative price`() {
        val position = createPosition()

        assertFailsWith<IllegalArgumentException> {
            position.buy(
                BigDecimal("10"),
                BigDecimal("-30")
            )
        }
    }

    @Test
    fun `should reject buy with zero price`() {
        val position = createPosition()

        assertFailsWith<IllegalArgumentException> {
            position.buy(
                BigDecimal("10"),
                BigDecimal.ZERO
            )
        }
    }

    // Sell operations

    @Test
    fun `should partially sell an asset with profit`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        val profit = position.sell(
            BigDecimal("5"),
            BigDecimal("40")
        )

        assertAmountEquals("5", position.quantity)
        assertAmountEquals("30", position.averagePrice)
        assertAmountEquals("150", position.totalCost())
        assertAmountEquals("50", profit)
        assertAmountEquals("50", position.realizedProfit)

        assertFalse(position.isClosed())
    }

    @Test
    fun `should sell an asset with loss`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        val profit = position.sell(
            BigDecimal("5"),
            BigDecimal("20")
        )

        assertAmountEquals("-50", profit)
        assertAmountEquals("-50", position.realizedProfit)
        assertAmountEquals("5", position.quantity)
        assertAmountEquals("150", position.totalCost())
    }

    @Test
    fun `should close position after selling all assets`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))
        position.sell(BigDecimal("10"), BigDecimal("40"))

        assertAmountEquals("0", position.quantity)
        assertAmountEquals("0", position.averagePrice)
        assertAmountEquals("0", position.totalCost())
        assertAmountEquals("100", position.realizedProfit)

        assertTrue(position.isClosed())
    }

    @Test
    fun `should reject sell with insufficient quantity`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertFailsWith<IllegalArgumentException> {
            position.sell(
                BigDecimal("11"),
                BigDecimal("40")
            )
        }
    }

    @Test
    fun `should reject sell with negative quantity`() {
        val position = createPosition()

        assertFailsWith<IllegalArgumentException> {
            position.sell(
                BigDecimal("-1"),
                BigDecimal("40")
            )
        }
    }

    @Test
    fun `should reject sell with zero quantity`() {
        val position = createPosition()

        assertFailsWith<IllegalArgumentException> {
            position.sell(
                BigDecimal.ZERO,
                BigDecimal("40")
            )
        }
    }

    @Test
    fun `should reject sell with negative price`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertFailsWith<IllegalArgumentException> {
            position.sell(
                BigDecimal("1"),
                BigDecimal("-40")
            )
        }
    }

    @Test
    fun `should reject sell with zero price`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertFailsWith<IllegalArgumentException> {
            position.sell(
                BigDecimal("1"),
                BigDecimal.ZERO
            )
        }
    }

    // Financial calculations

    @Test
    fun `should calculate market value`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertAmountEquals(
            "400",
            position.marketValue(BigDecimal("40"))
        )
    }

    @Test
    fun `should calculate unrealized profit`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertAmountEquals(
            "100",
            position.unrealizedProfit(BigDecimal("40"))
        )
    }

    @Test
    fun `should calculate unrealized loss`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertAmountEquals(
            "-100",
            position.unrealizedProfit(BigDecimal("20"))
        )
    }

    @Test
    fun `should accumulate realized profit and loss`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        position.sell(BigDecimal("5"), BigDecimal("40"))
        position.sell(BigDecimal("5"), BigDecimal("25"))

        assertAmountEquals("25", position.realizedProfit)
        assertTrue(position.isClosed())
    }

    @Test
    fun `should reopen a closed position`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))
        position.sell(BigDecimal("10"), BigDecimal("40"))

        position.buy(BigDecimal("5"), BigDecimal("50"))

        assertAmountEquals("5", position.quantity)
        assertAmountEquals("50", position.averagePrice)
        assertAmountEquals("250", position.totalCost())
        assertAmountEquals("100", position.realizedProfit)

        assertFalse(position.isClosed())
    }

    // Decimal precision

    @Test
    fun `should support fractional cryptocurrency quantity`() {
        val position = createPosition()

        position.buy(
            BigDecimal("0.00125"),
            BigDecimal("80000")
        )

        assertAmountEquals("0.00125", position.quantity)
        assertAmountEquals("80000", position.averagePrice)
        assertAmountEquals("100", position.totalCost())
    }

    @Test
    fun `should handle non terminating average price`() {
        val position = createPosition()

        position.buy(BigDecimal("1"), BigDecimal("10"))
        position.buy(BigDecimal("2"), BigDecimal("11"))

        assertAmountEquals("3", position.quantity)
        assertAmountEquals("32", position.totalCost())

        assertAmountEquals(
            "10.66666666666666666666666666666667",
            position.averagePrice
        )
    }

    @Test
    fun `should not leave residual cost after closing position`() {
        val position = createPosition()

        position.buy(BigDecimal("1"), BigDecimal("10"))
        position.buy(BigDecimal("2"), BigDecimal("11"))

        position.sell(BigDecimal("1"), BigDecimal("12"))
        position.sell(BigDecimal("2"), BigDecimal("12"))

        assertAmountEquals("0", position.totalCost())
        assertAmountEquals("0", position.averagePrice)
        assertAmountEquals("0", position.quantity)
        assertAmountEquals("4", position.realizedProfit)

        assertTrue(position.isClosed())
    }

    // State integrity

    @Test
    fun `should preserve state after rejected sell`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertFailsWith<IllegalArgumentException> {
            position.sell(
                BigDecimal("20"),
                BigDecimal("40")
            )
        }

        assertAmountEquals("10", position.quantity)
        assertAmountEquals("30", position.averagePrice)
        assertAmountEquals("300", position.totalCost())
        assertAmountEquals("0", position.realizedProfit)
    }

    @Test
    fun `should preserve state after rejected buy`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertFailsWith<IllegalArgumentException> {
            position.buy(
                BigDecimal("5"),
                BigDecimal("-40")
            )
        }

        assertAmountEquals("10", position.quantity)
        assertAmountEquals("30", position.averagePrice)
        assertAmountEquals("300", position.totalCost())
    }

    @Test
    fun `should reject invalid market price`() {
        val position = createPosition()

        position.buy(BigDecimal("10"), BigDecimal("30"))

        assertFailsWith<IllegalArgumentException> {
            position.marketValue(BigDecimal.ZERO)
        }

        assertFailsWith<IllegalArgumentException> {
            position.marketValue(BigDecimal("-1"))
        }
    }
}