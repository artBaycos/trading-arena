package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.EquitySnapshotRepository
import com.arthurpinesi.tradingarena.domain.EquitySnapshot
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.*
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaEquitySnapshotRepository
import jakarta.persistence.EntityManager
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Repository
@Profile("postgres")
class PostgresEquitySnapshotRepository(
    private val repository: JpaEquitySnapshotRepository,
    private val entityManager: EntityManager
) : EquitySnapshotRepository {

    // Caller must hold the portfolio write lock until transaction commit.
    @Transactional(propagation = Propagation.MANDATORY)
    override fun saveIfAbsent(snapshot: EquitySnapshot): Boolean {
        val id = EquitySnapshotId(snapshot.portfolioId, snapshot.slotAt)
        if (entityManager.find(EquitySnapshotEntity::class.java, id) != null) return false
        entityManager.persist(EquitySnapshotEntity(
            id, snapshot.agentId, snapshot.capturedAt, snapshot.cash,
            snapshot.marketValue, snapshot.equity, snapshot.realizedProfit,
            snapshot.unrealizedProfit, snapshot.exposurePct
        ))
        return true
    }

    @Transactional(readOnly = true)
    override fun find(agentId: UUID?, from: Instant, to: Instant): List<EquitySnapshot> {
        val rows = if (agentId == null)
            repository.findByCapturedAtGreaterThanEqualAndCapturedAtLessThanOrderByCapturedAtAscIdPortfolioIdAsc(from, to)
        else repository.findByAgentIdAndCapturedAtGreaterThanEqualAndCapturedAtLessThanOrderByCapturedAtAscIdPortfolioIdAsc(agentId, from, to)
        return rows.map { EquitySnapshot(it.id.portfolioId, it.agentId, it.capturedAt,
            it.id.slotAt, it.cash, it.marketValue, it.equity, it.realizedProfit,
            it.unrealizedProfit, it.exposurePct) }
    }
}
