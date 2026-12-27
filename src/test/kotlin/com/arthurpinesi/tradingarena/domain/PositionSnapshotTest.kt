package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

class PositionSnapshotTest {

    private fun createPosition(
        ticker: String = "BTC",
        quantity: String = "0.005",
        averagePrice: String = "90000.00",
        acquisitionCost: String = "450.00",
        currentPrice: String = "95000.00",
        realizedProfit: String = "0.00"
    ): PositionSnapshot {

        return PositionSnapshot(
            assetId = UUID.randomUUID(),
            ticker = ticker,
            quantity = BigDecimal(quantity),
            averagePrice = BigDecimal(averagePrice),
            acquisitionCost = BigDecimal(acquisitionCost),
            currentPrice = BigDecimal(currentPrice),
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
    fun `should create valid position snapshot`() {

        val position = createPosition()

        assertEquals("BTC", position.ticker)
        assertDecimal("0.005", position.quantity)
        assertDecimal("90000", position.averagePrice)
        assertDecimal("450", position.acquisitionCost)
        assertDecimal("95000", position.currentPrice)
    }

    @Test
    fun `should calculate market value`() {

        val position = createPosition()

        assertDecimal("475", position.marketValue)
    }

    @Test
    fun `should calculate unrealized profit`() {

        val position = createPosition()

        assertDecimal("25", position.unrealizedProfit)
    }

    @Test
    fun `should calculate unrealized loss`() {

        val position = createPosition(
            currentPrice = "80000.00"
        )

        assertDecimal("-50", position.unrealizedProfit)
    }

    @Test
    fun `should calculate break even position`() {

        val position = createPosition(
            currentPrice = "90000.00"
        )

        assertDecimal("0", position.unrealizedProfit)
    }

    @Test
    fun `should preserve positive realized profit`() {

        val position = createPosition(
            realizedProfit = "125.50"
        )

        assertDecimal("125.50", position.realizedProfit)
    }

    @Test
    fun `should preserve negative realized profit`() {

        val position = createPosition(
            realizedProfit = "-75.25"
        )

        assertDecimal("-75.25", position.realizedProfit)
    }

    @Test
    fun `should reject blank ticker`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(ticker = " ")
        }
    }

    @Test
    fun `should reject zero quantity`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(quantity = "0")
        }
    }

    @Test
    fun `should reject negative quantity`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(quantity = "-1")
        }
    }

    @Test
    fun `should reject zero average price`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(averagePrice = "0")
        }
    }

    @Test
    fun `should reject negative average price`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(averagePrice = "-100")
        }
    }

    @Test
    fun `should reject zero acquisition cost`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(acquisitionCost = "0")
        }
    }

    @Test
    fun `should reject negative acquisition cost`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(acquisitionCost = "-100")
        }
    }

    @Test
    fun `should reject zero current price`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(currentPrice = "0")
        }
    }

    @Test
    fun `should reject negative current price`() {

        assertFailsWith<IllegalArgumentException> {
            createPosition(currentPrice = "-100")
        }
    }

    @Test
    fun `should preserve financial precision`() {

        val position = createPosition(
            quantity = "0.000123456789",
            averagePrice = "47150.123456789",
            acquisitionCost = "5.820",
            currentPrice = "48000.123456789"
        )

        val expectedMarketValue =
            BigDecimal("0.000123456789")
                .multiply(BigDecimal("48000.123456789"))

        assertEquals(
            expectedMarketValue,
            position.marketValue
        )

        assertEquals(
            expectedMarketValue.subtract(
                BigDecimal("5.820")
            ),
            position.unrealizedProfit
        )
    }

    @Test
    fun `should create independent snapshot when copied`() {

        val original = createPosition()

        val updated = original.copy(
            currentPrice = BigDecimal("120000.00")
        )

        assertDecimal("95000", original.currentPrice)
        assertDecimal("120000", updated.currentPrice)

        assertDecimal("25", original.unrealizedProfit)
        assertDecimal("150", updated.unrealizedProfit)
    }
}