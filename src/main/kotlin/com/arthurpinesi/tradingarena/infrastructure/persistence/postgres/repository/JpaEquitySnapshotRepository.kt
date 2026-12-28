package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.*
import org.springframework.context.annotation.Profile
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

@Profile("postgres")
interface JpaEquitySnapshotRepository : JpaRepository<EquitySnapshotEntity, EquitySnapshotId> {
    fun findByCapturedAtGreaterThanEqualAndCapturedAtLessThanOrderByCapturedAtAscIdPortfolioIdAsc(
        from: Instant, to: Instant
    ): List<EquitySnapshotEntity>

    fun findByAgentIdAndCapturedAtGreaterThanEqualAndCapturedAtLessThanOrderByCapturedAtAscIdPortfolioIdAsc(
        agentId: UUID, from: Instant, to: Instant
    ): List<EquitySnapshotEntity>
}
