package com.arthurpinesi.tradingarena.domain

import java.util.UUID

class AgentContext(
    val agentId: UUID,
    val agentName: String,
    val marketSnapshot: MarketSnapshot,
    val portfolio: PortfolioSnapshot,
    assets: List<Asset>,
    recentDecisions: List<DecisionResult> = emptyList()
) {

    private val assetsById = assets.associateBy { it.id }

    private val decisionHistory = recentDecisions
        .sortedByDescending { it.decision.timestamp }
        .take(10)

    init {
        require(agentName.isNotBlank()) {
            "Agent name cannot be blank"
        }

        require(portfolio.agentId == agentId) {
            "Portfolio does not belong to agent"
        }

        require(assetsById.size == assets.size) {
            "Duplicate assets"
        }

        require(
            assetsById.keys == marketSnapshot
                .getQuotes()
                .map { it.assetId }
                .toSet()
        ) {
            "Assets do not match market snapshot"
        }

        require(
            portfolio.getPositions().all { position ->

                val asset = assetsById[position.assetId]

                val quote = marketSnapshot.getQuote(
                    position.assetId
                )

                asset != null &&
                        asset.ticker == position.ticker &&
                        quote != null &&
                        quote.price.compareTo(
                            position.currentPrice
                        ) == 0
            }
        ) {
            "Portfolio positions do not match market snapshot"
        }

        require(
            recentDecisions.all {
                it.decision.agentId == agentId
            }
        ) {
            "Decision history belongs to another agent"
        }
    }

    val roundId: UUID
        get() = marketSnapshot.roundId

    fun getAssets(): List<Asset> =
        assetsById.values.toList()

    fun getAsset(assetId: UUID): Asset? =
        assetsById[assetId]

    fun getAssetByTicker(ticker: String): Asset? =
        assetsById.values.firstOrNull {
            it.ticker.equals(ticker, ignoreCase = true)
        }

    fun getRecentDecisions(): List<DecisionResult> =
        decisionHistory.toList()
}