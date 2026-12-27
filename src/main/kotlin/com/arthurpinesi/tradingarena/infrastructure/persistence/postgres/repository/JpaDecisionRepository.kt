package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.AgentDecisionEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID
import org.springframework.data.domain.Pageable

interface JpaDecisionRepository :
    JpaRepository<AgentDecisionEntity, UUID> {

    fun findByAgentIdAndRoundId(
        agentId: UUID,
        roundId: UUID
    ): AgentDecisionEntity?

    fun findAllByAgentIdOrderByTimestampAscIdAsc(
        agentId: UUID
    ): List<AgentDecisionEntity>

    fun findAllByRoundIdOrderByTimestampAscIdAsc(
        roundId: UUID
    ): List<AgentDecisionEntity>

    fun findAllByOrderByTimestampAscIdAsc():
            List<AgentDecisionEntity>

    fun findAllByAgentIdOrderByTimestampDescIdDesc(
        agentId: UUID,
        pageable: Pageable
    ): List<AgentDecisionEntity>
}