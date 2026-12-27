package com.arthurpinesi.tradingarena.infrastructure.agent.llm

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.http.MediaType
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestClient

class LlmClient(
    baseUrl: String,
    apiKey: String,
    private val model: String,
    private val extraParameters: Map<String, Any> = emptyMap()
) {

    private val client = RestClient.builder()
        .baseUrl(baseUrl)
        .defaultHeader("Authorization", "Bearer $apiKey")
        .requestFactory(
            SimpleClientHttpRequestFactory().apply {
                setConnectTimeout(5000)
                setReadTimeout(30000)
            }
        )
        .build()

    fun complete(
        systemPrompt: String,
        userPrompt: String
    ): LlmResponse {

        val start = System.nanoTime()

        val body = mapOf(
            "model" to model,
            "messages" to listOf(
                mapOf(
                    "role" to "system",
                    "content" to systemPrompt
                ),
                mapOf(
                    "role" to "user",
                    "content" to userPrompt
                )
            )
        ) + extraParameters

        val response = checkNotNull(
            client.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode::class.java)
        )

        val latency =
            (System.nanoTime() - start) / 1_000_000

        val choice = response.path("choices").path(0)

        check(choice.path("finish_reason").asText() == "stop") {
            "Incomplete LLM response"
        }

        val content = choice
            .path("message")
            .path("content")
            .asText()

        check(content.isNotBlank()) {
            "Empty LLM response"
        }

        val usage = response.path("usage")

        return LlmResponse(
            content = content,
            model = response.path("model").asText(model),
            usage = LlmUsage(
                inputTokens = usage.path("prompt_tokens").asLong(-1),
                outputTokens = usage.path("completion_tokens").asLong(-1),
                totalTokens = usage.path("total_tokens").asLong(-1),
                latencyMs = latency
            )
        )
    }
}