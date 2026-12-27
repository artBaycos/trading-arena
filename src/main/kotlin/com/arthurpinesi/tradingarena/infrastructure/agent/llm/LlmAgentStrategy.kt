package com.arthurpinesi.tradingarena.infrastructure.agent.llm

import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.domain.AgentAction
import com.arthurpinesi.tradingarena.domain.AgentContext
import com.arthurpinesi.tradingarena.domain.AgentDecision
import com.arthurpinesi.tradingarena.domain.AgentUsage
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import java.util.Locale

class LlmAgentStrategy(
    private val client: LlmClient,
    private val promptBuilder: AgentPromptBuilder,
    private val objectMapper: ObjectMapper
) : AgentStrategy {

    private val logger =
        LoggerFactory.getLogger(javaClass)

    override fun decide(
        context: AgentContext
    ): AgentDecision {

        val response = client.complete(
            systemPrompt = promptBuilder.systemPrompt(context),
            userPrompt = promptBuilder.userPrompt(context)
        )

        logger.info(
            "Agent: {} | Model: {} | Tokens: {} | Latency: {}ms",
            context.agentName,
            response.model,
            response.usage.totalTokens,
            response.usage.latencyMs
        )

        val content = response.content
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val json = objectMapper.readTree(content)

        require(json.isObject) {
            "Invalid decision JSON"
        }

        val action = AgentAction.valueOf(
            json.path("action")
                .asText()
                .uppercase(Locale.ROOT)
        )

        val ticker = json.path("ticker")
            .asText("")
            .trim()

        val assetId = if (action == AgentAction.HOLD) {
            null
        } else {
            requireNotNull(
                context.getAssetByTicker(ticker)
            ) {
                "Unknown asset: $ticker"
            }.id
        }

        val quantity = json.path("quantity")
            .asText()
            .toBigDecimal()

        val confidence = json.path("confidence")
            .asText()
            .toBigDecimal()

        val reasoning = json.path("reasoning")
            .asText()
            .trim()

        return AgentDecision(
            agentId = context.agentId,
            roundId = context.roundId,
            action = action,
            assetId = assetId,
            quantity = quantity,
            confidence = confidence,
            reasoning = reasoning,
            usage = AgentUsage(
                model = response.model,
                inputTokens = response.usage.inputTokens
                    .takeIf { it >= 0 },
                outputTokens = response.usage.outputTokens
                    .takeIf { it >= 0 },
                totalTokens = response.usage.totalTokens
                    .takeIf { it >= 0 },
                latencyMs = response.usage.latencyMs
            )
        )
    }
}