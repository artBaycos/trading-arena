package com.arthurpinesi.tradingarena.infrastructure.config

import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.infrastructure.agent.AgentStrategyRouter
import com.arthurpinesi.tradingarena.infrastructure.agent.HoldStrategy
import com.arthurpinesi.tradingarena.infrastructure.agent.llm.*
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.core.env.Environment

@Configuration
class AgentStrategyConfig {

    @Bean
    @Profile("!llm")
    fun holdStrategy(): AgentStrategy {
        return HoldStrategy()
    }

    @Bean
    @Profile("llm")
    fun llmStrategy(
        environment: Environment,
        objectMapper: ObjectMapper
    ): AgentStrategy {

        val promptBuilder = AgentPromptBuilder()

        val kaori = LlmAgentStrategy(
            client = LlmClient(
                baseUrl = "https://api.openai.com/v1",
                apiKey = environment.getRequiredProperty("OPENAI_API_KEY"),
                model = environment.getRequiredProperty("OPENAI_MODEL"),
                extraParameters = mapOf(
                    "max_completion_tokens" to 1500
                )
            ),
            promptBuilder = promptBuilder,
            objectMapper = objectMapper
        )

        val yuki = LlmAgentStrategy(
            client = LlmClient(
                baseUrl = "https://api.meta.ai/v1",
                apiKey = environment.getRequiredProperty("META_API_KEY"),
                model = environment.getRequiredProperty("META_MODEL"),
                extraParameters = mapOf(
                    "max_completion_tokens" to 1000,
                    "reasoning_effort" to "minimal"
                )
            ),
            promptBuilder = promptBuilder,
            objectMapper = objectMapper
        )

        val suzuka = LlmAgentStrategy(
            client = LlmClient(
                baseUrl = "https://api.x.ai/v1",
                apiKey = environment.getRequiredProperty("XAI_API_KEY"),
                model = environment.getRequiredProperty("XAI_MODEL"),
                extraParameters = mapOf(
                    "max_tokens" to 1000
                )
            ),
            promptBuilder = promptBuilder,
            objectMapper = objectMapper
        )

        return AgentStrategyRouter(
            mapOf(
                "Kaori" to kaori,
                "Yuki" to yuki,
                "Suzuka" to suzuka
            )
        )
    }
}