package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.PositionRepository
import com.arthurpinesi.tradingarena.domain.Position
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.PositionEntity
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaPositionRepository
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
@Profile("postgres")
class PostgresPositionRepository(
    private val repository: JpaPositionRepository
) : PositionRepository {

    override fun save(position: Position): Position {
        return repository.save(
            PositionEntity(
                id = position.id,
                portfolioId = position.portfolioId,
                assetId = position.assetId,
                quantity = position.quantity,
                averagePrice = position.averagePrice,
                acquisitionCost = position.totalCost(),
                realizedProfit = position.realizedProfit
            )
        ).toDomain()
    }

    override fun findById(id: UUID): Position? {
        return repository.findById(id)
            .orElse(null)?.toDomain()
    }

    override fun findByPortfolioIdAndAssetId(
        portfolioId: UUID,
        assetId: UUID
    ): Position? {
        return repository.findByPortfolioIdAndAssetId(
            portfolioId,
            assetId
        )?.toDomain()
    }

    override fun findAllByPortfolioId(
        portfolioId: UUID
    ): List<Position> {
        return repository.findAllByPortfolioId(portfolioId)
            .map { it.toDomain() }
    }

    private fun PositionEntity.toDomain(): Position {
        return Position.restore(
            id = id,
            portfolioId = portfolioId,
            assetId = assetId,
            quantity = quantity,
            averagePrice = averagePrice,
            acquisitionCost = acquisitionCost,
            realizedProfit = realizedProfit
        )
    }
}