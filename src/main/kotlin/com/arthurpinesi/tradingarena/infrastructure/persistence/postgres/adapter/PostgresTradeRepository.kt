package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.TradeRepository
import com.arthurpinesi.tradingarena.domain.Trade
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.TradeEntity
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaTradeRepository
import jakarta.persistence.EntityManager
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Repository
@Profile("postgres")
class PostgresTradeRepository(
    private val repository: JpaTradeRepository,
    private val entityManager: EntityManager
) : TradeRepository {

    @Transactional
    override fun save(trade: Trade): Trade {

        val entity = TradeEntity(
            id = trade.id,
            portfolioId = trade.portfolioId,
            assetId = trade.assetId,
            side = trade.side,
            quantity = trade.quantity,
            price = trade.price,
            realizedProfit = trade.realizedProfit,
            timestamp = trade.timestamp
        )

        entityManager.persist(entity)

        return entity.toDomain()
    }

    override fun findById(id: UUID): Trade? {
        return repository.findById(id)
            .orElse(null)?.toDomain()
    }

    override fun findAllByPortfolioId(
        portfolioId: UUID
    ): List<Trade> {
        return repository
            .findAllByPortfolioIdOrderByTimestampAscIdAsc(portfolioId)
            .map { it.toDomain() }
    }

    override fun findAll(): List<Trade> {
        return repository
            .findAllByOrderByTimestampAscIdAsc()
            .map { it.toDomain() }
    }

    private fun TradeEntity.toDomain(): Trade {
        return Trade(
            id = id,
            portfolioId = portfolioId,
            assetId = assetId,
            side = side,
            quantity = quantity,
            price = price,
            realizedProfit = realizedProfit,
            timestamp = timestamp
        )
    }
}