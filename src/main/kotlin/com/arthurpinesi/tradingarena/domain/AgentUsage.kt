package com.arthurpinesi.tradingarena.domain

data class AgentUsage(
    val model: String,
    val inputTokens: Long?,
    val outputTokens: Long?,
    val totalTokens: Long?,
    val latencyMs: Long
) {
    init {
        require(model.isNotBlank())
        require(inputTokens == null || inputTokens >= 0)
        require(outputTokens == null || outputTokens >= 0)
        require(totalTokens == null || totalTokens >= 0)
        require(latencyMs >= 0)
    }
}