package com.arthurpinesi.tradingarena.infrastructure.agent.llm

import com.arthurpinesi.tradingarena.domain.*
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlin.test.*

class LlmAgentStrategyTest {

    private lateinit var client: LlmClient
    private lateinit var strategy: LlmAgentStrategy
    private lateinit var context: AgentContext

    private val mapper = ObjectMapper()

    private val btc = Asset(
        name = "Bitcoin",
        ticker = "BTC"
    )

    private val eth = Asset(
        name = "Ethereum",
        ticker = "ETH"
    )

    private val agentId = UUID.randomUUID()
    private val portfolioId = UUID.randomUUID()

    @BeforeEach
    fun setup() {

        client = mock(LlmClient::class.java)

        strategy = LlmAgentStrategy(
            client,
            AgentPromptBuilder(),
            mapper
        )

        val market = MarketSnapshot(
            quotes = listOf(
                quote(btc, "50000"),
                quote(eth, "2000")
            )
        )

        context = AgentContext(
            agentId = agentId,
            agentName = "Kaori",
            marketSnapshot = market,
            portfolio = PortfolioSnapshot(
                portfolioId = portfolioId,
                agentId = agentId,
                balance = BigDecimal("1000"),
                positions = emptyList()
            ),
            assets = listOf(btc, eth)
        )
    }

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

    private fun mockResponse(content: String) {

        val response = LlmResponse(
            content = content,
            model = "test-model",
            usage = LlmUsage(
                inputTokens = 100,
                outputTokens = 50,
                totalTokens = 150,
                latencyMs = 200
            )
        )

        `when`(
            client.complete(anyString(), anyString())
        ).thenReturn(response)
    }

    private fun decisionJson(
        action: String = "BUY",
        ticker: String? = "BTC",
        quantity: String = "0.001",
        confidence: String = "0.85",
        reasoning: String = "Test decision"
    ): String {

        return mapper.writeValueAsString(
            mapOf(
                "action" to action,
                "ticker" to ticker,
                "quantity" to BigDecimal(quantity),
                "confidence" to BigDecimal(confidence),
                "reasoning" to reasoning
            )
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
    fun `should parse buy decision`() {

        mockResponse(decisionJson())

        val decision = strategy.decide(context)

        assertEquals(AgentAction.BUY, decision.action)
        assertEquals(btc.id, decision.assetId)

        assertDecimal("0.001", decision.quantity)
        assertDecimal("0.85", decision.confidence)

        assertEquals(
            "Test decision",
            decision.reasoning
        )
    }

    @Test
    fun `should parse sell decision`() {

        mockResponse(
            decisionJson(
                action = "SELL",
                ticker = "ETH",
                quantity = "0.5"
            )
        )

        val decision = strategy.decide(context)

        assertEquals(AgentAction.SELL, decision.action)
        assertEquals(eth.id, decision.assetId)
        assertDecimal("0.5", decision.quantity)
    }

    @Test
    fun `should parse hold decision`() {

        mockResponse(
            decisionJson(
                action = "HOLD",
                ticker = null,
                quantity = "0"
            )
        )

        val decision = strategy.decide(context)

        assertEquals(AgentAction.HOLD, decision.action)
        assertNull(decision.assetId)
        assertDecimal("0", decision.quantity)
    }

    @Test
    fun `should use trusted context identifiers`() {

        val json = mapper.readTree(decisionJson())
                as com.fasterxml.jackson.databind.node.ObjectNode

        json.put("agentId", UUID.randomUUID().toString())
        json.put("roundId", UUID.randomUUID().toString())

        mockResponse(json.toString())

        val decision = strategy.decide(context)

        assertEquals(context.agentId, decision.agentId)
        assertEquals(context.roundId, decision.roundId)
    }

    @Test
    fun `should parse lowercase action`() {

        mockResponse(
            decisionJson(action = "buy")
        )

        val decision = strategy.decide(context)

        assertEquals(AgentAction.BUY, decision.action)
    }

    @Test
    fun `should parse lowercase ticker`() {

        mockResponse(
            decisionJson(ticker = "btc")
        )

        val decision = strategy.decide(context)

        assertEquals(btc.id, decision.assetId)
    }

    @Test
    fun `should parse markdown json block`() {

        mockResponse(
            "```json\n${decisionJson()}\n```"
        )

        val decision = strategy.decide(context)

        assertEquals(AgentAction.BUY, decision.action)
    }

    @Test
    fun `should parse generic markdown block`() {

        mockResponse(
            "```\n${decisionJson()}\n```"
        )

        val decision = strategy.decide(context)

        assertEquals(AgentAction.BUY, decision.action)
    }

    @Test
    fun `should reject unknown action`() {

        mockResponse(
            decisionJson(action = "SHORT")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject unknown asset`() {

        mockResponse(
            decisionJson(ticker = "DOGE")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject negative quantity`() {

        mockResponse(
            decisionJson(quantity = "-1")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject zero buy quantity`() {

        mockResponse(
            decisionJson(quantity = "0")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject confidence above one`() {

        mockResponse(
            decisionJson(confidence = "1.5")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject negative confidence`() {

        mockResponse(
            decisionJson(confidence = "-0.1")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject empty reasoning`() {

        mockResponse(
            decisionJson(reasoning = "")
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject hold with positive quantity`() {

        mockResponse(
            decisionJson(
                action = "HOLD",
                ticker = null,
                quantity = "1"
            )
        )

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject malformed json`() {

        mockResponse("This is not JSON")

        assertFailsWith<JsonProcessingException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should reject json array`() {

        mockResponse("[]")

        assertFailsWith<IllegalArgumentException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should propagate provider failure`() {

        `when`(
            client.complete(anyString(), anyString())
        ).thenThrow(
            IllegalStateException("Provider unavailable")
        )

        assertFailsWith<IllegalStateException> {
            strategy.decide(context)
        }
    }

    @Test
    fun `should call provider only once`() {

        mockResponse(decisionJson())

        strategy.decide(context)

        verify(client, times(1))
            .complete(anyString(), anyString())
    }
}