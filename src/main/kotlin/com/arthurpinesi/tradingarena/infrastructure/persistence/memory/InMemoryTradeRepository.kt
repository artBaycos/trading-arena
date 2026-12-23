package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.TradeRepository
import com.arthurpinesi.tradingarena.domain.Trade
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryTradeRepository : TradeRepository {

    private val trades = ConcurrentHashMap<UUID, Trade>()

    override fun save(trade: Trade): Trade {
        check(trades.putIfAbsent(trade.id, trade) == null) {
            "Trade already exists"
        }

        return trade
    }

    override fun findById(id: UUID): Trade? {
        return trades[id]
    }

    override fun findAllByPortfolioId(
        portfolioId: UUID
    ): List<Trade> {
        return trades.values
            .filter { it.portfolioId == portfolioId }
            .sortedBy { it.timestamp }
    }

    override fun findAll(): List<Trade> {
        return trades.values.sortedBy { it.timestamp }
    }
}