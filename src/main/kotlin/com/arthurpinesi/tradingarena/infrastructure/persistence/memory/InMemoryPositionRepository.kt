package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.PositionRepository
import com.arthurpinesi.tradingarena.domain.Position
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryPositionRepository : PositionRepository {

    private val positions = ConcurrentHashMap<UUID, Position>()

    override fun save(position: Position): Position {
        positions[position.id] = position
        return position
    }

    override fun findById(id: UUID): Position? {
        return positions[id]
    }

    override fun findByPortfolioIdAndAssetId(
        portfolioId: UUID,
        assetId: UUID
    ): Position? {
        return positions.values.firstOrNull {
            it.portfolioId == portfolioId &&
                    it.assetId == assetId
        }
    }

    override fun findAllByPortfolioId(
        portfolioId: UUID
    ): List<Position> {
        return positions.values.filter {
            it.portfolioId == portfolioId
        }
    }
}