package com.arthurpinesi.tradingarena.infrastructure.agent.llm

import com.arthurpinesi.tradingarena.domain.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class AgentPromptBuilderTest {

    private val builder = AgentPromptBuilder()

    private val agentId = UUID.randomUUID()
    private val portfolioId = UUID.randomUUID()

    private val timestamp =
        Instant.parse("2026-12-27T12:00:00Z")

    private val btc = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val eth = Asset(
        name = "Ethereum",
        ticker = "ETH"
    )

    private lateinit var market: MarketSnapshot

    @BeforeEach
    fun setup() {

        market = MarketSnapshot(
            quotes = listOf(
                MarketQuote(
                    assetId = btc.id,
                    price = BigDecimal("50000"),
                    high = BigDecimal("52000"),
                    low = BigDecimal("48000"),
                    timestamp = timestamp
                ),
                MarketQuote(
                    assetId = eth.id,
                    price = BigDecimal("2000"),
                    high = BigDecimal("2200"),
                    low = BigDecimal("1800"),
                    timestamp = timestamp
                )
            ),
            timestamp = timestamp
        )
    }

    private fun context(
        name: String = "Kaori",
        positions: List<PositionSnapshot> = emptyList(),
        balance: String = "1000",
        realizedProfit: String = "0"
    ): AgentContext {

        return AgentContext(
            agentId = agentId,
            agentName = name,
            marketSnapshot = market,
            portfolio = PortfolioSnapshot(
                portfolioId = portfolioId,
                agentId = agentId,
                balance = BigDecimal(balance),
                positions = positions,
                realizedProfit = BigDecimal(realizedProfit)
            ),
            assets = listOf(btc, eth)
        )
    }

    private fun btcPosition(): PositionSnapshot {

        return PositionSnapshot(
            assetId = btc.id,
            ticker = btc.ticker,
            quantity = BigDecimal("0.01"),
            averagePrice = BigDecimal("40000"),
            acquisitionCost = BigDecimal("400"),
            currentPrice = BigDecimal("50000"),
            realizedProfit = BigDecimal("0")
        )
    }

    @Test
    fun `should include agent name`() {

        val prompt = builder.systemPrompt(context())

        assertContains(prompt, "Kaori")
    }

    @Test
    fun `should identify paper trading simulation`() {

        val prompt = builder.systemPrompt(context())

        assertContains(
            prompt,
            "paper trading",
            ignoreCase = true
        )
    }

    @Test
    fun `should include all allowed actions`() {

        val prompt = builder.systemPrompt(context())

        assertContains(prompt, "BUY")
        assertContains(prompt, "SELL")
        assertContains(prompt, "HOLD")
    }

    @Test
    fun `should describe expected json fields`() {

        val prompt = builder.systemPrompt(context())

        assertContains(prompt, "action")
        assertContains(prompt, "ticker")
        assertContains(prompt, "quantity")
        assertContains(prompt, "confidence")
        assertContains(prompt, "reasoning")
    }

    @Test
    fun `should apply same instructions to all agents`() {

        val kaori = builder.systemPrompt(
            context(name = "Kaori")
        )

        val yuki = builder.systemPrompt(
            context(name = "Yuki")
        )

        val suzuka = builder.systemPrompt(
            context(name = "Suzuka")
        )

        assertEquals(
            kaori.replace("Kaori", "AGENT"),
            yuki.replace("Yuki", "AGENT")
        )

        assertEquals(
            kaori.replace("Kaori", "AGENT"),
            suzuka.replace("Suzuka", "AGENT")
        )
    }

    @Test
    fun `should include market snapshot timestamp`() {

        val prompt = builder.userPrompt(context())

        assertContains(prompt, timestamp.toString())
    }

    @Test
    fun `should include all market assets`() {

        val prompt = builder.userPrompt(context())

        assertContains(prompt, "BTC")
        assertContains(prompt, "ETH")
    }

    @Test
    fun `should include market prices and ranges`() {

        val prompt = builder.userPrompt(context())

        assertContains(prompt, "50000")
        assertContains(prompt, "52000")
        assertContains(prompt, "48000")

        assertContains(prompt, "2000")
        assertContains(prompt, "2200")
        assertContains(prompt, "1800")
    }

    @Test
    fun `should include available portfolio balance`() {

        val prompt = builder.userPrompt(
            context(balance = "987.65")
        )

        assertContains(prompt, "987.65")
    }

    @Test
    fun `should include open position details`() {

        val prompt = builder.userPrompt(
            context(
                positions = listOf(btcPosition()),
                balance = "600"
            )
        )

        assertContains(prompt, "BTC")
        assertContains(prompt, "0.01")
        assertContains(prompt, "40000")
        assertContains(prompt, "500")
    }

    @Test
    fun `should include portfolio equity`() {

        val prompt = builder.userPrompt(
            context(
                positions = listOf(btcPosition()),
                balance = "600"
            )
        )

        // Cash 600 + BTC market value 500
        assertContains(prompt, "1100")
    }

    @Test
    fun `should include realized profit`() {

        val prompt = builder.userPrompt(
            context(
                realizedProfit = "123.45"
            )
        )

        assertContains(prompt, "123.45")
    }

    @Test
    fun `should include unrealized profit`() {

        val prompt = builder.userPrompt(
            context(
                positions = listOf(btcPosition()),
                balance = "600"
            )
        )

        // Market value 500 - acquisition cost 400
        assertTrue(
            Regex("""(?<![\d.])100(?:\.0+)?(?![\d.])""")
                .containsMatchIn(prompt)
        )
    }

    @Test
    fun `should provide same market context to all agents`() {

        val kaori = builder.userPrompt(
            context(name = "Kaori")
        )

        val yuki = builder.userPrompt(
            context(name = "Yuki")
        )

        val suzuka = builder.userPrompt(
            context(name = "Suzuka")
        )

        assertEquals(kaori, yuki)
        assertEquals(kaori, suzuka)
    }
}