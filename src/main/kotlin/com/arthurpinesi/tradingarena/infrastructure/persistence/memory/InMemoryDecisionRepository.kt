package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.DecisionRepository
import com.arthurpinesi.tradingarena.domain.DecisionResult
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryDecisionRepository : DecisionRepository {

    private val decisions =
        ConcurrentHashMap<Pair<UUID, UUID>, DecisionResult>()

    override fun save(
        result: DecisionResult
    ): DecisionResult {

        val key = Pair(
            result.decision.agentId,
            result.decision.roundId
        )

        decisions.compute(key) { _, existing ->

            require(
                existing == null ||
                        existing.decision == result.decision
            ) {
                "Agent already decided in this round"
            }

            result
        }

        return result
    }

    override fun findById(
        id: UUID
    ): DecisionResult? {

        return decisions.values.firstOrNull {
            it.decision.id == id
        }
    }

    override fun findByAgentIdAndRoundId(
        agentId: UUID,
        roundId: UUID
    ): DecisionResult? {

        return decisions[Pair(agentId, roundId)]
    }

    override fun findAllByAgentId(
        agentId: UUID
    ): List<DecisionResult> {

        return findAll().filter {
            it.decision.agentId == agentId
        }
    }

    override fun findAllByRoundId(
        roundId: UUID
    ): List<DecisionResult> {

        return findAll().filter {
            it.decision.roundId == roundId
        }
    }

    override fun findAll(): List<DecisionResult> {

        return decisions.values.sortedWith(
            compareBy<DecisionResult> {
                it.decision.timestamp
            }.thenBy {
                it.decision.id
            }
        )
    }
}