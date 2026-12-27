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
    private val transactionExecutor: TransactionExecutor
) {

    fun createContext(
        agentId: UUID,
        marketSnapshot: MarketSnapshot
    ): AgentContext {

        return transactionExecutor.execute {

            val agent = checkNotNull(
                agentRepository.findById(agentId)
            ) {
                "Agent not found"
            }

            val existingPortfolio = checkNotNull(
                portfolioRepository.findByAgentId(agentId)
            ) {
                "Portfolio not found for agent ${agent.name}"
            }

            val portfolio = checkNotNull(
                portfolioRepository.findByIdForUpdate(
                    existingPortfolio.id
                )
            ) {
                "Portfolio not found"
            }

            val positions =
                positionRepository.findAllByPortfolioId(
                    portfolio.id
                )

            val assets = marketSnapshot.getQuotes().map { quote ->

                checkNotNull(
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

                    val asset = checkNotNull(
                        assetsById[position.assetId]
                    ) {
                        "Asset unavailable in market snapshot: ${position.assetId}"
                    }

                    val quote = checkNotNull(
                        marketSnapshot.getQuote(position.assetId)
                    ) {
                        "Market quote unavailable for ${asset.ticker}"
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
                agentId = portfolio.agentId,
                balance = portfolio.balance,
                positions = positionSnapshots,
                realizedProfit = realizedProfit
            )

            AgentContext(
                agentId = agent.id,
                agentName = agent.name,
                marketSnapshot = marketSnapshot,
                portfolio = portfolioSnapshot,
                assets = assets
            )
        }
    }
}