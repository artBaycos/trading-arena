package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.PortfolioEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface JpaPortfolioRepository : JpaRepository<PortfolioEntity, UUID> {

    fun findByAgentId(agentId: UUID): PortfolioEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PortfolioEntity p WHERE p.id = :id")
    fun findByIdForUpdate(@Param("id") id: UUID): PortfolioEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PortfolioEntity p WHERE p.agentId = :agentId")
    fun findByAgentIdForUpdate(
        @Param("agentId") agentId: UUID
    ): PortfolioEntity?

}