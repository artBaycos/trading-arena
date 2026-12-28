package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.EquitySnapshot
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.Instant

class EquitySnapshotService(
    private val portfolios: PortfolioRepository,
    private val positions: PositionRepository,
    private val assets: AssetRepository,
    private val market: MarketDataProvider,
    private val repository: EquitySnapshotRepository,
    private val transactions: TransactionExecutor,
    private val clock: Clock = Clock.systemUTC()
) {
    fun capture(): Int = transactions.execute {
        // Same lock ordering for every capture; trades lock one portfolio.
        val locked = portfolios.findAll().map { it.id }.sorted()
            .map { checkNotNull(portfolios.findByIdForUpdate(it)) }
        val quotes = assets.findAll().associate { it.id to market.getQuote(it.id) }
        val now = clock.instant()
        val slot = Instant.ofEpochSecond(Math.floorDiv(now.epochSecond, 300L) * 300L)
        var saved = 0
        for (portfolio in locked) {
            val all = positions.findAllByPortfolioId(portfolio.id)
            val open = all.filterNot { it.isClosed() }
            // Never substitute zero for missing or invalid market prices.
            if (open.any { p ->
                val q = quotes[p.assetId]
                q == null || q.assetId != p.assetId || q.price.signum() <= 0
            }) continue
            val value = open.fold(BigDecimal.ZERO) { acc, p ->
                acc + p.marketValue(checkNotNull(quotes[p.assetId]).price)
            }
            val unrealized = open.fold(BigDecimal.ZERO) { acc, p ->
                acc + p.unrealizedProfit(checkNotNull(quotes[p.assetId]).price)
            }
            val realized = all.fold(BigDecimal.ZERO) { acc, p -> acc + p.realizedProfit }
            val equity = portfolio.balance + value
            val exposure = if (equity.signum() == 0) BigDecimal.ZERO else
                value.multiply(BigDecimal("100")).divide(equity, 8, RoundingMode.HALF_UP)
            if (repository.saveIfAbsent(EquitySnapshot(portfolio.id, portfolio.agentId,
                    now, slot, portfolio.balance, value, equity, realized, unrealized, exposure))) saved++
        }
        saved
    }
}
