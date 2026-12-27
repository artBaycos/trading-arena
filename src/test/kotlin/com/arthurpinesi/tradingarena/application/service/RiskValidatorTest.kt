package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.domain.*
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class RiskValidatorTest {

    private val validator = RiskValidator()

    private val agentId = UUID.randomUUID()
    private val portfolioId = UUID.randomUUID()

    private val btc = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val eth = Asset(
        name = "Ethereum",
        ticker = "ETH"
    )

    private val market = MarketSnapshot(
        quotes = listOf(
            quote(btc, "100"),
            quote(eth, "50")
        )
    )

    private fun quote(
        asset: Asset,
        price: String
    ): MarketQuote {

        val value = BigDecimal(price)

        return MarketQuote(
            assetId = asset.id,
            price = value,
            high = value,
            low = value,
            timestamp = Instant.now()
        )
    }

    private fun context(
        balance: String = "1000",
        quantity: String = "0"
    ): AgentContext {

        val qty = BigDecimal(quantity)

        val positions = if (qty > BigDecimal.ZERO) {
            listOf(
                PositionSnapshot(
                    assetId = btc.id,
                    ticker = btc.ticker,
                    quantity = qty,
                    averagePrice = BigDecimal("80"),
                    acquisitionCost = qty.multiply(
                        BigDecimal("80")
                    ),
                    currentPrice = BigDecimal("100"),
                    realizedProfit = BigDecimal.ZERO
                )
            )
        } else {
            emptyList()
        }

        return AgentContext(
            agentId = agentId,
            agentName = "Kaori",
            marketSnapshot = market,
            portfolio = PortfolioSnapshot(
                portfolioId = portfolioId,
                agentId = agentId,
                balance = BigDecimal(balance),
                positions = positions
            ),
            assets = listOf(btc, eth)
        )
    }

    private fun decision(
        action: AgentAction = AgentAction.BUY,
        quantity: String = "1",
        assetId: UUID? = btc.id,
        decisionAgentId: UUID = agentId,
        roundId: UUID = market.roundId
    ): AgentDecision {

        return AgentDecision(
            agentId = decisionAgentId,
            roundId = roundId,
            action = action,
            assetId = assetId,
            quantity = BigDecimal(quantity),
            confidence = BigDecimal("0.85"),
            reasoning = "Risk validation test"
        )
    }

    @Test
    fun `should allow buy with sufficient balance`() {

        validator.validate(
            context(),
            decision(quantity = "5")
        )
    }

    @Test
    fun `should allow buy using exact available balance`() {

        validator.validate(
            context(),
            decision(quantity = "10")
        )
    }

    @Test
    fun `should reject buy above available balance`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(),
                decision(quantity = "10.0001")
            )
        }
    }

    @Test
    fun `should reject buy with zero balance`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(balance = "0"),
                decision()
            )
        }
    }

    @Test
    fun `should allow fractional buy`() {

        validator.validate(
            context(),
            decision(quantity = "0.000001")
        )
    }

    @Test
    fun `should allow partial sell`() {

        validator.validate(
            context(quantity = "5"),
            decision(
                action = AgentAction.SELL,
                quantity = "2"
            )
        )
    }

    @Test
    fun `should allow full position liquidation`() {

        validator.validate(
            context(quantity = "5"),
            decision(
                action = AgentAction.SELL,
                quantity = "5"
            )
        )
    }

    @Test
    fun `should reject sell above position quantity`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(quantity = "5"),
                decision(
                    action = AgentAction.SELL,
                    quantity = "5.0001"
                )
            )
        }
    }

    @Test
    fun `should reject sell without position`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(),
                decision(action = AgentAction.SELL)
            )
        }
    }

    @Test
    fun `should reject sell of different asset`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(quantity = "5"),
                decision(
                    action = AgentAction.SELL,
                    assetId = eth.id
                )
            )
        }
    }

    @Test
    fun `should allow hold without balance or position`() {

        validator.validate(
            context(balance = "0"),
            decision(
                action = AgentAction.HOLD,
                quantity = "0",
                assetId = null
            )
        )
    }

    @Test
    fun `should reject decision from another agent`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(),
                decision(
                    decisionAgentId = UUID.randomUUID()
                )
            )
        }
    }

    @Test
    fun `should reject decision from another round`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(),
                decision(
                    roundId = UUID.randomUUID()
                )
            )
        }
    }

    @Test
    fun `should reject unknown asset`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(),
                decision(
                    assetId = UUID.randomUUID()
                )
            )
        }
    }

    @Test
    fun `should validate agent identity even on hold`() {

        assertFailsWith<IllegalArgumentException> {
            validator.validate(
                context(),
                decision(
                    action = AgentAction.HOLD,
                    quantity = "0",
                    assetId = null,
                    decisionAgentId = UUID.randomUUID()
                )
            )
        }
    }
}