package com.arthurpinesi.tradingarena.infrastructure.agent.llm

data class LlmUsage(
    val inputTokens: Long,
    val outputTokens: Long,
    val totalTokens: Long,
    val latencyMs: Long
)

data class LlmResponse(
    val content: String,
    val model: String,
    val usage: LlmUsage
)