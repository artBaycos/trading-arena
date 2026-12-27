package com.arthurpinesi.tradingarena.infrastructure.agent

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.application.service.AgentContextService
import com.arthurpinesi.tradingarena.application.service.MarketSnapshotService
import com.arthurpinesi.tradingarena.application.service.RiskValidator
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.function.Executable

@SpringBootTest(
    properties = [
        "arena.trading.enabled=false",
        "server.port=0"
    ]
)
@ActiveProfiles("live", "llm")
@EnabledIfEnvironmentVariable(
    named = "RUN_LLM_TESTS",
    matches = "true"
)
class LlmAgentIntegrationTest {

    @Autowired
    lateinit var agentRepository: AgentRepository

    @Autowired
    lateinit var snapshotService: MarketSnapshotService

    @Autowired
    lateinit var contextService: AgentContextService

    @Autowired
    lateinit var strategy: AgentStrategy

    @Autowired
    lateinit var riskValidator: RiskValidator

    @Test
    fun `all agents should produce valid decisions`() {

        val snapshot = snapshotService.capture()

        val agents = agentRepository.findAll()
            .sortedBy { it.name }

        check(agents.size == 3) {
            "Expected three agents"
        }

        println("\n========================================")
        println("TRADING ARENA - FIRST AI ROUND")
        println("Round: ${snapshot.roundId}")
        println("========================================")

        snapshot.getQuotes().forEach { quote ->
            println("Market price: ${quote.price}")
        }

        assertAll(
            "Agent decisions",
            agents.map { agent ->
                Executable {

                    val context = contextService.createContext(
                        agent.id,
                        snapshot
                    )

                    val start = System.nanoTime()

                    val decision = strategy.decide(context)

                    val elapsed =
                        (System.nanoTime() - start) / 1_000_000

                    println("\n----------------------------------------")
                    println("Agent: ${agent.name}")
                    println("Action: ${decision.action}")
                    println("Asset: ${decision.assetId?.let {
                        context.getAsset(it)?.ticker
                    } ?: "-"}")
                    println("Quantity: ${decision.quantity}")
                    println("Confidence: ${decision.confidence}")
                    println("Reasoning: ${decision.reasoning}")
                    println("Latency: ${elapsed}ms")
                    println("----------------------------------------")

                    check(decision.agentId == agent.id)
                    check(decision.roundId == snapshot.roundId)

                    riskValidator.validate(context, decision)
                }
            }
        )
    }
}