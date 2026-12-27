package com.arthurpinesi.tradingarena.application.service

import com.arthurpinesi.tradingarena.application.port.out.*
import com.arthurpinesi.tradingarena.domain.*
import java.math.BigDecimal
import java.util.UUID

class AgentContextService(
    private val agentRepository: AgentRepository,
    private val assetRepository: AssetRepository,
    private val portfolioRepository: PortfolioRepository,
    private val positionRepository: PositionRepository,
    private val transactionExecutor: TransactionExecutor,
    private val decisionRepository: DecisionRepository? = null
) {

    fun createContext(
        agentId: UUID,
        marketSnapshot: MarketSnapshot
    ): AgentContext = transactionExecutor.execute {

        val agent = requireNotNull(
            agentRepository.findById(agentId)
        ) {
            "Agent not found"
        }

        val portfolio = requireNotNull(
            portfolioRepository.findByAgentIdForUpdate(agentId)
        ) {
            "Portfolio not found for agent ${agent.name}"
        }

        val positions = positionRepository
            .findAllByPortfolioId(portfolio.id)

        val assets = marketSnapshot.getQuotes().map { quote ->

            requireNotNull(
                assetRepository.findById(quote.assetId)
            ) {
                "Asset not found: ${quote.assetId}"
            }
        }

        val assetsById = assets.associateBy { it.id }

        val realizedProfit = positions.fold(
            BigDecimal.ZERO
        ) { total, position ->
            total.add(position.realizedProfit)
        }

        val positionSnapshots = positions
            .filterNot { it.isClosed() }
            .map { position ->

                val asset = requireNotNull(
                    assetsById[position.assetId]
                ) {
                    "Asset not found for position"
                }

                val quote = requireNotNull(
                    marketSnapshot.getQuote(position.assetId)
                ) {
                    "Market quote not found for position"
                }

                PositionSnapshot(
                    assetId = position.assetId,
                    ticker = asset.ticker,
                    quantity = position.quantity,
                    averagePrice = position.averagePrice,
                    acquisitionCost = position.totalCost(),
                    currentPrice = quote.price,
                    realizedProfit = position.realizedProfit
                )
            }

        val portfolioSnapshot = PortfolioSnapshot(
            portfolioId = portfolio.id,
            agentId = agent.id,
            balance = portfolio.balance,
            positions = positionSnapshots,
            realizedProfit = realizedProfit
        )

        val recentDecisions = decisionRepository
            ?.findRecentByAgentId(agentId, 10)
            .orEmpty()
            .filter {
                it.decision.roundId != marketSnapshot.roundId
            }

        AgentContext(
            agentId = agent.id,
            agentName = agent.name,
            marketSnapshot = marketSnapshot,
            portfolio = portfolioSnapshot,
            assets = assets,
            recentDecisions = recentDecisions
        )
    }
}