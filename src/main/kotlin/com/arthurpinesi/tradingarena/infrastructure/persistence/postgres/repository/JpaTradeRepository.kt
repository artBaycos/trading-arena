package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.TradeEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface JpaTradeRepository : JpaRepository<TradeEntity, UUID> {

    fun findAllByPortfolioIdOrderByTimestampAscIdAsc(
        portfolioId: UUID
    ): List<TradeEntity>

    fun findAllByOrderByTimestampAscIdAsc(): List<TradeEntity>
}