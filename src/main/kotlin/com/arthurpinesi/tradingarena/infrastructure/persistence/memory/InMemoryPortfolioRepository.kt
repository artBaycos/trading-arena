package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.PortfolioRepository
import com.arthurpinesi.tradingarena.domain.Portfolio
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryPortfolioRepository : PortfolioRepository {

    private val portfolios = ConcurrentHashMap<UUID, Portfolio>()

    override fun save(portfolio: Portfolio): Portfolio {
        portfolios[portfolio.id] = portfolio
        return portfolio
    }

    override fun findById(id: UUID): Portfolio? {
        return portfolios[id]
    }

    override fun findByAgentId(agentId: UUID): Portfolio? {
        return portfolios.values.firstOrNull {
            it.agentId == agentId
        }
    }

    override fun findAll(): List<Portfolio> {
        return portfolios.values.toList()
    }
}