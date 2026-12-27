package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.DecisionRepository
import com.arthurpinesi.tradingarena.domain.*
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.AgentDecisionEntity
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaDecisionRepository
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import java.util.UUID
import org.springframework.data.domain.PageRequest

@Repository
@Profile("postgres")
class PostgresDecisionRepository(
    private val repository: JpaDecisionRepository
) : DecisionRepository {

    override fun findRecentByAgentId(
        agentId: UUID,
        limit: Int
    ): List<DecisionResult> {

        require(limit > 0)

        return repository
            .findAllByAgentIdOrderByTimestampDescIdDesc(
                agentId,
                PageRequest.of(0, limit)
            )
            .map { it.toDomain() }
    }

    override fun save(
        result: DecisionResult
    ): DecisionResult {

        val decision = result.decision

        val entity = AgentDecisionEntity(
            id = decision.id,
            agentId = decision.agentId,
            roundId = decision.roundId,
            assetId = decision.assetId,
            action = decision.action,
            quantity = decision.quantity,
            confidence = decision.confidence,
            reasoning = decision.reasoning,
            timestamp = decision.timestamp,
            status = result.status,
            executionError = result.executionError,
            tradeId = result.tradeId,
            model = result.decision.usage?.model,
            inputTokens = result.decision.usage?.inputTokens,
            outputTokens = result.decision.usage?.outputTokens,
            totalTokens = result.decision.usage?.totalTokens,
            latencyMs = result.decision.usage?.latencyMs
        )

        return repository.saveAndFlush(entity).toDomain()
    }

    override fun findById(
        id: UUID
    ): DecisionResult? {

        return repository.findById(id)
            .orElse(null)
            ?.toDomain()
    }

    override fun findByAgentIdAndRoundId(
        agentId: UUID,
        roundId: UUID
    ): DecisionResult? {

        return repository.findByAgentIdAndRoundId(
            agentId,
            roundId
        )?.toDomain()
    }

    override fun findAllByAgentId(
        agentId: UUID
    ): List<DecisionResult> {

        return repository
            .findAllByAgentIdOrderByTimestampAscIdAsc(agentId)
            .map { it.toDomain() }
    }

    override fun findAllByRoundId(
        roundId: UUID
    ): List<DecisionResult> {

        return repository
            .findAllByRoundIdOrderByTimestampAscIdAsc(roundId)
            .map { it.toDomain() }
    }

    override fun findAll(): List<DecisionResult> {

        return repository
            .findAllByOrderByTimestampAscIdAsc()
            .map { it.toDomain() }
    }

    private fun AgentDecisionEntity.toDomain():
            DecisionResult {

        return DecisionResult(
            decision = AgentDecision(
                id = id,
                agentId = agentId,
                roundId = roundId,
                assetId = assetId,
                action = action,
                quantity = quantity,
                confidence = confidence,
                reasoning = reasoning,
                timestamp = timestamp,
                usage = model?.let { modelName ->
                    AgentUsage(
                        model = modelName,
                        inputTokens = inputTokens,
                        outputTokens = outputTokens,
                        totalTokens = totalTokens,
                        latencyMs = requireNotNull(latencyMs)
                    )
                }
            ),
            status = status,
            tradeId = tradeId,
            executionError = executionError
        )
    }
}