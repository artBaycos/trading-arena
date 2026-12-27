package com.arthurpinesi.tradingarena.infrastructure.agent

import com.arthurpinesi.tradingarena.application.port.out.AgentStrategy
import com.arthurpinesi.tradingarena.domain.AgentContext
import com.arthurpinesi.tradingarena.domain.AgentDecision

class AgentStrategyRouter(
    private val strategies: Map<String, AgentStrategy>
) : AgentStrategy {

    override fun decide(
        context: AgentContext
    ): AgentDecision {

        val strategy = requireNotNull(
            strategies[context.agentName]
        ) {
            "No strategy configured for ${context.agentName}"
        }

        return strategy.decide(context)
    }
}