package com.arthurpinesi.tradingarena.domain

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class AgentDecision(
    val agentId: UUID,
    val roundId: UUID,
    val action: AgentAction,
    val reasoning: String,
    val confidence: BigDecimal,
    val assetId: UUID? = null,
    val quantity: BigDecimal = BigDecimal.ZERO,
    val timestamp: Instant = Instant.now(),
    val id: UUID = UUID.randomUUID(),
    val usage: AgentUsage? = null
) {

    init {
        require(reasoning.isNotBlank()) {
            "Reasoning cannot be blank"
        }

        require(
            confidence >= BigDecimal.ZERO &&
                    confidence <= BigDecimal.ONE
        ) {
            "Confidence must be between 0 and 1"
        }

        when (action) {

            AgentAction.BUY,
            AgentAction.SELL -> {

                require(assetId != null) {
                    "Asset is required for trading"
                }

                require(quantity > BigDecimal.ZERO) {
                    "Quantity must be positive"
                }
            }

            AgentAction.HOLD -> {

                require(quantity.signum() == 0) {
                    "Hold quantity must be zero"
                }
            }
        }
    }


    fun requiresExecution(): Boolean {
        return action != AgentAction.HOLD
    }
}