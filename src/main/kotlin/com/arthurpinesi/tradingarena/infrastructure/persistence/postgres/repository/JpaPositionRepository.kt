package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.PositionEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface JpaPositionRepository : JpaRepository<PositionEntity, UUID> {

    fun findByPortfolioIdAndAssetId(
        portfolioId: UUID,
        assetId: UUID
    ): PositionEntity?

    fun findAllByPortfolioId(
        portfolioId: UUID
    ): List<PositionEntity>
}