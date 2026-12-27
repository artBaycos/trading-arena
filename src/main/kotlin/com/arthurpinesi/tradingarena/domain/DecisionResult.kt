package com.arthurpinesi.tradingarena.domain

import java.util.UUID

data class DecisionResult(
    val decision: AgentDecision,
    val status: DecisionStatus = DecisionStatus.PENDING,
    val tradeId: UUID? = null,
    val executionError: String? = null
) {

    init {
        require(
            (status == DecisionStatus.EXECUTED) ==
                    (tradeId != null)
        ) {
            "Executed decision must reference a trade"
        }

        require(
            status != DecisionStatus.HELD ||
                    decision.action == AgentAction.HOLD
        ) {
            "Only HOLD decisions can have HELD status"
        }

        require(
            status != DecisionStatus.EXECUTED ||
                    decision.requiresExecution()
        ) {
            "HOLD decision cannot execute a trade"
        }

        if (
            status == DecisionStatus.REJECTED ||
            status == DecisionStatus.FAILED
        ) {
            require(!executionError.isNullOrBlank()) {
                "Execution error is required"
            }
        }
    }
}