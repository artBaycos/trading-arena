package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.PortfolioRepository
import com.arthurpinesi.tradingarena.domain.Portfolio
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.PortfolioEntity
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaPortfolioRepository
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import java.util.*

@Repository
@Profile("postgres")
class PostgresPortfolioRepository(
    private val repository: JpaPortfolioRepository
) : PortfolioRepository {

    override fun save(portfolio: Portfolio): Portfolio {
        return repository.save(
            PortfolioEntity(
                id = portfolio.id,
                agentId = portfolio.agentId,
                balance = portfolio.balance
            )
        ).toDomain()
    }

    override fun findById(id: UUID): Portfolio? {
        return repository.findById(id)
            .orElse(null)?.toDomain()
    }

    override fun findByAgentId(agentId: UUID): Portfolio? {
        return repository.findByAgentId(agentId)?.toDomain()
    }

    override fun findAll(): List<Portfolio> {
        return repository.findAll().map { it.toDomain() }
    }

    private fun PortfolioEntity.toDomain(): Portfolio {
        return Portfolio.restore(
            id = id,
            agentId = agentId,
            balance = balance
        )
    }
    override fun findByIdForUpdate(id: UUID): Portfolio? {
        return repository.findByIdForUpdate(id)?.toDomain()
    }

    override fun findByAgentIdForUpdate(
        agentId: UUID
    ): Portfolio? {
        return repository
            .findByAgentIdForUpdate(agentId)
            ?.toDomain()
    }
}