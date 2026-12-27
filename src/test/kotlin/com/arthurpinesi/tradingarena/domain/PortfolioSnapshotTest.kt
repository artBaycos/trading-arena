package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.util.UUID
import kotlin.test.*

class PortfolioSnapshotTest {

    private val portfolioId = UUID.randomUUID()
    private val agentId = UUID.randomUUID()

    private val btcId = UUID.randomUUID()
    private val ethId = UUID.randomUUID()

    private fun btcPosition(): PositionSnapshot {
        return PositionSnapshot(
            assetId = btcId,
            ticker = "BTC",
            quantity = BigDecimal("0.005"),
            averagePrice = BigDecimal("90000"),
            acquisitionCost = BigDecimal("450"),
            currentPrice = BigDecimal("95000"),
            realizedProfit = BigDecimal.ZERO
        )
    }

    private fun ethPosition(): PositionSnapshot {
        return PositionSnapshot(
            assetId = ethId,
            ticker = "ETH",
            quantity = BigDecimal("0.1"),
            averagePrice = BigDecimal("3500"),
            acquisitionCost = BigDecimal("350"),
            currentPrice = BigDecimal("4000"),
            realizedProfit = BigDecimal.ZERO
        )
    }

    private fun createPortfolio(
        balance: String = "200",
        positions: List<PositionSnapshot> =
            listOf(btcPosition(), ethPosition()),
        realizedProfit: String = "0"
    ): PortfolioSnapshot {

        return PortfolioSnapshot(
            portfolioId = portfolioId,
            agentId = agentId,
            balance = BigDecimal(balance),
            positions = positions,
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
    fun `should create valid portfolio snapshot`() {

        val portfolio = createPortfolio()

        assertEquals(portfolioId, portfolio.portfolioId)
        assertEquals(agentId, portfolio.agentId)
        assertDecimal("200", portfolio.balance)
        assertEquals(2, portfolio.getPositions().size)
    }

    @Test
    fun `should calculate invested value`() {

        val portfolio = createPortfolio()

        assertDecimal("800", portfolio.investedValue)
    }

    @Test
    fun `should calculate market value`() {

        val portfolio = createPortfolio()

        assertDecimal("875", portfolio.marketValue)
    }

    @Test
    fun `should calculate total equity`() {

        val portfolio = createPortfolio()

        assertDecimal("1075", portfolio.totalEquity)
    }

    @Test
    fun `should calculate unrealized profit`() {

        val portfolio = createPortfolio()

        assertDecimal("75", portfolio.unrealizedProfit)
    }

    @Test
    fun `should calculate unrealized loss`() {

        val position = btcPosition().copy(
            currentPrice = BigDecimal("80000")
        )

        val portfolio = createPortfolio(
            positions = listOf(position)
        )

        assertDecimal("-50", portfolio.unrealizedProfit)
    }

    @Test
    fun `should calculate total profit`() {

        val portfolio = createPortfolio(
            realizedProfit = "100"
        )

        assertDecimal("175", portfolio.totalProfit)
    }

    @Test
    fun `should calculate total profit with realized loss`() {

        val portfolio = createPortfolio(
            realizedProfit = "-100"
        )

        assertDecimal("-25", portfolio.totalProfit)
    }

    @Test
    fun `should not double count realized profit in equity`() {

        val portfolio = createPortfolio(
            balance = "300",
            realizedProfit = "100"
        )

        assertDecimal("1175", portfolio.totalEquity)
        assertDecimal("175", portfolio.totalProfit)
    }

    @Test
    fun `should support portfolio without positions`() {

        val portfolio = createPortfolio(
            balance = "1000",
            positions = emptyList()
        )

        assertDecimal("0", portfolio.investedValue)
        assertDecimal("0", portfolio.marketValue)
        assertDecimal("0", portfolio.unrealizedProfit)
        assertDecimal("1000", portfolio.totalEquity)

        assertTrue(portfolio.getPositions().isEmpty())
    }

    @Test
    fun `should preserve realized profit without open positions`() {

        val portfolio = createPortfolio(
            balance = "1150",
            positions = emptyList(),
            realizedProfit = "150"
        )

        assertDecimal("1150", portfolio.totalEquity)
        assertDecimal("150", portfolio.totalProfit)
        assertDecimal("0", portfolio.unrealizedProfit)
    }

    @Test
    fun `should accept zero balance`() {

        val portfolio = createPortfolio(
            balance = "0"
        )

        assertDecimal("0", portfolio.balance)
        assertDecimal("875", portfolio.totalEquity)
    }

    @Test
    fun `should reject negative balance`() {

        assertFailsWith<IllegalArgumentException> {
            createPortfolio(balance = "-1")
        }
    }

    @Test
    fun `should reject duplicated assets`() {

        assertFailsWith<IllegalArgumentException> {
            createPortfolio(
                positions = listOf(
                    btcPosition(),
                    btcPosition()
                )
            )
        }
    }

    @Test
    fun `should find position by asset id`() {

        val portfolio = createPortfolio()

        val position = assertNotNull(
            portfolio.getPosition(btcId)
        )

        assertEquals("BTC", position.ticker)
    }

    @Test
    fun `should return null for unknown asset`() {

        val portfolio = createPortfolio()

        assertNull(
            portfolio.getPosition(UUID.randomUUID())
        )
    }

    @Test
    fun `should return all positions`() {

        val portfolio = createPortfolio()

        assertEquals(
            setOf(btcId, ethId),
            portfolio.getPositions()
                .map { it.assetId }
                .toSet()
        )
    }

    @Test
    fun `should protect snapshot from original list changes`() {

        val positions = mutableListOf(
            btcPosition(),
            ethPosition()
        )

        val portfolio = createPortfolio(
            positions = positions
        )

        positions.clear()

        assertEquals(2, portfolio.getPositions().size)
        assertDecimal("875", portfolio.marketValue)
    }

    @Test
    fun `should protect snapshot from returned list changes`() {

        val portfolio = createPortfolio()

        val positions = portfolio.getPositions()

        if (positions is MutableList<PositionSnapshot>) {
            positions.clear()
        }

        assertEquals(2, portfolio.getPositions().size)
        assertDecimal("875", portfolio.marketValue)
    }

    @Test
    fun `should preserve financial precision`() {

        val quantity = BigDecimal("0.000123456789")
        val price = BigDecimal("47150.123456789")
        val cost = quantity.multiply(price)
        val balance = BigDecimal("994.123456789")

        val position = btcPosition().copy(
            quantity = quantity,
            averagePrice = price,
            acquisitionCost = cost,
            currentPrice = price
        )

        val portfolio = createPortfolio(
            balance = balance.toPlainString(),
            positions = listOf(position)
        )

        assertEquals(cost, portfolio.marketValue)

        assertEquals(
            balance.add(cost),
            portfolio.totalEquity
        )

        assertDecimal("0", portfolio.unrealizedProfit)
    }
}