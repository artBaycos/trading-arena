package com.arthurpinesi.tradingarena.infrastructure.agent

import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.domain.*
import java.math.BigDecimal

class HoldStrategy : AgentStrategy {

    override fun decide(
        context: AgentContext
    ): AgentDecision {

        return AgentDecision(
            agentId = context.agentId,
            roundId = context.roundId,
            action = AgentAction.HOLD,
            confidence = BigDecimal.ONE,
            reasoning = "Baseline strategy: hold current portfolio"
        )
    }
}